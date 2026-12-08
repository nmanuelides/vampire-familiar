package com.vampirefamiliar.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import com.vampirefamiliar.core.ui.GothicButton
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.vampirefamiliar.core.ui.GhostButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.vampirefamiliar.core.rules.Dice
import com.vampirefamiliar.core.rules.RollResult

/**
 * Pool/difficulty steppers + "Tirar" with the faces shown. [onWillpower] spends 1 WP for an
 * automatic success and returns false if it was not allowed.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RollPanel(
    pool: Int,
    difficulty: Int,
    label: String,
    canSpendWillpower: Boolean = false,
    onWillpower: () -> Boolean = { false },
    onRolled: (RollResult) -> Unit = {},
) {
    var dice by remember(pool) { mutableIntStateOf(pool) }
    var diff by remember(difficulty) { mutableIntStateOf(difficulty) }
    var specialty by remember { mutableStateOf(false) }
    var useWp by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<RollResult?>(null) }

    Column(
        Modifier.fillMaxWidth().border(1.dp, Palette.DeepRed).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = Palette.Ash)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Dados", Modifier.weight(1f))
            GhostButton(onClick = { dice = (dice - 1).coerceAtLeast(0) }) { Text("−") }
            Text("$dice", style = MaterialTheme.typography.titleLarge)
            GhostButton(onClick = { dice += 1 }) { Text("+") }
            Text("Dif", Modifier.padding(start = 12.dp))
            GhostButton(onClick = { diff = (diff - 1).coerceAtLeast(2) }) { Text("−") }
            Text("$diff", style = MaterialTheme.typography.titleLarge)
            GhostButton(onClick = { diff = (diff + 1).coerceAtMost(10) }) { Text("+") }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(specialty, { specialty = it })
            Text("Especialidad (10 = 2 éxitos)", style = MaterialTheme.typography.bodyMedium)
        }
        if (canSpendWillpower) Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(useWp, { useWp = it })
            Text("Gastar 1 FV: +1 éxito automático", style = MaterialTheme.typography.bodyMedium)
        }
        GothicButton(onClick = {
            val auto = if (useWp && onWillpower()) 1 else 0
            useWp = false
            Dice.roll(dice, diff, specialty, auto).also { result = it; onRolled(it) }
        }, modifier = Modifier.fillMaxWidth()) { Text("Tirar $dice dados") }
        result?.let { RollFaces(it) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RollFaces(r: RollResult) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        r.faces.forEach { f ->
            val color = when {
                f == 1 -> Palette.Ash
                f >= r.difficulty -> Palette.Crimson
                else -> Palette.Night
            }
            Box(
                Modifier.size(32.dp).background(color, RoundedCornerShape(6.dp)).border(1.dp, Palette.DeepRed, RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center,
            ) { Text("$f", color = if (f == 1) Palette.Abyss else Palette.Bone) }
        }
    }
    val text = when {
        r.botch -> "FRACASO TOTAL"
        r.successes <= 0 -> "Fallo"
        else -> "${r.successes} éxito(s)" + if (r.autoSuccesses > 0) " (incluye ${r.autoSuccesses} de FV)" else ""
    }
    Text(text, style = MaterialTheme.typography.titleLarge, color = if (r.successes > 0) Palette.BloodBright else Palette.Ash)
}
