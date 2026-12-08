package com.vampirefamiliar.core.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import com.vampirefamiliar.core.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class Release(val code: Int, val name: String, val notes: String, val apkUrl: String, val sizeBytes: Long)

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object Latest : UpdateState
    data class Found(val release: Release) : UpdateState
    data class Downloading(val release: Release, val progress: Float) : UpdateState
    data class Failed(val message: String, val release: Release? = null) : UpdateState
}

/**
 * Se actualiza desde los GitHub Releases del repo (es público, no hace falta token), como MTG Reforged.
 * CI publica un release `android-<versionCode>` con los dos APK; cada app baja el suyo por nombre.
 * Al abrir la app busca sola y muestra el aviso; también se puede buscar a mano.
 * Android siempre pide la confirmación final de la instalación.
 */
object Updates {
    private const val TAG_PREFIX = "android-"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null
    private lateinit var app: Context
    private var versionCode = 0
    var versionName = ""
        private set
    private var asset = ""

    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state

    /** Oculta el aviso hasta la próxima búsqueda manual o el próximo arranque. */
    private val _postponed = MutableStateFlow(false)
    val postponed: StateFlow<Boolean> = _postponed

    fun init(context: Context, versionCode: Int, versionName: String, asset: String) {
        app = context.applicationContext
        this.versionCode = versionCode
        this.versionName = versionName
        this.asset = asset
    }

    /** Al abrir la app: busca en silencio; si no hay nada nuevo o falla, no molesta. */
    fun auto() {
        if (job?.isActive == true || _state.value != UpdateState.Idle) return
        job = scope.launch {
            val release = runCatching { latest() }.onFailure { Log.w("VF", "update check", it) }.getOrNull()
            if (release != null) _state.value = UpdateState.Found(release)
        }
    }

    /** El botón "Buscar actualizaciones". */
    fun checkNow() {
        if (job?.isActive == true) return
        _postponed.value = false
        _state.value = UpdateState.Checking
        job = scope.launch {
            _state.value = try {
                latest()?.let { UpdateState.Found(it) } ?: UpdateState.Latest
            } catch (e: Exception) {
                Log.w("VF", "update check", e)
                UpdateState.Failed("No se pudo consultar. Revisá la conexión y probá de nuevo.")
            }
        }
    }

    fun postpone() {
        _postponed.value = true
        if (_state.value !is UpdateState.Found) _state.value = UpdateState.Idle
    }

    /** Vuelve a mostrar el aviso de una versión encontrada que se había dejado para después. */
    fun reopenOrInstall() {
        _postponed.value = false
    }

    fun canInstall() = app.packageManager.canRequestPackageInstalls()

    fun openInstallPermission() {
        app.startActivity(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${app.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    fun install(release: Release) {
        if (job?.isActive == true) return
        job = scope.launch {
            _state.value = UpdateState.Downloading(release, 0f)
            try {
                val apk = download(release)
                val uri = FileProvider.getUriForFile(app, "${app.packageName}.updates", apk)
                app.startActivity(
                    Intent(Intent.ACTION_VIEW)
                        .setDataAndType(uri, "application/vnd.android.package-archive")
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
                )
                _state.value = UpdateState.Found(release)
            } catch (e: Exception) {
                Log.w("VF", "update download", e)
                _state.value = UpdateState.Failed("No se pudo bajar la actualización. Probá de nuevo.", release)
            }
        }
    }

    /** El release más nuevo que trae el APK de esta app, si es posterior al instalado. */
    private fun latest(): Release? {
        val json = get("https://api.github.com/repos/${BuildConfig.UPDATE_REPO}/releases?per_page=15")
        val list = JSONArray(json)
        return (0 until list.length()).asSequence()
            .map(list::getJSONObject)
            .filter { !it.optBoolean("draft") && !it.optBoolean("prerelease") }
            .mapNotNull { r ->
                val code = r.optString("tag_name").removePrefix(TAG_PREFIX).toIntOrNull() ?: return@mapNotNull null
                val assets = r.optJSONArray("assets") ?: return@mapNotNull null
                val apk = (0 until assets.length()).map(assets::getJSONObject)
                    .firstOrNull { it.optString("name") == asset } ?: return@mapNotNull null
                Release(code, r.optString("name"), r.optString("body"), apk.getString("browser_download_url"), apk.optLong("size"))
            }
            .maxByOrNull { it.code }
            ?.takeIf { it.code > versionCode }
    }

    private fun download(release: Release): File {
        val dir = File(app.cacheDir, "updates").apply { deleteRecursively(); mkdirs() }
        val target = File(dir, "vf-${release.code}.apk")
        val connection = URL(release.apkUrl).openConnection() as HttpURLConnection
        connection.instanceFollowRedirects = true
        connection.connectTimeout = 15_000
        connection.readTimeout = 60_000
        try {
            if (connection.responseCode !in 200..299) throw IOException("HTTP ${connection.responseCode}")
            val total = connection.contentLengthLong.takeIf { it > 0 } ?: release.sizeBytes
            connection.inputStream.use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var done = 0L
                    while (true) {
                        val n = input.read(buffer)
                        if (n < 0) break
                        output.write(buffer, 0, n)
                        done += n
                        if (total > 0) _state.value = UpdateState.Downloading(release, done.toFloat() / total)
                    }
                }
            }
        } finally {
            connection.disconnect()
        }
        return target
    }

    private fun get(url: String): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        connection.connectTimeout = 10_000
        connection.readTimeout = 10_000
        try {
            if (connection.responseCode != 200) throw IOException("HTTP ${connection.responseCode}")
            return connection.inputStream.bufferedReader().readText()
        } finally {
            connection.disconnect()
        }
    }
}
