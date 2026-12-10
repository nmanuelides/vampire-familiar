package com.vampirefamiliar.core.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vampirefamiliar.core.ui.popIn
import com.vampirefamiliar.core.data.TraitInfo
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.window.Popup
import com.vampirefamiliar.core.model.Priority
import com.vampirefamiliar.core.rules.Pool
import com.vampirefamiliar.core.rules.Trait
import com.vampirefamiliar.core.ui.ChamferShape
import com.vampirefamiliar.core.ui.DotRating
import com.vampirefamiliar.core.ui.Palette

/*
 * Piezas de la hoja del vampiro. Reglas de espaciado, para que todo respire igual:
 *  - dentro de una sección los bloques van separados 12 dp y las filas de rasgos miden 40 dp;
 *  - entre secciones hay 16 dp;
 *  - los títulos van en Fondamento rojo, los datos en serif hueso y las aclaraciones en serif gris.
 */

private val SectionShape = ChamferShape(10.dp)

/** Columnas que se acomodan al ancho: 3 en tablet apaisada, 2 en tablet vertical, 1 en celular. */
@Composable
fun AdaptiveColumns(@Suppress("UNUSED_PARAMETER") wide: Boolean, vararg sections: @Composable ColumnScope.() -> Unit) =
    SheetColumns(*sections)

@Composable
fun SheetColumns(vararg sections: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val cols = when {
            maxWidth >= 920.dp -> minOf(3, sections.size)
            maxWidth >= 600.dp -> minOf(2, sections.size)
            else -> 1
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.Top) {
            for (c in 0 until cols) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    sections.forEachIndexed { i, s -> if (i % cols == c) SheetSection(content = s) }
                }
            }
        }
    }
}

/**
 * Sección de la hoja: fondo oscuro translúcido, borde fino con esquinas cortadas y el contenido
 * con aire parejo. Se ajusta a lo que tiene adentro (no se estira).
 */
@Composable
fun SheetSection(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color(0xD9140C0E), Color(0xD90B0708))), SectionShape)
            .border(1.dp, Brush.verticalGradient(listOf(Color(0xFF6B1F25), Color(0xFF2A1416))), SectionShape)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

/** Título de sección con filete degradado debajo. */
@Composable
fun SectionTitle(title: String, trailing: String? = null, trailingColor: Color = Palette.Ash) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title.uppercase(), style = MaterialTheme.typography.labelLarge, color = Palette.BloodBright, modifier = Modifier.weight(1f))
            if (trailing != null) Text(trailing, style = MaterialTheme.typography.labelLarge, color = trailingColor)
        }
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier.fillMaxWidth().height(1.dp).drawBehind {
                drawRect(Brush.horizontalGradient(listOf(Palette.BloodBright.copy(alpha = 0.8f), Palette.DeepRed, Color.Transparent)))
            },
        )
    }
}

/** "gastados / presupuesto"; en rojo lo que se pasa y se cobra en gratuitos. */
@Composable
fun PoolTitle(title: String, pool: Pool) {
    val color = when {
        pool.remaining > 0 -> Palette.Gold
        pool.overflow > 0 -> Palette.BloodBright
        else -> Palette.Ash
    }
    val text = if (pool.overflow > 0) "${pool.budget}/${pool.budget} +${pool.overflow}" else "${pool.spent}/${pool.budget}"
    SectionTitle(title, text, color)
}

/** Texto de ayuda: serif chico gris. */
@Composable
fun Hint(text: String, color: Color = Palette.Ash, modifier: Modifier = Modifier) =
    Text(text, modifier, style = MaterialTheme.typography.bodySmall, color = color)

/** Elección entre opciones excluyentes, como pestañas chicas con borde. */
@Composable
fun <T> Segmented(options: List<T>, selected: T, label: (T) -> String, modifier: Modifier = Modifier, onSelect: (T) -> Unit) {
    Row(modifier.fillMaxWidth().border(1.dp, Palette.DeepRed, SectionShape)) {
        options.forEachIndexed { i, o ->
            val on = o == selected
            Box(
                Modifier.weight(1f).heightIn(min = 40.dp)
                    .background(if (on) Brush.verticalGradient(listOf(Color(0xFF8E1520), Color(0xFF4A070D))) else Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent)))
                    .clickable { onSelect(o) }
                    .then(if (i > 0) Modifier.drawBehind { drawLine(Palette.DeepRed, Offset(0f, 0f), Offset(0f, size.height), 1.dp.toPx()) } else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                Text(label(o), style = MaterialTheme.typography.labelLarge, color = if (on) Palette.Bone else Palette.Ash, maxLines = 1)
            }
        }
    }
}

/** Prioridad de un grupo: 7 / 5 / 3 (o 13 / 9 / 5). */
@Composable
fun PriorityPicker(current: Priority, budgets: Map<Priority, Int>, onPick: (Priority) -> Unit) =
    Segmented(Priority.entries, current, { budgets.getValue(it).toString() }, onSelect = onPick)

/** Fila de rasgo: nombre a la izquierda, puntos a la derecha, siempre 40 dp de alto. */
@Composable
fun TraitRow(
    label: String,
    value: Int,
    max: Int,
    enabled: Boolean = true,
    hint: String? = null,
    info: TraitInfo.Info? = null,
    onRequest: (Int) -> Unit,
) {
    Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            InfoTip(label, info, value) {
                Text(label, style = MaterialTheme.typography.titleSmall, color = if (enabled) Palette.Bone else Palette.Ash,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (hint != null) Hint(hint)
        }
        DotRating(value, max = max, enabled = enabled, dotSize = if (max > 5) 15.dp else 18.dp, onRequest = onRequest)
    }
}

@Composable
fun TraitRow(label: String, trait: Trait, vm: CharacterEditorViewModel, max: Int = 5, enabled: Boolean = true, mode: EditMode) {
    val hint = if (mode == EditMode.EXPERIENCE) vm.xpCost(trait)?.let { "+1 = $it PX" } else null
    TraitRow(label, vm.value(trait), max, enabled, hint, TraitInfo.of(trait.infoKey)) { vm.request(trait, it) }
}

/** Clave de [TraitInfo] para cada rasgo. */
val Trait.infoKey: String
    get() = when (this) {
        is Trait.Attr -> a.name
        is Trait.Abil -> a.name
        is Trait.Disc -> d.name
        is Trait.Bg -> b.name
        is Trait.Virt -> v.name
        Trait.Humanity -> "HUMANITY"
        Trait.Willpower -> "WILLPOWER"
    }

/**
 * Al tocar [content] se abre un cartel con qué es el rasgo y qué significa cada nivel,
 * con el nivel actual resaltado. Se cierra tocando afuera.
 */
@Composable
fun InfoTip(title: String, info: TraitInfo.Info?, current: Int? = null, content: @Composable () -> Unit) {
    if (info == null) { content(); return }
    var open by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    var anchorHeight by remember { mutableStateOf(0) }
    Box(Modifier.onSizeChanged { anchorHeight = it.height }.clickable { open = true }) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.weight(1f, fill = false)) { content() }
            // Rombito que avisa que hay explicación.
            Box(Modifier.size(5.dp).rotate(45f).background(Palette.DeepRed))
        }
        if (open) Popup(
            alignment = Alignment.TopStart,
            offset = IntOffset(0, anchorHeight + with(density) { 6.dp.roundToPx() }),
            onDismissRequest = { open = false },
            properties = PopupProperties(focusable = true),
        ) {
            Column(
                Modifier.widthIn(max = 340.dp).popIn()
                    .background(Brush.verticalGradient(listOf(Color(0xF61A0E10), Color(0xF60A0607))), SectionShape)
                    .border(1.dp, Brush.verticalGradient(listOf(Palette.BloodBright, Palette.DeepRed)), SectionShape)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = Palette.BloodBright)
                Text(info.desc, style = MaterialTheme.typography.bodyMedium, color = Palette.Bone)
                if (info.levels.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    info.levels.forEachIndexed { i, line ->
                        val here = current != null && levelOf(line, i) == current
                        Text(
                            line, style = MaterialTheme.typography.bodySmall,
                            color = if (here) Palette.Gold else Palette.Ash,
                            modifier = if (here) Modifier.background(Color(0x334A070D)).padding(horizontal = 4.dp) else Modifier.padding(horizontal = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

/** "3: Bueno…" → 3; si la línea no empieza con número, se usa su posición. */
private fun levelOf(line: String, index: Int) = Regex("""^\s*(\d+)""").find(line)?.groupValues?.get(1)?.toInt() ?: (index + 1)

/** Valor con − y + a los costados, ancho fijo para que no salte al cambiar de cifra. */
@Composable
fun CountStepper(label: String, value: Int, onChange: (Int) -> Unit, range: IntRange = 0..99, valueText: String = "$value") {
    Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
        RoundButton("−", enabled = value > range.first) { onChange((value - 1).coerceIn(range)) }
        Text(valueText, Modifier.width(48.dp), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        RoundButton("+", enabled = value < range.last) { onChange((value + 1).coerceIn(range)) }
    }
}

@Composable
private fun RoundButton(text: String, enabled: Boolean, size: Dp = 36.dp, onClick: () -> Unit) {
    Box(
        Modifier.size(size)
            .background(Brush.verticalGradient(listOf(Color(0xFF2C2224), Color(0xFF120C0D))), SectionShape)
            .border(1.dp, if (enabled) Color(0xFF7A5A55) else Color(0xFF3A2C2B), SectionShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium, color = if (enabled) Palette.Bone else Palette.Ash.copy(alpha = 0.5f))
    }
}

@Composable
fun <T> Picker(label: String, value: T?, options: List<T>, text: (T) -> String, describe: (T) -> String? = { null }, onPick: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp)
                .background(Color(0xB3080506), ChamferShape(7.dp))
                .border(1.dp, Color(0xFF4E3C39), ChamferShape(7.dp))
                .clickable { open = true }.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.bodySmall, color = Palette.Ash)
                Text(value?.let(text) ?: "Elegir…", style = MaterialTheme.typography.bodyLarge, color = if (value == null) Palette.Ash else Palette.Bone)
            }
            Icon(Icons.Filled.ArrowDropDown, null, tint = Palette.Ash)
        }
        DropdownMenu(open, { open = false }) {
            options.forEach { o ->
                DropdownMenuItem(
                    text = {
                        Column(Modifier.widthIn(max = 360.dp)) {
                            Text(text(o), style = MaterialTheme.typography.titleSmall)
                            describe(o)?.let { Hint(it) }
                        }
                    },
                    onClick = { onPick(o); open = false },
                )
            }
        }
    }
    value?.let(describe)?.let { Hint(it, modifier = Modifier.padding(top = 6.dp, start = 4.dp)) }
}

/** Dato de solo lectura: nombre gris a la izquierda, valor hueso a la derecha. */
@Composable
fun StatLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f).padding(end = 12.dp), style = MaterialTheme.typography.bodyMedium, color = Palette.Ash)
        Text(value, style = MaterialTheme.typography.titleSmall, color = Palette.Bone, textAlign = TextAlign.End)
    }
}
