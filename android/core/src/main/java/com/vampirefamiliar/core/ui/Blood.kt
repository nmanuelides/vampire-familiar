package com.vampirefamiliar.core.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

/*
 * Sangre que chorrea, dibujada con degradés (shaders lineales y radiales): el cuerpo tiene bordes
 * oscuros y centro rojo vivo para que parezca un líquido espeso y redondo, con un reflejo blanco
 * a lo largo y un punto de luz en la gota. Cada chorro crece despacio, se le hincha la punta,
 * se desprende una gota que cae acelerando y el resto se seca.
 */

private val BloodDark = Color(0xFF1E0003)
private val BloodMid = Color(0xFF6A050C)
private val BloodCore = Color(0xFFA0111B)
private val BloodLit = Color(0xFFC8202B)

/** Un chorro. Todo en píxeles salvo [period] (segundos) y [phase] (0..1). */
class Drip(
    val x: Float,
    val width: Float,
    val maxLen: Float,
    val fall: Float,
    val period: Float,
    val phase: Float,
)

/** Brillo cilíndrico: oscuro en los bordes, rojo vivo apenas a la izquierda del centro. */
private fun body(cx: Float, half: Float) = Brush.horizontalGradient(
    0f to BloodDark, 0.28f to BloodMid, 0.42f to BloodLit, 0.55f to BloodCore, 0.8f to BloodMid, 1f to BloodDark,
    startX = cx - half, endX = cx + half,
)

/** Dibuja [drip] colgando de la línea y = [top] en el instante [time] (segundos). */
fun DrawScope.drawDrip(drip: Drip, top: Float, time: Float, alpha: Float = 1f) {
    val u = ((time / drip.period + drip.phase) % 1f + 1f) % 1f
    val detach = 0.74f
    val w = drip.width
    val len: Float
    val bulb: Float
    var fade = 1f
    if (u < detach) {
        val g = u / detach
        len = drip.maxLen * g.pow(1.7f)            // espeso: arranca lento y se acelera con el peso
        bulb = w * (0.32f + 0.38f * g)
        if (u < 0.04f) fade = u / 0.04f
    } else {
        val q = (u - detach) / (1f - detach)
        len = drip.maxLen * (1f - 0.35f * q)       // lo que queda se retrae y se seca
        bulb = w * (0.3f - 0.12f * q)
        fade = 1f - q
        // La gota que se desprendió cae acelerando.
        val r = w * 0.62f
        val y = top + drip.maxLen + r + drip.fall * q * q
        drawDrop(Offset(drip.x, y), r, alpha * (1f - q.pow(5f)))
    }
    if (len < 1f) return
    stream(drip.x, top, w, len, bulb, alpha * fade)
}

/** Cuerpo del chorro: ancho arriba, se afina y termina en una gota hinchada. */
private fun DrawScope.stream(x: Float, top: Float, w: Float, len: Float, bulb: Float, alpha: Float) {
    val neck = w * 0.34f
    val tipY = top + len
    val side = Path().apply {
        moveTo(x - w / 2, top)
        cubicTo(x - w / 2, top + len * 0.22f, x - neck / 2, top + len * 0.3f, x - neck / 2, top + len * 0.55f)
        lineTo(x - neck / 2, tipY)
        lineTo(x + neck / 2, tipY)
        lineTo(x + neck / 2, top + len * 0.55f)
        cubicTo(x + neck / 2, top + len * 0.3f, x + w / 2, top + len * 0.22f, x + w / 2, top)
        close()
    }
    val tip = Path().apply { addOval(Rect(Offset(x, tipY - bulb * 0.15f), bulb)) }
    val shape = Path().apply { op(side, tip, PathOperation.Union) }
    val half = max(w / 2, bulb)
    // Sombra corrida para que se despegue del fondo.
    translate(half * 0.18f, half * 0.28f) { drawPath(shape, Color.Black.copy(alpha = 0.35f * alpha)) }
    drawPath(shape, body(x, half), alpha = alpha)
    // Reflejo a lo largo y punto de luz en la gota.
    val hx = x - neck * 0.18f
    drawLine(
        Color.White.copy(alpha = 0.22f * alpha), Offset(hx, top + len * 0.12f), Offset(hx, tipY - bulb * 0.4f),
        strokeWidth = max(1f, neck * 0.22f), cap = StrokeCap.Round,
    )
    val c = Offset(x - bulb * 0.32f, tipY - bulb * 0.45f)
    drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.6f * alpha), Color.Transparent), c, bulb * 0.32f), bulb * 0.32f, c)
}

/** Gota en caída: redonda abajo, en punta arriba. */
fun DrawScope.drawDrop(center: Offset, r: Float, alpha: Float) {
    if (alpha <= 0.01f) return
    val tail = r * 2.1f
    val path = Path().apply {
        moveTo(center.x, center.y - tail)
        cubicTo(center.x + r * 0.25f, center.y - tail * 0.55f, center.x + r, center.y - r * 0.6f, center.x + r, center.y)
        cubicTo(center.x + r, center.y + r * 1.33f, center.x - r, center.y + r * 1.33f, center.x - r, center.y)
        cubicTo(center.x - r, center.y - r * 0.6f, center.x - r * 0.25f, center.y - tail * 0.55f, center.x, center.y - tail)
        close()
    }
    translate(r * 0.2f, r * 0.3f) { drawPath(path, Color.Black.copy(alpha = 0.3f * alpha)) }
    drawPath(path, body(center.x, r), alpha = alpha)
    val c = Offset(center.x - r * 0.35f, center.y - r * 0.2f)
    drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.65f * alpha), Color.Transparent), c, r * 0.4f), r * 0.4f, c)
}

/**
 * Borde de sangre a lo largo de y = [top]: una franja con el borde inferior ondulado que se
 * abulta donde nace cada chorro, para que los chorros salgan de ahí.
 */
fun DrawScope.drawBloodRim(drips: List<Drip>, top: Float, thickness: Float, time: Float) {
    val w = size.width
    val steps = 90
    val path = Path().apply {
        moveTo(0f, top - 2f)
        lineTo(0f, top + thickness * 0.6f)
        for (i in 0..steps) {
            val x = w * i / steps
            var y = top + thickness * (0.55f + 0.18f * sin(x * 0.021f + time * 0.15f) + 0.12f * sin(x * 0.057f))
            drips.forEach { d ->
                val k = (x - d.x) / (d.width * 2.2f)
                y += thickness * 0.6f * kotlin.math.exp(-k * k)
            }
            lineTo(x, y)
        }
        lineTo(w, top - 2f)
        close()
    }
    drawPath(path, Brush.verticalGradient(listOf(BloodDark, BloodMid, BloodCore), startY = top, endY = top + thickness * 1.3f))
    drawLine(Color.White.copy(alpha = 0.08f), Offset(0f, top + thickness * 0.3f), Offset(w, top + thickness * 0.3f), thickness * 0.12f)
}

/** Generador determinista (sin Random) para que cada chorro conserve su lugar entre frames. */
fun hash01(i: Int): Float {
    var x = i * 374761393 + 668265263
    x = (x xor (x ushr 13)) * 1274126177
    return ((x xor (x ushr 16)) and 0xFFFFFF) / 16777215f
}
