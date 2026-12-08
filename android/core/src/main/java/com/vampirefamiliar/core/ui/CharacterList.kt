package com.vampirefamiliar.core.ui

import com.vampirefamiliar.core.data.friendly
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.vampirefamiliar.core.data.CharacterRepository
import com.vampirefamiliar.core.data.CharacterRow

@Composable
fun CharacterList(
    columns: Int,
    repo: CharacterRepository = remember { CharacterRepository() },
    refreshKey: Int = 0,
    filter: (CharacterRow) -> Boolean = { true },
    onOpen: (CharacterRow) -> Unit = {},
) {
    var rows by remember { mutableStateOf<List<CharacterRow>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(refreshKey) {
        runCatching { repo.list().filter(filter) }.onSuccess { rows = it }.onFailure { error = it.friendly() }
    }
    when {
        error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No se pudieron cargar los vampiros:\n$error", color = MaterialTheme.colorScheme.error)
        }
        rows == null -> Unit
        rows!!.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Todavía no hay vampiros en la noche.", style = MaterialTheme.typography.titleMedium, color = Palette.Ash)
        }
        else -> LazyVerticalGrid(
            GridCells.Fixed(columns),
            Modifier.fillMaxSize().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(bottom = 96.dp),
        ) {
            items(rows!!, key = { it.id ?: it.name }) { row ->
                BannerCard(
                    title = row.sheet.name.ifBlank { "Sin nombre" },
                    subtitle = "${row.sheet.clan.label} · ${row.sheet.generation}ª generación",
                    onClick = { onOpen(row) },
                    modifier = Modifier.fillMaxWidth(),
                    medallion = { Image(painterResource(clanIcon(row.sheet.clan)), null, Modifier.size(46.dp)) },
                )
            }
        }
    }
}
