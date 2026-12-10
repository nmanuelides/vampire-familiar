package com.vampirefamiliar.core.ui.map

import com.vampirefamiliar.core.ui.ClanIcon
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.runtime.key
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Church
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocalPolice
import androidx.compose.material.icons.filled.Nightlife
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material.icons.filled.Yard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import kotlin.math.floor
import kotlin.math.ceil
import com.vampirefamiliar.core.data.detailLevels
import com.vampirefamiliar.core.data.MapTile
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.vampirefamiliar.core.data.MapRow
import com.vampirefamiliar.core.model.LocationIcon
import com.vampirefamiliar.core.model.MapLocation
import com.vampirefamiliar.core.model.TokenSide
import com.vampirefamiliar.core.rules.Health
import com.vampirefamiliar.core.rules.Movement
import com.vampirefamiliar.core.ui.Palette
import com.vampirefamiliar.core.ui.clanIcon
import com.vampirefamiliar.core.ui.items.fmtMeters
import kotlin.math.hypot
import kotlin.math.roundToInt

fun LocationIcon.vector(): ImageVector = when (this) {
    LocationIcon.HAVEN -> Icons.Filled.Home
    LocationIcon.ELYSIUM -> Icons.Filled.AccountBalance
    LocationIcon.DANGER -> Icons.Filled.Warning
    LocationIcon.OBJECTIVE -> Icons.Filled.Flag
    LocationIcon.FEEDING -> Icons.Filled.WaterDrop
    LocationIcon.SHOP -> Icons.Filled.Store
    LocationIcon.CHURCH -> Icons.Filled.Church
    LocationIcon.CEMETERY -> Icons.Filled.Yard
    LocationIcon.HOSPITAL -> Icons.Filled.LocalHospital
    LocationIcon.CLUB -> Icons.Filled.Nightlife
    LocationIcon.POLICE -> Icons.Filled.LocalPolice
    LocationIcon.SEWER -> Icons.Filled.Waves
    LocationIcon.PARK -> Icons.Filled.Park
    LocationIcon.MEETING -> Icons.Filled.Groups
}

fun TokenSide.color(): Color = when (this) {
    TokenSide.ALLY -> Palette.Gold
    TokenSide.ENEMY -> Palette.BloodBright
    TokenSide.NEUTRAL -> Palette.Ash
}

private data class Ring(val meters: Double, val label: String, val icon: ImageVector, val color: Color)

private data class Drag(val tokenId: String, val startXM: Double, val startYM: Double, val screen: Offset)

/**
 * Captured satellite map with real-scale tokens. Pinch to zoom/pan; tap a token to select it;
 * long-press a token to show walk/jog/run rings and drag it (players are limited by their wounds).
 */
@Composable
fun MapBoard(
    map: MapRow,
    image: ImageBitmap,
    tokens: List<BoardToken>,
    isMaster: Boolean,
    selectedId: String?,
    canDrag: (BoardToken) -> Boolean,
    onSelect: (String?) -> Unit,
    onMove: (tokenId: String, xM: Double, yM: Double) -> Unit,
    onMessage: (String) -> Unit,
    onLongPressEmpty: (xM: Double, yM: Double) -> Unit = { _, _ -> },
    onLocationTap: (MapLocation) -> Unit = {},
    /** Drawn above everything for the selected token (the radial menu), at its screen position. */
    selectedOverlay: (@Composable (BoardToken, Offset) -> Unit)? = null,
    /** Recortes de detalle (ver MapTile): se cargan los visibles al acercar. */
    loadTile: suspend (MapTile) -> ImageBitmap? = { null },
    /** Centro de lo que se está viendo, en metros: ahí aparece lo que se agrega. */
    onViewCenter: (xM: Double, yM: Double) -> Unit = { _, _ -> },
    /** Eligiendo objetivo: se marcan los alcances del atacante y solo se pueden tocar los que llegan. */
    targeting: TargetingView? = null,
    onTarget: (tokenId: String) -> Unit = {},
    /** A quién le toca en combate: lleva un halo. */
    currentTurnId: String? = null,
    modifier: Modifier = Modifier,
) {
    val targetingNow by rememberUpdatedState(targeting)
    val density = LocalDensity.current
    // meters per image pixel (the capture is north-up and axis aligned)
    val mpp = map.widthM / image.width

    BoxWithConstraints(modifier.fillMaxSize().clipToBounds().background(Palette.Abyss)) {
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        val fit = minOf(w / image.width, h / image.height)
        var scale by remember(image) { mutableFloatStateOf(fit) }
        var offset by remember(image) { mutableStateOf(Offset((w - image.width * fit) / 2, (h - image.height * fit) / 2)) }
        var drag by remember { mutableStateOf<Drag?>(null) }
        // Al soltar después de mantener presionado, los rangos quedan fijos hasta tocar de nuevo la ficha.
        var pinned by remember { mutableStateOf<String?>(null) }

        fun toScreen(xM: Double, yM: Double) = Offset((xM / mpp).toFloat() * scale + offset.x, (yM / mpp).toFloat() * scale + offset.y)
        fun toWorld(p: Offset) = ((p.x - offset.x) / scale * mpp) to ((p.y - offset.y) / scale * mpp)
        fun metersToPx(m: Double) = (m / mpp).toFloat() * scale

        // Las fichas acompañan el zoom (ocupan ~2,5 m del mapa), entre 20 y 52 dp para que se puedan tocar.
        val tokenPx = with(density) { metersToPx(TOKEN_METERS).coerceIn(20.dp.toPx(), 52.dp.toPx()) }
        val tokenSize = with(density) { tokenPx.toDp() }
        val compact = tokenSize < 34.dp

        LaunchedEffect(image) { scale = fit; offset = Offset((w - image.width * fit) / 2, (h - image.height * fit) / 2) }

        LaunchedEffect(image) {
            snapshotFlow { toWorld(Offset(w / 2, h / 2)) }.collect { (x, y) ->
                onViewCenter(x.coerceIn(0.0, map.widthM), y.coerceIn(0.0, map.heightM))
            }
        }

        // Detalle: con la imagen ampliada más de ~1,15× se usan recortes con el doble (o 4×) de resolución.
        val levels = map.detailLevels
        val tiles = remember(map.imagePath) { mutableStateMapOf<MapTile, ImageBitmap>() }
        val recent = remember(map.imagePath) { ArrayDeque<MapTile>() }
        val wanted by remember(map.imagePath, levels) {
            derivedStateOf {
                if (levels == 0) return@derivedStateOf emptyList<MapTile>()
                val level = when {
                    scale <= 1.15f -> 0
                    scale <= 2.3f -> 1
                    else -> 2
                }.coerceAtMost(levels)
                if (level == 0) return@derivedStateOf emptyList<MapTile>()
                val n = 1 shl level
                val tw = image.width.toFloat() / n
                val th = image.height.toFloat() / n
                val x0 = ((-offset.x / scale) / tw).toInt().coerceIn(0, n - 1)
                val x1 = (((w - offset.x) / scale) / tw).toInt().coerceIn(0, n - 1)
                val y0 = ((-offset.y / scale) / th).toInt().coerceIn(0, n - 1)
                val y1 = (((h - offset.y) / scale) / th).toInt().coerceIn(0, n - 1)
                (y0..y1).flatMap { y -> (x0..x1).map { x -> MapTile(level, x, y) } }
            }
        }
        LaunchedEffect(wanted) {
            for (t in wanted) {
                if (t in tiles) { recent.remove(t); recent.addLast(t); continue }
                val bmp = loadTile(t) ?: continue
                tiles[t] = bmp
                recent.addLast(t)
                // Pocas en memoria: cada recorte pesa lo mismo que la imagen completa.
                while (recent.size > 10) {
                    val old = recent.firstOrNull { it !in wanted } ?: break
                    recent.remove(old); tiles.remove(old)
                }
            }
        }

        // Background: image, pan/zoom, tap to deselect, long-press for master tools.
        Canvas(
            Modifier.fillMaxSize()
                .pointerInput(image) {
                    detectTransformGestures { centroid, pan, zoom, _ ->
                        val newScale = (scale * zoom).coerceIn(fit * 0.5f, fit * 12f)
                        offset = (offset - centroid) * (newScale / scale) + centroid + pan
                        scale = newScale
                    }
                }
                .pointerInput(image) {
                    detectTapGestures(
                        onTap = { pinned = null; onSelect(null) },
                        onLongPress = { p -> if (isMaster) toWorld(p).let { (x, y) -> onLongPressEmpty(x, y) } },
                    )
                },
        ) {
            drawImage(
                image,
                dstOffset = IntOffset(offset.x.roundToInt(), offset.y.roundToInt()),
                dstSize = IntSize((image.width * scale).roundToInt(), (image.height * scale).roundToInt()),
            )
            // Los recortes de menor nivel quedan debajo mientras bajan los de más detalle.
            tiles.entries.sortedBy { it.key.level }.forEach { (t, bmp) ->
                val n = 1 shl t.level
                val tw = image.width * scale / n
                val th = image.height * scale / n
                val left = offset.x + t.x * tw
                val top = offset.y + t.y * th
                if (left > size.width || top > size.height || left + tw < 0 || top + th < 0) return@forEach
                drawImage(
                    bmp,
                    dstOffset = IntOffset(floor(left).toInt(), floor(top).toInt()),
                    dstSize = IntSize(ceil(tw).toInt() + 1, ceil(th).toInt() + 1),
                    filterQuality = FilterQuality.Medium,
                )
            }
        }

        // Movement rings while a token is held, or pinned after releasing it.
        val d = drag
        val ringToken = (d?.tokenId ?: pinned)?.let { id -> tokens.firstOrNull { it.id == id } }
        if (ringToken != null) {
            val dragged = ringToken
            val ranges = Movement.ranges(dragged.row.sheet)
            val limit = if (isMaster) Double.MAX_VALUE else Movement.limit(dragged.row.sheet)
            val rings = listOf(
                Ring(ranges.walk, "Caminar", Icons.AutoMirrored.Filled.DirectionsWalk, Palette.Bone),
                Ring(ranges.jog, "Trotar", Icons.AutoMirrored.Filled.DirectionsRun, Palette.Gold),
                Ring(ranges.run, "Correr", Icons.Filled.Speed, Palette.BloodBright),
            )
            val center = if (d != null) toScreen(d.startXM, d.startYM) else toScreen(ringToken.token.xM, ringToken.token.yM)
            Canvas(Modifier.fillMaxSize()) {
                rings.asReversed().forEach { r ->
                    val allowed = r.meters <= limit
                    val radius = metersToPx(r.meters)
                    drawCircle(r.color.copy(alpha = if (allowed) 0.12f else 0.04f), radius, center)
                    drawCircle(
                        if (allowed) r.color else Palette.Ash, radius, center,
                        style = Stroke(2.dp.toPx(), pathEffect = if (allowed) null else PathEffect.dashPathEffect(floatArrayOf(16f, 12f))),
                    )
                }
                if (d != null) drawLine(Palette.Bone, center, d.screen, 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
            }
            rings.forEach { r ->
                val p = center - Offset(0f, metersToPx(r.meters))
                val allowed = r.meters <= limit
                Row(
                    Modifier.offset { IntOffset((p.x - 40.dp.toPx()).roundToInt(), (p.y - 12.dp.toPx()).roundToInt()) }
                        .width(80.dp).alpha(if (allowed) 1f else 0.45f)
                        .background(Palette.Abyss.copy(alpha = 0.8f), RoundedCornerShape(10.dp)).padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(r.icon, r.label, tint = if (allowed) r.color else Palette.Ash, modifier = Modifier.size(16.dp))
                    Text(" ${fmtMeters(r.meters)} m", style = MaterialTheme.typography.labelSmall, color = Palette.Bone)
                }
            }
            if (d != null) {
            val (x, y) = toWorld(d.screen)
            val dist = hypot(x - d.startXM, y - d.startYM)
            val mode = when {
                dist <= ranges.walk -> "Caminando"
                dist <= ranges.jog -> "Trotando"
                dist <= ranges.run -> "Corriendo"
                else -> "Fuera de alcance"
            }
            Text(
                "${fmtMeters((dist * 10).roundToInt() / 10.0)} m · $mode",
                style = MaterialTheme.typography.labelLarge,
                color = if (dist > limit) Palette.BloodBright else Palette.Bone,
                modifier = Modifier.offset { IntOffset(d.screen.x.roundToInt() + 36, d.screen.y.roundToInt() - 64) }
                    .background(Palette.Abyss.copy(alpha = 0.85f), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 4.dp),
            )
            }
        }

        // Alcance del arma mientras se elige objetivo.
        val aim = targeting?.let { tv -> tokens.firstOrNull { it.id == tv.attackerId }?.let { tv to it } }
        if (aim != null) {
            val (tv, attacker) = aim
            val c0 = toScreen(attacker.token.xM, attacker.token.yM)
            val pulse by rememberInfiniteTransition("aim").animateFloat(0.4f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), "pulse")
            Canvas(Modifier.fillMaxSize()) {
                drawRect(Color.Black.copy(alpha = 0.25f))
                val maxR = metersToPx(tv.maxM)
                drawCircle(Palette.BloodBright.copy(alpha = 0.08f), maxR, c0)
                drawCircle(Palette.BloodBright.copy(alpha = 0.7f), maxR, c0,
                    style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f))))
                if (tv.effectiveM < tv.maxM) {
                    drawCircle(Palette.Gold.copy(alpha = 0.10f), metersToPx(tv.effectiveM), c0)
                    drawCircle(Palette.Gold.copy(alpha = 0.6f + 0.4f * pulse), metersToPx(tv.effectiveM), c0, style = Stroke(2.dp.toPx()))
                }
            }
        }

        // Special locations.
        map.locations.filter { isMaster || !it.hidden }.forEach { loc ->
            val p = toScreen(loc.xM, loc.yM)
            Column(
                Modifier.offset { IntOffset((p.x - 18.dp.toPx()).roundToInt(), (p.y - 18.dp.toPx()).roundToInt()) }
                    .alpha(if (loc.hidden) 0.5f else 1f)
                    .pointerInput(loc) { detectTapGestures { onLocationTap(loc) } },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.size(36.dp).clip(CircleShape).background(Palette.Abyss.copy(alpha = 0.85f)).border(1.5.dp, Palette.Gold, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Icon(loc.icon.vector(), loc.icon.label, tint = Palette.Gold, modifier = Modifier.size(20.dp)) }
                if (scale > fit * 1.5f) Text(loc.name, style = MaterialTheme.typography.labelSmall, color = Palette.Bone)
            }
        }

        // Mientras se arrastra, una ficha fantasma sigue al dedo; la real se queda en el origen.
        drag?.let { dd ->
            tokens.firstOrNull { it.id == dd.tokenId }?.let { t ->
                Box(
                    Modifier.offset { IntOffset((dd.screen.x - tokenPx / 2).roundToInt(), (dd.screen.y - tokenPx / 2).roundToInt()) }
                        .size(tokenSize).alpha(0.55f).clip(CircleShape).background(Palette.Night)
                        .border(2.dp, t.token.side.color(), CircleShape),
                )
            }
        }

        // Tokens.
        tokens.filter { isMaster || !it.token.hidden }.forEach { t -> key(t.id) {
            val sheet = t.row.sheet
            // La posición mostrada se anima hasta la real: caminar lento y parejo, trotar y correr más rápido y con más rebote.
            val pos = remember { Animatable(Offset(t.token.xM.toFloat(), t.token.yM.toFloat()), Offset.VectorConverter) }
            var gait by remember { mutableStateOf<Gait?>(null) }
            LaunchedEffect(t.token.xM, t.token.yM) {
                val target = Offset(t.token.xM.toFloat(), t.token.yM.toFloat())
                val from = pos.value
                val dist = (target - from).getDistance().toDouble()
                if (dist < 0.05) { pos.snapTo(target); return@LaunchedEffect }
                val r = Movement.ranges(sheet)
                val g = when {
                    dist <= r.walk -> Gait.WALK
                    dist <= r.jog -> Gait.JOG
                    else -> Gait.RUN
                }
                gait = g.copyFrom(from, dist)
                try {
                    pos.animateTo(target, tween((dist / g.speed * 1000).toInt().coerceIn(350, 2800), easing = g.easing))
                } finally { gait = null }
            }
            val moving = gait
            val bob = moving?.let { m ->
                val done = (pos.value - m.from).getDistance() / m.dist.toFloat()
                val steps = (m.dist / m.stride).coerceAtLeast(1.0)
                with(density) { (abs(sin(done * steps * PI)) * m.bounce.toPx()).toFloat() }
            } ?: 0f
            val p = toScreen(pos.value.x.toDouble(), pos.value.y.toDouble()) - Offset(0f, bob)
            val reachable = aim == null || t.id == aim.first.attackerId ||
                hypot(aim.second.token.xM - t.token.xM, aim.second.token.yM - t.token.yM) <= aim.first.maxM
            val myTurn = t.id == currentTurnId
            if (moving != null) Canvas(Modifier.fillMaxSize()) {
                drawLine(moving.color.copy(alpha = 0.7f), toScreen(moving.from.x.toDouble(), moving.from.y.toDouble()), p + Offset(0f, bob),
                    3.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f)))
            }
            Column(
                Modifier.layout { measurable, constraints ->
                    // Centrado horizontal sobre la posición, aunque el nombre sea más ancho que la ficha.
                    val placeable = measurable.measure(constraints)
                    layout(placeable.width, placeable.height) { placeable.place((p.x - placeable.width / 2f).roundToInt(), (p.y - tokenPx / 2).roundToInt()) }
                }
                    .alpha(if (!reachable) 0.3f else if (t.token.hidden) 0.5f else 1f)
                    .pointerInput(t.id) {
                        detectTapGestures {
                            pinned = null
                            val tv = targetingNow
                            if (tv == null) onSelect(t.id)
                            else if (t.id != tv.attackerId) {
                                val a = tokens.firstOrNull { it.id == tv.attackerId }
                                val d = a?.let { hypot(it.token.xM - t.token.xM, it.token.yM - t.token.yM) } ?: Double.MAX_VALUE
                                if (d <= tv.maxM) onTarget(t.id) else onMessage("Fuera de alcance (${fmtMeters(d)} m)")
                            }
                        }
                    }
                    .pointerInput(t.id, t.token.xM, t.token.yM, canDrag(t), targeting != null) {
                        if (!canDrag(t) || targeting != null) return@pointerInput
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                pinned = null
                                onSelect(t.id)
                                drag = Drag(t.id, t.token.xM, t.token.yM, toScreen(t.token.xM, t.token.yM))
                            },
                            onDrag = { change, amount ->
                                change.consume()
                                drag = drag?.let { it.copy(screen = it.screen + amount) }
                            },
                            onDragEnd = {
                                val dd = drag ?: return@detectDragGesturesAfterLongPress
                                drag = null
                                pinned = t.id
                                var (x, y) = toWorld(dd.screen)
                                val limit = if (isMaster) Double.MAX_VALUE else Movement.limit(sheet)
                                val dist = hypot(x - dd.startXM, y - dd.startYM)
                                if (dist > limit) {
                                    val k = limit / dist
                                    x = dd.startXM + (x - dd.startXM) * k
                                    y = dd.startYM + (y - dd.startYM) * k
                                    onMessage(if (limit <= 0.0) "No puede moverse" else "Máximo ${fmtMeters(limit)} m por sus heridas")
                                }
                                onMove(t.id, x.coerceIn(0.0, map.widthM), y.coerceIn(0.0, map.heightM))
                            },
                            onDragCancel = { drag = null },
                        )
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val selected = t.id == selectedId
                Box(
                    Modifier.size(tokenSize)
                        .drawBehind {
                            // Halo dorado para quien tiene el turno; mira roja para los objetivos posibles.
                            if (myTurn) drawCircle(Palette.Gold.copy(alpha = 0.55f), size.minDimension / 2 + 7.dp.toPx(), style = Stroke(3.dp.toPx()))
                            if (aim != null && reachable && t.id != aim.first.attackerId)
                                drawCircle(Palette.BloodBright, size.minDimension / 2 + 5.dp.toPx(), style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))))
                        }
                        .clip(CircleShape).background(Palette.Night)
                        .border(if (selected) (if (compact) 3.dp else 4.dp) else (if (compact) 1.5.dp else 2.5.dp), if (selected) Palette.Bone else t.token.side.color(), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (sheet.avatarUrl != null) AsyncImage(sheet.avatarUrl, sheet.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    else ClanIcon(sheet.clan, sheet.name, Modifier.size(tokenSize * 0.65f))
                    if (t.token.hidden) Icon(Icons.Filled.VisibilityOff, "Oculto", tint = Palette.Bone, modifier = Modifier.size(tokenSize * 0.35f).align(Alignment.TopEnd))
                }
                // Chiquitas, solo la ficha; el nombre aparece al acercarse (o si está seleccionada).
                if (!compact || selected) HealthPips(sheet.damage.size)
                if (!compact || selected) Text(sheet.name, style = MaterialTheme.typography.labelSmall, color = Palette.Bone, maxLines = 1,
                    modifier = Modifier.background(Palette.Abyss.copy(alpha = 0.7f), RoundedCornerShape(4.dp)).padding(horizontal = 4.dp))
            }
        } }

        ScaleBar(metersPerScreenPx = mpp / scale, modifier = Modifier.align(Alignment.BottomStart).padding(12.dp))

        val sel = tokens.firstOrNull { it.id == selectedId }
        if (selectedOverlay != null && sel != null && drag == null && pinned == null) {
            selectedOverlay(sel, toScreen(sel.token.xM, sel.token.yM))
        }
    }
}

private const val TOKEN_METERS = 2.5

/** Alcances para marcar en el mapa mientras se elige a quién atacar. */
data class TargetingView(val attackerId: String, val effectiveM: Double, val maxM: Double)

/** Cómo se anima un movimiento: velocidad en m/s, largo del paso y altura del rebote. */
private data class Gait(
    val speed: Double, val stride: Double, val bounce: Dp, val color: Color, val easing: Easing,
    val from: Offset = Offset.Zero, val dist: Double = 0.0,
) {
    fun copyFrom(from: Offset, dist: Double) = copy(from = from, dist = dist)

    companion object {
        val WALK = Gait(3.5, 1.4, 2.dp, Palette.Bone, LinearEasing)
        val JOG = Gait(7.0, 2.2, 4.dp, Palette.Gold, FastOutSlowInEasing)
        val RUN = Gait(14.0, 3.2, 6.dp, Palette.BloodBright, FastOutSlowInEasing)
    }
}

@Composable
private fun HealthPips(damage: Int) {
    Row(Modifier.padding(top = 2.dp)) {
        repeat(Health.LEVELS) { i ->
            Box(Modifier.padding(horizontal = 0.5.dp).size(6.dp, 4.dp).background(if (i < damage) Palette.BloodBright else Palette.Bone.copy(alpha = 0.6f)))
        }
    }
}

@Composable
private fun ScaleBar(metersPerScreenPx: Double, modifier: Modifier) {
    val density = LocalDensity.current
    val targetPx = with(density) { 120.dp.toPx() }
    val nice = listOf(1.0, 2.0, 5.0, 10.0, 20.0, 50.0, 100.0, 200.0, 500.0, 1000.0, 2000.0)
    val meters = nice.lastOrNull { it / metersPerScreenPx <= targetPx } ?: nice.first()
    val px = (meters / metersPerScreenPx).toFloat()
    Column(modifier.background(Palette.Abyss.copy(alpha = 0.7f), RoundedCornerShape(6.dp)).padding(6.dp)) {
        Text(if (meters >= 1000) "${fmtMeters(meters / 1000)} km" else "${fmtMeters(meters)} m", style = MaterialTheme.typography.labelSmall)
        Box(Modifier.width(with(density) { px.toDp() }).height(4.dp).background(Palette.Bone))
    }
}
