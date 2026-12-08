package com.vampirefamiliar.master

import android.graphics.Bitmap
import android.graphics.Point
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.vampirefamiliar.core.data.MapTile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.ByteArrayOutputStream
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.min
import kotlin.math.roundToInt

class Capture(val base: ByteArray, val bounds: LatLngBounds, val levels: Int, val tiles: Map<MapTile, ByteArray>)

/**
 * Captura la vista y, para que el tablero se vea nítido al acercar, la vuelve a capturar en
 * recortes con más zoom: nivel 1 = 2×2 recortes a zoom+1, nivel 2 = 4×4 a zoom+2. Cada recorte
 * mide lo mismo que la vista, así que cubre exactamente 1/n de ella con n veces más detalle.
 */
suspend fun GoogleMap.captureWithDetail(maxLevels: Int = 2, onProgress: (done: Int, total: Int) -> Unit): Capture {
    val start = cameraPosition
    val bounds = projection.visibleRegion.latLngBounds
    val first = snapshotAwait()
    val w = first.width
    val h = first.height
    val base = first.jpeg()
    val levels = min(maxLevels, (maxZoomLevel - start.zoom).toInt()).coerceAtLeast(0)
    val plan = (1..levels).flatMap { l ->
        val n = 1 shl l
        (0 until n).flatMap { y -> (0 until n).map { x -> MapTile(l, x, y) } }
    }
    // Centros calculados con la proyección de la vista original, antes de mover la cámara.
    val centers = plan.associateWith { t ->
        val n = 1 shl t.level
        projection.fromScreenLocation(Point(((t.x + 0.5) * w / n).roundToInt(), ((t.y + 0.5) * h / n).roundToInt()))
    }
    val tiles = LinkedHashMap<MapTile, ByteArray>()
    try {
        plan.forEachIndexed { i, t ->
            onProgress(i, plan.size)
            moveAndSettle(centers.getValue(t), start.zoom + t.level)
            tiles[t] = snapshotAwait().jpeg()
        }
        onProgress(plan.size, plan.size)
    } finally {
        moveCamera(CameraUpdateFactory.newCameraPosition(start))
    }
    return Capture(base, bounds, levels, tiles)
}

private suspend fun GoogleMap.snapshotAwait(): Bitmap = suspendCancellableCoroutine { c ->
    snapshot { b -> if (b != null) c.resume(b) else c.resumeWithException(IllegalStateException("No se pudo capturar")) }
}

/** Mueve la cámara y espera a que terminen de bajar las imágenes satelitales de esa vista. */
private suspend fun GoogleMap.moveAndSettle(target: LatLng, zoom: Float) {
    moveCamera(CameraUpdateFactory.newLatLngZoom(target, zoom))
    delay(150)
    withTimeoutOrNull(8_000) {
        suspendCancellableCoroutine { c -> setOnMapLoadedCallback { if (c.isActive) c.resume(Unit) } }
    }
    setOnMapLoadedCallback(null)
    delay(250)
}

private suspend fun Bitmap.jpeg(): ByteArray = withContext(Dispatchers.Default) {
    ByteArrayOutputStream().use { compress(Bitmap.CompressFormat.JPEG, 85, it); it.toByteArray() }.also { recycle() }
}
