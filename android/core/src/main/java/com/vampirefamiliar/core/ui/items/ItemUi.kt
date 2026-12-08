package com.vampirefamiliar.core.ui.items

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsMma
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.vampirefamiliar.core.model.Item
import com.vampirefamiliar.core.model.ItemCategory
import com.vampirefamiliar.core.rules.WeaponKind
import com.vampirefamiliar.core.ui.GothicPanel
import com.vampirefamiliar.core.ui.Palette

fun Item.statLine(): String {
    weapon?.let { w ->
        val dmg = if (w.addsStrength) "Fuerza${if (w.damage > 0) "+${w.damage}" else ""}" else "${w.damage} dados"
        val parts = mutableListOf("$dmg ${w.damageType.symbol}", "Dif ${w.difficulty}")
        if (w.isRanged) parts += "${fmtMeters(w.rangeMeters)} m"
        if (w.kind == WeaponKind.FIREARM) parts += "Cad ${w.rate} · Carg ${w.clip}${if (w.canAutofire) " · Auto" else ""}"
        return parts.joinToString(" · ")
    }
    armor?.let { return "Absorción +${it.rating}${if (it.penalty > 0) " · −${it.penalty} Destreza" else ""}" }
    return category.label
}

fun fmtMeters(m: Double) = if (m % 1.0 == 0.0) m.toInt().toString() else "%.1f".format(m)

fun Item.icon(): ImageVector = when {
    weapon?.kind == WeaponKind.FIREARM || weapon?.kind == WeaponKind.THROWN -> Icons.Filled.GpsFixed
    weapon != null -> Icons.Filled.SportsMma
    category == ItemCategory.ARMOR -> Icons.Filled.Shield
    category == ItemCategory.CONSUMABLE -> Icons.Filled.LocalDrink
    else -> Icons.Filled.Backpack
}

@Composable
fun ItemThumb(item: Item, size: Dp = 56.dp) {
    Box(Modifier.size(size).border(1.dp, Palette.DeepRed).background(Palette.Night), contentAlignment = Alignment.Center) {
        if (item.imageUrl != null) AsyncImage(item.imageUrl, item.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Icon(item.icon(), null, tint = Palette.Crimson, modifier = Modifier.size(size / 2))
    }
}

@Composable
fun ItemCard(item: Item, modifier: Modifier = Modifier, actions: @Composable RowScope.() -> Unit) {
    GothicPanel(modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                ItemThumb(item)
                Column(Modifier.weight(1f)) {
                    Text(item.name, style = MaterialTheme.typography.titleMedium)
                    Text(item.statLine().uppercase(), style = MaterialTheme.typography.labelSmall, color = Palette.Gold)
                }
            }
            if (item.description.isNotBlank()) Text(item.description, style = MaterialTheme.typography.bodyMedium, color = Palette.Ash)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, content = actions)
        }
    }
}
