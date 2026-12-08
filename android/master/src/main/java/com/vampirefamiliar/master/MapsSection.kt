package com.vampirefamiliar.master

import com.vampirefamiliar.core.data.friendly
import android.graphics.Bitmap
import android.location.Geocoder
import android.location.Location
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Search
import com.vampirefamiliar.core.ui.GothicAlertDialog
import com.vampirefamiliar.core.ui.GothicButton
import com.vampirefamiliar.core.ui.GothicFab
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.vampirefamiliar.core.ui.GothicField
import androidx.compose.material3.Text
import com.vampirefamiliar.core.ui.GhostButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapEffect
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.MapsComposeExperimentalApi
import com.google.maps.android.compose.rememberCameraPositionState
import com.vampirefamiliar.core.data.ChronicleRepository
import com.vampirefamiliar.core.data.MapRepository
import com.vampirefamiliar.core.data.MapRow
import com.vampirefamiliar.core.data.SessionRepository
import com.vampirefamiliar.core.ui.map.MasterSessionScreen
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.clickable
import com.vampirefamiliar.core.ui.GothicPanel
import com.vampirefamiliar.core.ui.Palette
import com.vampirefamiliar.core.ui.items.fmtMeters
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Captured maps of the chronicle + the capture flow (full screen). */
@Composable
fun MapsSection(onFullScreen: (Boolean) -> Unit) {
    val repo = remember { MapRepository() }
    var chronicleId by remember { mutableStateOf<String?>(null) }
    var maps by remember { mutableStateOf<List<MapRow>>(emptyList()) }
    var capturing by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<MapRow?>(null) }
    var preparing by remember { mutableStateOf<MapRow?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(refresh) {
        runCatching {
            val id = chronicleId ?: ChronicleRepository().ensureMine().id!!.also { chronicleId = it }
            repo.list(id)
        }.onSuccess { maps = it }.onFailure { error = it.friendly() }
    }

    val cid = chronicleId
    preparing?.let { m ->
        var prepId by remember(m.id) { mutableStateOf<String?>(null) }
        LaunchedEffect(m.id) {
            runCatching { SessionRepository().prepFor(m).id!! }
                .onSuccess { prepId = it }
                .onFailure { error = it.friendly(); preparing = null; onFullScreen(false) }
        }
        val close: () -> Unit = { preparing = null; onFullScreen(false); refresh++ }
        BackHandler(onBack = close)
        prepId?.let { MasterSessionScreen(it, prepMap = m.name, onClose = close) }
            ?: Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Palette.BloodBright) }
        return
    }
    if (capturing && cid != null) {
        MapCaptureScreen(cid, repo, onDone = { capturing = false; onFullScreen(false); refresh++ })
        return
    }
    Box(Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            GridCells.Adaptive(280.dp), Modifier.fillMaxSize().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(maps, key = { it.id!! }) { m ->
                GothicPanel(Modifier.fillMaxWidth().clickable { preparing = m; onFullScreen(true) }) {
                    Column {
                        Text(m.name, style = MaterialTheme.typography.titleMedium)
                        Text("${fmtMeters(Math.round(m.widthM).toDouble())} × ${fmtMeters(Math.round(m.heightM).toDouble())} m · ${m.locations.size} locaciones",
                            style = MaterialTheme.typography.labelSmall, color = Palette.Ash)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            GhostButton(onClick = { deleting = m }) { Text("Borrar", color = Palette.Ash) }
                            GhostButton(onClick = { preparing = m; onFullScreen(true) }) { Text("Preparar") }
                        }
                    }
                }
            }
        }
        if (maps.isEmpty()) Text(error ?: "Todavía no capturaste mapas.", Modifier.align(Alignment.Center), color = Palette.Ash)
        GothicFab(
            onClick = { if (cid != null) { capturing = true; onFullScreen(true) } },
            icon = { Icon(Icons.Filled.AddAPhoto, null) }, text = { Text("Capturar mapa") },
            modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp), containerColor = Palette.Crimson,
        )
    }
    deleting?.let { m ->
        GothicAlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("¿Borrar ${m.name}?") },
            text = { Text("Se borran la imagen, sus locaciones y lo que hayas preparado en él.") },
            confirmButton = { GhostButton(onClick = { scope.launch { runCatching { SessionRepository().deletePrep(m.id!!); repo.delete(m) }; refresh++ }; deleting = null }) { Text("Borrar") } },
            dismissButton = { GhostButton(onClick = { deleting = null }) { Text("Cancelar") } },
        )
    }
}

/**
 * Google Maps in satellite mode, north-up and without tilt so the visible region is an
 * axis-aligned rectangle; "Capturar" saves the snapshot with its real size in meters.
 */
@OptIn(MapsComposeExperimentalApi::class)
@Composable
private fun MapCaptureScreen(chronicleId: String, repo: MapRepository, onDone: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val camera = rememberCameraPositionState { position = CameraPosition.fromLatLngZoom(LatLng(-34.6037, -58.3816), 17f) }
    var query by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var trigger by remember { mutableIntStateOf(0) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var progress by remember { mutableStateOf<String?>(null) }
    BackHandler(enabled = !saving, onBack = onDone)

    fun save(capture: Capture) {
        val ne = capture.bounds.northeast
        val sw = capture.bounds.southwest
        val midLat = (ne.latitude + sw.latitude) / 2
        val out = FloatArray(1)
        Location.distanceBetween(midLat, sw.longitude, midLat, ne.longitude, out)
        val width = out[0].toDouble()
        Location.distanceBetween(sw.latitude, sw.longitude, ne.latitude, sw.longitude, out)
        val height = out[0].toDouble()
        progress = "Guardando…"
        scope.launch {
            runCatching {
                repo.create(
                    MapRow(
                        chronicleId = chronicleId, name = name.ifBlank { "Mapa ${java.text.DateFormat.getDateInstance().format(java.util.Date())}" },
                        imagePath = "", north = ne.latitude, south = sw.latitude, east = ne.longitude, west = sw.longitude,
                        widthM = width, heightM = height,
                    ),
                    capture.base, capture.levels, capture.tiles,
                )
            }.onSuccess { onDone() }.onFailure { error = "No se pudo guardar: ${it.friendly()}"; saving = false; progress = null }
        }
    }

    Box(Modifier.fillMaxSize().safeDrawingPadding()) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = camera,
            properties = MapProperties(mapType = MapType.SATELLITE),
            uiSettings = MapUiSettings(
                rotationGesturesEnabled = false, tiltGesturesEnabled = false, compassEnabled = false,
                scrollGesturesEnabled = !saving, zoomGesturesEnabled = !saving,
                zoomControlsEnabled = false, mapToolbarEnabled = false, myLocationButtonEnabled = false,
            ),
        ) {
            MapEffect(trigger) { map ->
                if (trigger == 0) return@MapEffect
                runCatching { map.captureWithDetail { done, total -> progress = "Capturando detalle $done/$total" } }
                    .onSuccess(::save)
                    .onFailure { error = it.message ?: "No se pudo capturar"; saving = false; progress = null }
            }
        }
        // Frame corners so it reads as "this is what gets captured".
        Box(Modifier.fillMaxSize().padding(8.dp).border(2.dp, Palette.Crimson.copy(alpha = 0.7f)))

        Row(
            Modifier.fillMaxWidth().background(Palette.Abyss.copy(alpha = 0.85f)).padding(8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(onClick = onDone, enabled = !saving) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver") }
            GothicField(
                query, { query = it }, Modifier.weight(1f), singleLine = true, label = { Text("Buscar dirección o lugar") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    scope.launch {
                        val hit = withContext(Dispatchers.IO) {
                            @Suppress("DEPRECATION")
                            runCatching { Geocoder(context).getFromLocationName(query, 1)?.firstOrNull() }.getOrNull()
                        }
                        if (hit == null) error = "No encontré \"$query\""
                        else camera.animate(CameraUpdateFactory.newLatLngZoom(LatLng(hit.latitude, hit.longitude), 18f))
                    }
                }),
                trailingIcon = { Icon(Icons.Filled.Search, null) },
            )
            GothicField(name, { name = it }, Modifier.width(240.dp), singleLine = true, label = { Text("Nombre del mapa") })
        }
        Column(Modifier.align(Alignment.BottomCenter).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.background(Palette.Abyss.copy(alpha = 0.85f)).padding(8.dp))
            }
            GothicButton(onClick = { saving = true; error = null; trigger++ }, enabled = !saving, modifier = Modifier.size(width = 300.dp, height = 56.dp)) {
                Text(if (saving) progress ?: "Capturando…" else "Capturar")
            }
        }
    }
}
