package com.vampirefamiliar.core.ui.editor

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.vampirefamiliar.core.model.Priority
import com.vampirefamiliar.core.rules.Pool
import com.vampirefamiliar.core.rules.Trait
import com.vampirefamiliar.core.ui.DotRating
import com.vampirefamiliar.core.ui.GothicPanel
import com.vampirefamiliar.core.ui.Palette

/** Lays sections side by side on tablets and stacked on phones. */
@Composable
fun AdaptiveColumns(wide: Boolean, vararg sections: @Composable ColumnScope.() -> Unit) {
    if (wide) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            sections.forEach { s -> GothicPanel(Modifier.weight(1f)) { Column(content = s) } }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            sections.forEach { s -> GothicPanel(Modifier.fillMaxWidth()) { Column(content = s) } }
        }
    }
}

@Composable
fun SectionTitle(title: String, trailing: String? = null, trailingColor: Color = Palette.Ash) {
    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title.uppercase(), style = MaterialTheme.typography.labelLarge, color = Palette.BloodBright, modifier = Modifier.weight(1f))
        if (trailing != null) Text(trailing, style = MaterialTheme.typography.labelLarge, color = trailingColor)
    }
    HorizontalDivider(color = Palette.DeepRed)
}

/** "spent / budget" with red when overflowing into freebies. */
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

@Composable
fun PriorityPicker(current: Priority, budgets: Map<Priority, Int>, onPick: (Priority) -> Unit) {
    Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Priority.entries.forEach { p ->
            FilterChip(
                selected = p == current, onClick = { onPick(p) },
                label = { Text(budgets.getValue(p).toString()) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Palette.Crimson),
            )
        }
    }
}

@Composable
fun TraitRow(
    label: String,
    value: Int,
    max: Int,
    enabled: Boolean = true,
    hint: String? = null,
    onRequest: (Int) -> Unit,
) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge, color = if (enabled) Palette.Bone else Palette.Ash)
            if (hint != null) Text(hint, style = MaterialTheme.typography.labelSmall, color = Palette.Ash)
        }
        DotRating(value, max = max, enabled = enabled, dotSize = 18.dp, onRequest = onRequest)
    }
}

@Composable
fun TraitRow(label: String, trait: Trait, vm: CharacterEditorViewModel, max: Int = 5, enabled: Boolean = true, mode: EditMode) {
    val hint = if (mode == EditMode.EXPERIENCE) vm.xpCost(trait)?.let { "+1 = $it PX" } else null
    TraitRow(label, vm.value(trait), max, enabled, hint) { vm.request(trait, it) }
}

@Composable
fun <T> Picker(label: String, value: T?, options: List<T>, text: (T) -> String, onPick: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(
            Modifier.fillMaxWidth().border(1.dp, Palette.DeepRed).clickable { open = true }.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = Palette.Ash)
                Text(value?.let(text) ?: "Elegir…", style = MaterialTheme.typography.bodyLarge)
            }
            Icon(Icons.Filled.ArrowDropDown, null, tint = Palette.Ash)
        }
        DropdownMenu(open, { open = false }) {
            options.forEach { o -> DropdownMenuItem(text = { Text(text(o)) }, onClick = { onPick(o); open = false }) }
        }
    }
}

@Composable
fun StatLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, Modifier.weight(1f), color = Palette.Ash)
        Text(value, textAlign = TextAlign.End)
    }
}
