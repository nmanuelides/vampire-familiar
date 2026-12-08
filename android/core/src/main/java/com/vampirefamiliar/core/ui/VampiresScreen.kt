package com.vampirefamiliar.core.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import com.vampirefamiliar.core.ui.GothicFab
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.vampirefamiliar.core.data.CharacterRow
import com.vampirefamiliar.core.model.CharacterKind
import com.vampirefamiliar.core.ui.editor.CharacterEditor

/** List of vampires + "Nuevo vampiro"; opens the step editor full screen. */
@Composable
fun VampiresScreen(isMaster: Boolean, columns: Int, onEditorOpen: (Boolean) -> Unit = {}) {
    var editing by remember { mutableStateOf<CharacterRow?>(null) }
    var creating by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }

    if (creating || editing != null) {
        CharacterEditor(editing, isMaster) {
            editing = null; creating = false; refresh++; onEditorOpen(false)
        }
        return
    }
    Box(Modifier.fillMaxSize()) {
        CharacterList(columns, refreshKey = refresh, filter = { it.sheet.kind != CharacterKind.ENEMY }) { editing = it; onEditorOpen(true) }
        GothicFab(
            onClick = { creating = true; onEditorOpen(true) },
            icon = { Icon(Icons.Filled.Add, null) },
            text = { Text("Nuevo vampiro") },
            modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp),
            containerColor = Palette.Crimson,
        )
    }
}
