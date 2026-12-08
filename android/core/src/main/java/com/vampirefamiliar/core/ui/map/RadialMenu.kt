package com.vampirefamiliar.core.ui.map

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import com.vampirefamiliar.core.ui.ChamferShape
import com.vampirefamiliar.core.ui.medallion
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.vampirefamiliar.core.ui.Palette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class RadialItem(
    val key: String,
    val label: String,
    val icon: ImageVector? = null,
    val badge: String? = null,
    val enabled: Boolean = true,
    val tint: Color = Palette.Bone,
    /** Custom face instead of icon (e.g. the health pips). */
    val face: (@Composable () -> Unit)? = null,
)

private val ButtonSize = 54.dp

/**
 * Ring of buttons around [center]. When [outer] is set, a second, larger ring wraps the first
 * (which greys out); its items fan out around the anchor item's angle.
 */
@Composable
fun RadialMenu(
    center: Offset,
    inner: List<RadialItem>,
    outer: List<RadialItem>?,
    outerAnchor: String?,
    centerLabel: String?,
    onInner: (RadialItem) -> Unit,
    onOuter: (RadialItem) -> Unit,
    onDismissOuter: () -> Unit,
    onDismiss: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val half = with(density) { (minOf(constraints.maxWidth, constraints.maxHeight) / 2).toDp() }
        // Fit both rings on a phone; give the tablet more air.
        val outerR: Dp = minOf(half - ButtonSize / 2 - 20.dp, 210.dp).coerceAtLeast(150.dp)
        val ringGap = 78.dp
        val innerR: Dp = maxOf(outerR - ringGap, 82.dp)
        val innerPx = with(density) { innerR.toPx() }
        val outerPx = with(density) { outerR.toPx() }

        val open = remember { Animatable(0f) }
        LaunchedEffect(Unit) { open.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)) }
        val outerOpen = remember { Animatable(0f) }
        LaunchedEffect(outer, outerAnchor) {
            outerOpen.snapTo(0f)
            if (outer != null) outerOpen.animateTo(1f, spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow))
        }

        // Tap outside: close the outer ring first, then the whole menu.
        Box(Modifier.fillMaxSize().pointerInput(outer) {
            detectTapGestures { if (outer != null) onDismissOuter() else onDismiss() }
        })

        Canvas(Modifier.fillMaxSize()) {
            val r = innerPx * open.value
            drawCircle(Color.Black.copy(alpha = 0.55f), r + ButtonSize.toPx() * 0.75f, center)
            drawCircle(Palette.Crimson.copy(alpha = 0.8f), r, center, style = Stroke(1.5.dp.toPx()))
            drawCircle(Palette.DeepRed, r + ButtonSize.toPx() * 0.75f, center, style = Stroke(1.dp.toPx()))
            if (outer != null) {
                val ro = outerPx * outerOpen.value
                val band = ButtonSize.toPx() * 0.8f
                drawCircle(Color.Black.copy(alpha = 0.5f * outerOpen.value), ro + band, center, style = Stroke(band * 2))
                drawCircle(Palette.BloodBright.copy(alpha = 0.8f * outerOpen.value), ro, center, style = Stroke(1.5.dp.toPx()))
            }
        }

        val step = 2 * PI / inner.size
        inner.forEachIndexed { i, item ->
            val angle = -PI / 2 + i * step
            val pos = center + Offset((cos(angle) * innerPx * open.value).toFloat(), (sin(angle) * innerPx * open.value).toFloat())
            RadialButton(
                item, pos, scale = open.value,
                dimmed = outer != null && item.key != outerAnchor,
                onClick = { if (outer != null) onDismissOuter() else if (item.enabled) onInner(item) },
            )
        }

        if (outer != null) {
            val anchorIndex = inner.indexOfFirst { it.key == outerAnchor }.coerceAtLeast(0)
            val anchorAngle = -PI / 2 + anchorIndex * step
            val arcStep = (with(density) { (ButtonSize + 22.dp).toPx() } / outerPx).toDouble()
            outer.forEachIndexed { i, item ->
                val angle = anchorAngle + (i - (outer.size - 1) / 2.0) * arcStep
                val radius = outerPx * outerOpen.value
                val pos = center + Offset((cos(angle) * radius).toFloat(), (sin(angle) * radius).toFloat())
                RadialButton(item, pos, scale = outerOpen.value, dimmed = false, onClick = { if (item.enabled) onOuter(item) })
            }
        }

        if (centerLabel != null) {
            Text(
                centerLabel, style = MaterialTheme.typography.labelSmall, color = Palette.BloodBright, textAlign = TextAlign.Center,
                modifier = Modifier.offset { IntOffset((center.x - 60.dp.toPx()).roundToInt(), (center.y + 34.dp.toPx()).roundToInt()) }
                    .width(120.dp).background(Palette.Abyss.copy(alpha = 0.85f), RoundedCornerShape(6.dp)).padding(4.dp),
            )
        }
    }
}

@Composable
private fun RadialButton(item: RadialItem, pos: Offset, scale: Float, dimmed: Boolean, onClick: () -> Unit) {
    val labelWidth = 92.dp
    Column(
        Modifier
            .offset { IntOffset((pos.x - labelWidth.toPx() / 2).roundToInt(), (pos.y - ButtonSize.toPx() / 2).roundToInt()) }
            .width(labelWidth)
            .scale(scale.coerceIn(0f, 1.2f))
            .alpha(if (dimmed) 0.3f else if (item.enabled) 1f else 0.45f),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(ButtonSize)
                .drawBehind { medallion(active = item.enabled && !dimmed, breathe = 0.3f) }
                .clip(CircleShape)
                .pointerInput(item.key, item.enabled, dimmed) { detectTapGestures { onClick() } },
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                when {
                    item.face != null -> item.face.invoke()
                    item.icon != null -> Icon(item.icon, item.label, tint = item.tint, modifier = Modifier.size(22.dp))
                }
                item.badge?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = Palette.Bone, maxLines = 1) }
            }
        }
        Text(
            item.label, style = MaterialTheme.typography.labelSmall, color = Palette.Bone, maxLines = 2,
            overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 3.dp).background(Palette.Abyss.copy(alpha = 0.85f), ChamferShape(4.dp))
                .border(1.dp, Palette.DeepRed, ChamferShape(4.dp)).padding(horizontal = 6.dp, vertical = 1.dp),
        )
    }
}
