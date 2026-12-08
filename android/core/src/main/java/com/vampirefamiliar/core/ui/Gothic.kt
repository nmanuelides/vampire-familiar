package com.vampirefamiliar.core.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vampirefamiliar.core.R
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/* ---------- Metal y brillos compartidos ---------- */

internal object Metal {
    val ironLight = Color(0xFF9C8A80)
    val ironMid = Color(0xFF4E3F3B)
    val ironDark = Color(0xFF1C1415)
    val brass = Color(0xFF8C6A48)
    val ember = Color(0xFFFF6A3D)

    fun rim(size: Size) = Brush.linearGradient(
        listOf(ironLight, ironMid, Color(0xFF7A6660), ironDark, Color(0xFF8A7870)),
        start = Offset.Zero, end = Offset(size.width, size.height),
    )

    fun bloodRim(size: Size) = Brush.linearGradient(
        listOf(Color(0xFFE8737B), Color(0xFF5A0A10), Color(0xFFC0343E), Color(0xFF3A0508), Color(0xFFD25058)),
        start = Offset.Zero, end = Offset(size.width, size.height),
    )

    val silverText = Brush.verticalGradient(listOf(Color(0xFFFAF5EF), Color(0xFFC9BDB6), Color(0xFF857772)))
}

/* ---------- Formas ---------- */

/** Rectángulo con las esquinas cortadas en diagonal. */
fun chamferPath(size: Size, cut: Float, inset: Float = 0f): Path {
    val c = min(cut, min(size.width, size.height) / 2)
    val l = inset; val t = inset; val r = size.width - inset; val b = size.height - inset
    return Path().apply {
        moveTo(l + c, t); lineTo(r - c, t); lineTo(r, t + c); lineTo(r, b - c)
        lineTo(r - c, b); lineTo(l + c, b); lineTo(l, b - c); lineTo(l, t + c); close()
    }
}

/** Estandarte: hexágono alargado con puntas a los costados, como los botones de la referencia. */
fun bannerPath(size: Size, point: Float, inset: Float = 0f): Path {
    val p = min(point, size.height / 2)
    val l = inset; val t = inset; val r = size.width - inset; val b = size.height - inset
    return Path().apply {
        moveTo(l + p, t); lineTo(r - p, t); lineTo(r, size.height / 2); lineTo(r - p, b)
        lineTo(l + p, b); lineTo(l, size.height / 2); close()
    }
}

class ChamferShape(private val cut: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density) =
        Outline.Generic(chamferPath(size, with(density) { cut.toPx() }))
}

class BannerShape(private val point: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density) =
        Outline.Generic(bannerPath(size, with(density) { point.toPx() }))
}

internal fun DrawScope.diamond(center: Offset, r: Float, fill: Brush, stroke: Color? = null) {
    val path = Path().apply {
        moveTo(center.x, center.y - r); lineTo(center.x + r * 0.7f, center.y)
        lineTo(center.x, center.y + r); lineTo(center.x - r * 0.7f, center.y); close()
    }
    drawPath(path, fill)
    if (stroke != null) drawPath(path, stroke, style = Stroke(1.dp.toPx()))
}

/** Gema roja con halo, para crestas y separadores. */
internal fun DrawScope.gem(center: Offset, r: Float, glow: Float = 0.5f) {
    drawCircle(
        Brush.radialGradient(listOf(Palette.BloodBright.copy(alpha = glow), Color.Transparent), center, r * 3f),
        r * 3f, center,
    )
    diamond(
        center, r,
        Brush.linearGradient(listOf(Color(0xFFFF6B73), Palette.Crimson, Color(0xFF3A0508)), center - Offset(r, r), center + Offset(r, r)),
        Metal.ironLight,
    )
}

/* ---------- Marco ornamentado ---------- */

/**
 * Marco gótico con relieve: relleno oscuro con brillo carmesí arriba, sombra interior, borde de
 * hierro biselado, filete rojo interior y ornamentos en las esquinas. [crest] agrega una gema arriba.
 */
fun DrawScope.ornateFrame(crest: Boolean = false, glow: Float = 0f, cutDp: Dp = 12.dp) {
    val cut = cutDp.toPx()
    val outer = chamferPath(size, cut)
    // Halo exterior (al seleccionar o al pasar).
    if (glow > 0f) for (i in 1..4) {
        drawPath(outer, Palette.BloodBright.copy(alpha = 0.22f * glow / i), style = Stroke((i * 5).dp.toPx()))
    }
    drawPath(outer, Brush.verticalGradient(listOf(Color(0xF51C1214), Color(0xF50E090A), Color(0xF5140C0E))))
    clipPath(outer) {
        drawCircle(
            Brush.radialGradient(
                listOf(Palette.Crimson.copy(alpha = 0.16f + 0.12f * glow), Color.Transparent),
                Offset(size.width / 2, 0f), max(size.width, size.height) * 0.75f,
            ),
            max(size.width, size.height), Offset(size.width / 2, 0f),
        )
        // Sombra interior: da la sensación de panel hundido dentro del marco.
        drawPath(outer, Color.Black.copy(alpha = 0.55f), style = Stroke(16.dp.toPx()))
        drawPath(outer, Color.Black.copy(alpha = 0.35f), style = Stroke(30.dp.toPx()))
        // Bisel: luz arriba, sombra abajo.
        drawLine(
            Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.14f), Color.Transparent)),
            Offset(cut, 2.5.dp.toPx()), Offset(size.width - cut, 2.5.dp.toPx()), 1.dp.toPx(),
        )
    }
    // Borde de hierro doble.
    drawPath(outer, Color.Black, style = Stroke(4.dp.toPx()))
    drawPath(outer, Metal.rim(size), style = Stroke(2.dp.toPx()))
    val inset = 6.dp.toPx()
    drawPath(chamferPath(size, cut * 0.8f, inset), Palette.Crimson.copy(alpha = 0.45f + 0.4f * glow), style = Stroke(1.dp.toPx()))

    // Ornamentos de esquina: rombo sobre el chaflán + filetes de bronce sobre los bordes.
    val len = min(36.dp.toPx(), min(size.width, size.height) / 4)
    val lineW = 1.5.dp.toPx()
    val brass = Brush.linearGradient(listOf(Metal.brass, Metal.brass.copy(alpha = 0f)))
    listOf(Offset(0f, 0f) to Offset(1f, 1f), Offset(size.width, 0f) to Offset(-1f, 1f),
        Offset(0f, size.height) to Offset(1f, -1f), Offset(size.width, size.height) to Offset(-1f, -1f),
    ).forEach { (corner, d) ->
        val a = corner + Offset(d.x * (cut + 4.dp.toPx()), d.y * inset)
        drawLine(
            Brush.linearGradient(listOf(Metal.brass, Color.Transparent), a, a + Offset(d.x * len, 0f)),
            a, a + Offset(d.x * len, 0f), lineW,
        )
        val b = corner + Offset(d.x * inset, d.y * (cut + 4.dp.toPx()))
        drawLine(
            Brush.linearGradient(listOf(Metal.brass, Color.Transparent), b, b + Offset(0f, d.y * len)),
            b, b + Offset(0f, d.y * len), lineW,
        )
        diamond(corner + Offset(d.x * cut * 0.55f, d.y * cut * 0.55f), 4.dp.toPx(), brass, Metal.ironLight)
    }
    if (crest) {
        val c = Offset(size.width / 2, 0f)
        val w = min(90.dp.toPx(), size.width / 3)
        drawLine(Brush.horizontalGradient(listOf(Color.Transparent, Palette.Crimson), c.x - w, c.x), c - Offset(w, 0f), c, 2.dp.toPx())
        drawLine(Brush.horizontalGradient(listOf(Palette.Crimson, Color.Transparent), c.x, c.x + w), c, c + Offset(w, 0f), 2.dp.toPx())
        gem(c, 8.dp.toPx(), 0.6f)
    }
}

/** Panel con marco ornamentado (reemplaza al anterior; mismo uso). */
@Composable
fun GothicPanel(
    modifier: Modifier = Modifier,
    crest: Boolean = false,
    glow: Float = 0f,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier.drawBehind { ornateFrame(crest, glow) }.padding(18.dp)) {
        CompositionLocalProvider(LocalContentColor provides Palette.Bone) { content() }
    }
}

/* ---------- Fondo animado ---------- */

/** Fondo negro con la textura de sangre, niebla carmesí que respira y brasas que suben. */
@Composable
fun GothicBackground(modifier: Modifier = Modifier, embers: Boolean = true, content: @Composable () -> Unit) {
    val time by produceState(0f) {
        val start = withFrameMillis { it }
        while (true) withFrameMillis { value = (it - start) / 1000f }
    }
    Box(modifier.fillMaxSize().background(Palette.Abyss)) {
        Image(
            painterResource(R.drawable.bg_blood), null,
            Modifier.fillMaxSize().alpha(0.22f), contentScale = ContentScale.Crop,
        )
        Canvas(Modifier.fillMaxSize()) {
            val t = time
            val w = size.width; val h = size.height
            // Niebla: dos manchas grandes que derivan lento.
            listOf(
                Triple(0.25f + 0.12f * sin(t * 0.07f), 0.2f + 0.06f * sin(t * 0.05f), Palette.DeepRed.copy(alpha = 0.55f)),
                Triple(0.8f + 0.1f * sin(t * 0.06f + 2f), 0.85f + 0.05f * sin(t * 0.08f), Color(0x66300508)),
            ).forEach { (x, y, color) ->
                val c = Offset(w * x, h * y)
                val r = max(w, h) * 0.55f
                drawCircle(Brush.radialGradient(listOf(color, Color.Transparent), c, r), r, c)
            }
            if (embers) for (i in 0 until 46) {
                val seed = hash(i)
                val speed = 0.018f + 0.04f * hash(i + 101)
                val life = ((t * speed + seed) % 1.15f)
                val y = h * (1.05f - life)
                val x = w * hash(i + 37) + sin(t * (0.4f + hash(i + 7)) + i) * 18.dp.toPx()
                val fade = (1f - life / 1.15f).coerceIn(0f, 1f)
                val flicker = 0.35f + 0.65f * abs(sin(t * (2f + 3f * hash(i + 11)) + i))
                val a = fade * flicker
                val r = (0.8f + 1.8f * hash(i + 53)).dp.toPx()
                val color = if (i % 3 == 0) Metal.ember else Palette.BloodBright
                drawCircle(color.copy(alpha = 0.12f * a), r * 5f, Offset(x, y))
                drawCircle(color.copy(alpha = 0.85f * a), r, Offset(x, y))
            }
            // Viñeta: bordes negros.
            drawRect(
                Brush.radialGradient(
                    0.45f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.85f),
                    center = Offset(w / 2, h / 2), radius = max(w, h) * 0.75f,
                ),
            )
        }
        content()
    }
}

private fun hash(i: Int): Float {
    var x = i * 374761393 + 668265263
    x = (x xor (x ushr 13)) * 1274126177
    return ((x xor (x ushr 16)) and 0xFFFFFF) / 16777215f
}

/** Se mantiene el nombre viejo: todas las pantallas ya lo usan. */
@Composable
fun BloodBackground(content: @Composable () -> Unit) = GothicBackground(content = content)

/* ---------- Títulos y separadores ---------- */

/** Título plateado con sombra y un filete con gema debajo. */
@Composable
fun GothicTitle(
    text: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    big: Boolean = false,
    align: Alignment.Horizontal = Alignment.Start,
) {
    Column(modifier, horizontalAlignment = align, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            if (big) text else text.uppercase(),
            style = TextStyle(
                fontFamily = if (big) Ornate else Gothic,
                fontSize = if (big) 56.sp else 26.sp,
                letterSpacing = if (big) 2.sp else 4.sp,
                brush = Metal.silverText,
                shadow = Shadow(Color.Black, Offset(0f, 4f), 10f),
                textAlign = TextAlign.Center,
            ),
        )
        OrnateDivider(Modifier.width(if (big) 280.dp else 200.dp))
        if (subtitle != null) Text(
            subtitle.uppercase(),
            style = TextStyle(fontFamily = Gothic, fontSize = 13.sp, letterSpacing = 4.sp, color = Palette.BloodBright),
        )
    }
}

@Composable
fun OrnateDivider(modifier: Modifier = Modifier.fillMaxWidth()) {
    Canvas(modifier.height(14.dp)) {
        val y = size.height / 2
        val c = Offset(size.width / 2, y)
        drawLine(Brush.horizontalGradient(listOf(Color.Transparent, Palette.Crimson)), Offset(0f, y), c, 1.5.dp.toPx())
        drawLine(Brush.horizontalGradient(listOf(Palette.Crimson, Color.Transparent), c.x, size.width), c, Offset(size.width, y), 1.5.dp.toPx())
        diamond(c - Offset(14.dp.toPx(), 0f), 3.dp.toPx(), Brush.linearGradient(listOf(Metal.brass, Metal.brass)))
        diamond(c + Offset(14.dp.toPx(), 0f), 3.dp.toPx(), Brush.linearGradient(listOf(Metal.brass, Metal.brass)))
        gem(c, 5.dp.toPx(), 0.45f)
    }
}

/* ---------- Medallón ---------- */

/**
 * Medallón redondo de hierro con disco rojo oscuro (los íconos circulares de la referencia).
 * Activo: el aro se vuelve carmesí y el halo respira.
 */
@Composable
fun Medallion(
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    active: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val breathe = if (active) {
        val t = rememberInfiniteTransition("medallion")
        t.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse), "breathe").value
    } else 0f
    Box(
        modifier
            .size(size)
            .drawBehind { medallion(active, breathe) },
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides if (active) Color(0xFFFF4D57) else Color(0xFFC4B2A8)) { content() }
    }
}

fun DrawScope.medallion(active: Boolean, breathe: Float) {
    val r = size.minDimension / 2
    val c = center
    if (active) drawCircle(
        Brush.radialGradient(listOf(Palette.BloodBright.copy(alpha = 0.35f + 0.3f * breathe), Color.Transparent), c, r * 1.6f),
        r * 1.6f, c,
    )
    drawCircle(Color.Black, r, c)
    val ring = Brush.sweepGradient(
        if (active) listOf(Color(0xFFE8737B), Color(0xFF4A0A10), Color(0xFFC0343E), Color(0xFF2A0306), Color(0xFFE8737B))
        else listOf(Metal.ironLight, Metal.ironDark, Color(0xFF7A6660), Color(0xFF120C0C), Metal.ironLight),
        c,
    )
    drawCircle(ring, r - 2.dp.toPx(), c, style = Stroke(3.5.dp.toPx()))
    drawCircle(
        Brush.radialGradient(
            listOf(if (active) Color(0xFF5A0C12) else Color(0xFF3A0A0E), Color(0xFF140809)),
            c - Offset(0f, r * 0.3f), r,
        ),
        r - 4.dp.toPx(), c,
    )
    drawCircle(Color.Black.copy(alpha = 0.6f), r - 4.dp.toPx(), c, style = Stroke(1.dp.toPx()))
    // Brillo del aro arriba a la izquierda.
    drawArc(
        Color.White.copy(alpha = 0.22f), 200f, 70f, false,
        topLeft = c - Offset(r - 2.dp.toPx(), r - 2.dp.toPx()),
        size = Size((r - 2.dp.toPx()) * 2, (r - 2.dp.toPx()) * 2),
        style = Stroke(1.2.dp.toPx()),
    )
}
