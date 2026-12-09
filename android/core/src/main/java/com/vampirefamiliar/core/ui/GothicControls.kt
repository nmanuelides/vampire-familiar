package com.vampirefamiliar.core.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.min
import kotlin.random.Random

/* ---------- Botones ---------- */

enum class ButtonKind { Blood, Iron, Ghost }

private val ButtonText = TextStyle(
    fontFamily = Gothic, fontSize = 15.sp, letterSpacing = 2.5.sp,
    shadow = Shadow(Color.Black, Offset(0f, 2f), 6f),
)

/** Botón principal: estandarte carmesí con relieve, halo que respira y un destello que lo recorre. */
@Composable
fun GothicButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable RowScope.() -> Unit) =
    OrnateButton(onClick, modifier, enabled, ButtonKind.Blood, content)

/** Secundario: estandarte de hierro. */
@Composable
fun IronButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable RowScope.() -> Unit) =
    OrnateButton(onClick, modifier, enabled, ButtonKind.Iron, content)

/** Terciario: texto con un filete que se enciende al tocarlo. */
@Composable
fun GhostButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable RowScope.() -> Unit) =
    OrnateButton(onClick, modifier, enabled, ButtonKind.Ghost, content)

@Composable
fun OrnateButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    kind: ButtonKind = ButtonKind.Blood,
    content: @Composable RowScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(if (pressed) 1f else 0f, spring(stiffness = 700f), label = "press")
    val transition = rememberInfiniteTransition("button")
    val offset = remember { Random.nextInt(0, 5200) }
    val sweep by transition.animateFloat(
        0f, 1f, infiniteRepeatable(tween(5200, easing = LinearEasing), initialStartOffset = StartOffset(offset)), "sweep",
    )
    val breathe by transition.animateFloat(
        0f, 1f, infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse), "breathe",
    )
    val ghost = kind == ButtonKind.Ghost
    // Los botones rojos gotean sangre por el borde de abajo.
    val drips = kind == ButtonKind.Blood && enabled
    val seed = remember { Random.nextInt(0, 10_000) }
    val clock = remember { mutableFloatStateOf(0f) }
    if (drips) LaunchedEffect(Unit) {
        val start = withFrameMillis { it }
        while (true) withFrameMillis { clock.floatValue = (it - start) / 1000f }
    }
    Row(
        modifier
            .defaultMinSize(minHeight = if (ghost) 40.dp else 48.dp)
            .graphicsLayer {
                val s = 1f - 0.035f * press
                scaleX = s; scaleY = s
                alpha = if (enabled) 1f else 0.42f
            }
            .drawBehind {
                if (ghost) drawGhost(press) else drawBanner(kind, enabled, sweep, breathe, press)
                if (drips) drawButtonDrips(seed, clock.floatValue)
            }
            .clickable(interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = if (ghost) 12.dp else 30.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides if (ghost) Color(0xFFD9C3B5) else Palette.Bone,
            LocalTextStyle provides ButtonText,
        ) { content() }
    }
}

private fun DrawScope.drawBanner(kind: ButtonKind, enabled: Boolean, sweep: Float, breathe: Float, press: Float) {
    val blood = kind == ButtonKind.Blood
    val point = min(16.dp.toPx(), size.height / 2)
    val path = bannerPath(size, point)
    if (enabled) {
        val g = (if (blood) 0.18f + 0.16f * breathe else 0.05f) + 0.55f * press
        for (i in 1..4) drawPath(path, Palette.BloodBright.copy(alpha = g / (i * 1.5f)), style = Stroke((i * 4).dp.toPx()))
    }
    drawPath(
        path,
        Brush.verticalGradient(
            if (blood) listOf(Color(0xFF9A1520), Color(0xFF5E0910), Color(0xFF2A0306))
            else listOf(Color(0xFF2E2426), Color(0xFF181112), Color(0xFF0C0808)),
        ),
    )
    val inset = 3.5.dp.toPx()
    val inner = bannerPath(size, point - inset * 0.6f, inset)
    clipPath(path) {
        // Relieve: luz arriba, sombra abajo.
        drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.Transparent, Color.Black.copy(alpha = 0.45f))))
        // Brillo al tocar, desde el centro.
        if (press > 0f) drawCircle(
            Brush.radialGradient(listOf(Color(0xFFFF7A82).copy(alpha = 0.45f * press), Color.Transparent), center, size.width / 2),
            size.width / 2, center,
        )
        // Destello: una banda de luz cruza el botón en el primer 30 % del ciclo.
        if (enabled && sweep < 0.3f) {
            val u = sweep / 0.3f
            val x = -size.width * 0.3f + size.width * 1.6f * u
            val band = 46.dp.toPx()
            drawRect(
                Brush.linearGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = if (blood) 0.28f else 0.16f), Color.Transparent),
                    start = Offset(x - band, 0f), end = Offset(x + band * 0.4f, size.height),
                ),
            )
        }
    }
    drawPath(inner, (if (blood) Color(0xFFFF8A90) else Metal.ironLight).copy(alpha = 0.35f), style = Stroke(1.dp.toPx()))
    drawPath(path, Color.Black, style = Stroke(3.dp.toPx()))
    drawPath(path, if (blood) Metal.bloodRim(size) else Metal.rim(size), style = Stroke(1.8.dp.toPx()))
    // Rombos en las puntas.
    val y = size.height / 2
    val fill = Brush.linearGradient(listOf(Color(0xFFE0B080), Metal.brass))
    diamond(Offset(point * 0.95f + 4.dp.toPx(), y), 3.5.dp.toPx(), fill)
    diamond(Offset(size.width - point * 0.95f - 4.dp.toPx(), y), 3.5.dp.toPx(), fill)
}

/** Dos o tres chorritos que cuelgan del borde inferior del estandarte y sueltan gotas. */
private fun DrawScope.drawButtonDrips(seed: Int, time: Float) {
    val point = min(16.dp.toPx(), size.height / 2)
    val span = size.width - 2 * point - 16.dp.toPx()
    if (span <= 0f) return
    val n = if (size.width > 220.dp.toPx()) 3 else 2
    repeat(n) { i ->
        val k = seed * 7 + i * 13
        val drip = Drip(
            x = point + 8.dp.toPx() + span * ((i + 0.15f + 0.7f * hash01(k)) / n),
            width = (4f + 3f * hash01(k + 1)).dp.toPx(),
            maxLen = (7f + 16f * hash01(k + 2)).dp.toPx(),
            fall = (40f + 50f * hash01(k + 3)).dp.toPx(),
            period = 5f + 7f * hash01(k + 4),
            phase = hash01(k + 5),
        )
        drawDrip(drip, top = size.height - 1.5.dp.toPx(), time = time)
    }
}

private fun DrawScope.drawGhost(press: Float) {
    val y = size.height - 4.dp.toPx()
    val a = 0.35f + 0.65f * press
    drawLine(
        Brush.horizontalGradient(listOf(Color.Transparent, Palette.BloodBright.copy(alpha = a), Color.Transparent)),
        Offset(0f, y), Offset(size.width, y), 1.2.dp.toPx(),
    )
    if (press > 0f) drawRect(
        Brush.radialGradient(listOf(Palette.Crimson.copy(alpha = 0.35f * press), Color.Transparent), center, size.width / 1.5f),
    )
}

/** Botón de acción flotante (reemplaza a ExtendedFloatingActionButton). */
@Composable
fun GothicFab(
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    text: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") containerColor: Color = Color.Unspecified,
) = GothicButton(onClick, modifier.height(58.dp)) { icon(); text() }

/* ---------- Campos ---------- */

/** Campo hundido con borde de hierro que se enciende en rojo al enfocarlo. */
@Composable
fun GothicField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    label: (@Composable () -> Unit)? = null,
    placeholder: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    isError: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
) = OutlinedTextField(
    value, onValueChange, modifier,
    enabled = enabled, readOnly = readOnly, label = label, placeholder = placeholder,
    leadingIcon = leadingIcon, trailingIcon = trailingIcon, supportingText = supportingText, isError = isError,
    visualTransformation = visualTransformation, keyboardOptions = keyboardOptions, keyboardActions = keyboardActions,
    singleLine = singleLine, maxLines = maxLines, minLines = minLines,
    shape = ChamferShape(7.dp),
    colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Palette.BloodBright,
        unfocusedBorderColor = Color(0xFF4E3C39),
        disabledBorderColor = Color(0xFF2A2020),
        focusedContainerColor = Color(0xE6080506),
        unfocusedContainerColor = Color(0xB3080506),
        disabledContainerColor = Color(0x80080506),
        focusedLabelColor = Palette.BloodBright,
        unfocusedLabelColor = Palette.Ash,
        cursorColor = Palette.BloodBright,
        focusedTextColor = Palette.Bone,
        unfocusedTextColor = Palette.Bone,
    ),
)

/* ---------- Diálogos ---------- */

/** Entrada con rebote y fundido. */
@Composable
fun Modifier.popIn(): Modifier {
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = 320f)) }
    return graphicsLayer {
        val v = appear.value
        alpha = v.coerceIn(0f, 1f)
        scaleX = 0.9f + 0.1f * v; scaleY = 0.9f + 0.1f * v
        translationY = (1f - v) * 24.dp.toPx()
    }
}

/** Reemplaza a AlertDialog: mismo uso, con marco ornamentado y gema. */
@Composable
fun GothicAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
) {
    Dialog(onDismissRequest, DialogProperties(usePlatformDefaultWidth = false)) {
        GothicPanel(modifier.popIn().padding(24.dp).widthIn(min = 300.dp, max = 560.dp), crest = true) {
            Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (icon != null) Medallion(Modifier.align(Alignment.CenterHorizontally), size = 52.dp, active = true) { icon() }
                if (title != null) {
                    CompositionLocalProvider(
                        LocalTextStyle provides MaterialTheme.typography.titleLarge.copy(brush = Metal.silverText, letterSpacing = 2.sp),
                    ) { Box(Modifier.align(Alignment.CenterHorizontally)) { title() } }
                    OrnateDivider()
                }
                if (text != null) CompositionLocalProvider(LocalTextStyle provides MaterialTheme.typography.bodyMedium) { text() }
                Row(
                    Modifier.align(Alignment.End),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    dismissButton?.invoke()
                    confirmButton()
                }
            }
        }
    }
}

/* ---------- Barra de progreso ---------- */

@Composable
fun BloodBar(progress: Float, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition("bar")
    val shine by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(1600, easing = LinearEasing)), "shine")
    Box(
        modifier.height(14.dp).drawBehind {
            val track = chamferPath(size, 4.dp.toPx())
            drawPath(track, Color(0xFF0A0607))
            clipPath(track) {
                val w = size.width * progress.coerceIn(0f, 1f)
                drawRect(
                    Brush.verticalGradient(listOf(Color(0xFFE0333D), Color(0xFF8E1119), Color(0xFF3A0508))),
                    size = size.copy(width = w),
                )
                val x = w * shine
                drawRect(
                    Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.3f), Color.Transparent), x - 30.dp.toPx(), x),
                    topLeft = Offset(x - 30.dp.toPx(), 0f), size = size.copy(width = 30.dp.toPx()),
                )
            }
            drawPath(track, Metal.rim(size), style = Stroke(1.5.dp.toPx()))
        },
    )
}

/* ---------- Navegación ---------- */

data class NavEntry(val label: String, val icon: ImageVector)

/** Riel lateral de medallones (tablet). [footer] va abajo de todo. */
@Composable
fun GothicRail(
    entries: List<NavEntry>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    header: @Composable () -> Unit = {},
    footer: @Composable () -> Unit = {},
) {
    Column(
        modifier
            .fillMaxHeight()
            .width(108.dp)
            .drawBehind {
                drawRect(Brush.horizontalGradient(listOf(Color(0xF0070405), Color(0xE0140B0D))))
                val x = size.width - 1.dp.toPx()
                drawLine(Metal.rim(size), Offset(x, 0f), Offset(x, size.height), 2.dp.toPx())
                drawLine(
                    Brush.verticalGradient(listOf(Color.Transparent, Palette.Crimson, Color.Transparent)),
                    Offset(x - 4.dp.toPx(), 0f), Offset(x - 4.dp.toPx(), size.height), 1.dp.toPx(),
                )
            }
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        header()
        entries.forEachIndexed { i, e -> NavMedallion(e, i == selected) { onSelect(i) } }
        Spacer(Modifier.weight(1f))
        footer()
    }
}

/** Barra inferior de medallones (teléfono). */
@Composable
fun GothicTabBar(entries: List<NavEntry>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .drawBehind {
                drawRect(Brush.verticalGradient(listOf(Color(0xE0140B0D), Color(0xF5070405))))
                drawLine(Metal.rim(size), Offset(0f, 1.dp.toPx()), Offset(size.width, 1.dp.toPx()), 2.dp.toPx())
                drawLine(
                    Brush.horizontalGradient(listOf(Color.Transparent, Palette.Crimson, Color.Transparent)),
                    Offset(0f, 5.dp.toPx()), Offset(size.width, 5.dp.toPx()), 1.dp.toPx(),
                )
                gem(Offset(size.width / 2, 1.dp.toPx()), 5.dp.toPx(), 0.4f)
            }
            .padding(top = 14.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        entries.forEachIndexed { i, e -> NavMedallion(e, i == selected, size = 48.dp) { onSelect(i) } }
    }
}

@Composable
fun NavMedallion(entry: NavEntry, active: Boolean, size: Dp = 54.dp, badge: Boolean = false, onClick: () -> Unit) {
    val scale by animateFloatAsState(if (active) 1.08f else 1f, spring(dampingRatio = 0.5f), label = "nav")
    Column(
        Modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box {
            Medallion(size = size, active = active) { Icon(entry.icon, entry.label, Modifier.size(size * 0.45f)) }
            if (badge) Box(
                Modifier.align(Alignment.TopEnd).size(14.dp).drawBehind { gem(center, 6.dp.toPx(), 0.8f) },
            )
        }
        Text(
            entry.label.uppercase(),
            style = TextStyle(
                fontFamily = Gothic, fontSize = 10.sp, letterSpacing = 1.5.sp,
                color = if (active) Palette.Bone else Palette.Ash,
                shadow = if (active) Shadow(Palette.BloodBright, Offset.Zero, 12f) else null,
            ),
        )
    }
}

/* ---------- Tarjeta-estandarte ---------- */

/**
 * Fila como las de la referencia: medallón a la izquierda, estandarte con título espaciado y
 * subtítulo. Brilla al tocarla.
 */
@Composable
fun BannerCard(
    title: String,
    subtitle: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    medallion: @Composable BoxScope.() -> Unit,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val glow by animateFloatAsState(if (pressed) 1f else 0f, tween(180), label = "card")
    Row(
        modifier
            .height(92.dp)
            .graphicsLayer { val s = 1f - 0.015f * glow; scaleX = s; scaleY = s }
            .then(if (onClick != null) Modifier.clickable(interaction, null, onClick = onClick) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.CenterStart) {
            Box(
                Modifier.fillMaxWidth().padding(start = 40.dp).height(72.dp).drawBehind {
                    val point = 22.dp.toPx()
                    val path = bannerPath(size, point)
                    if (glow > 0f) for (i in 1..3) drawPath(path, Palette.BloodBright.copy(alpha = 0.25f * glow / i), style = Stroke((i * 5).dp.toPx()))
                    drawPath(path, Brush.horizontalGradient(listOf(Color(0xF0230A0E), Color(0xF0160709), Color(0xF0200A0D))))
                    clipPath(path) {
                        drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.08f), Color.Transparent, Color.Black.copy(alpha = 0.5f))))
                        drawCircle(
                            Brush.radialGradient(listOf(Palette.Crimson.copy(alpha = 0.25f + 0.3f * glow), Color.Transparent), Offset(size.width * 0.3f, size.height / 2), size.width * 0.5f),
                            size.width * 0.5f, Offset(size.width * 0.3f, size.height / 2),
                        )
                    }
                    drawPath(bannerPath(size, point - 3.dp.toPx(), 4.dp.toPx()), Palette.Crimson.copy(alpha = 0.5f + 0.5f * glow), style = Stroke(1.dp.toPx()))
                    drawPath(path, Color.Black, style = Stroke(3.dp.toPx()))
                    drawPath(path, Metal.rim(size), style = Stroke(1.8.dp.toPx()))
                },
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 52.dp, end = 28.dp).align(Alignment.CenterStart),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            title.uppercase(), maxLines = 1,
                            style = TextStyle(
                                fontFamily = Gothic, fontSize = 18.sp, letterSpacing = 3.sp,
                                brush = Metal.silverText, shadow = Shadow(Color.Black, Offset(0f, 2f), 6f),
                            ),
                        )
                        Text(subtitle.uppercase(), maxLines = 1, style = TextStyle(fontSize = 10.sp, letterSpacing = 1.5.sp, color = Color(0xFFB89A90)))
                    }
                    trailing()
                }
            }
            Medallion(Modifier.padding(start = 2.dp), size = 80.dp, active = glow > 0.5f, content = medallion)
        }
    }
}
