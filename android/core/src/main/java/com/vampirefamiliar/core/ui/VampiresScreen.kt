package com.vampirefamiliar.core.ui

import com.vampirefamiliar.core.data.friendly
import com.vampirefamiliar.core.data.LegacyImport
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.LaunchedEffect
import android.widget.Toast
import android.content.Context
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
    val context = LocalContext.current
    // Una sola vez, el Narrador trae los vampiros de la versión web.
    if (isMaster) LaunchedEffect(Unit) {
        val prefs = context.getSharedPreferences("vf", Context.MODE_PRIVATE)
        // Los ya importados: armas a la mano y cargadas (una sola vez).
        if (!prefs.getBoolean("legacy_weapons_v1", false)) runCatching { LegacyImport.fixImportedWeapons() }
            .onSuccess { n -> prefs.edit().putBoolean("legacy_weapons_v1", true).apply(); if (n > 0) refresh++ }
        if (prefs.getBoolean("legacy_import_v1", false)) return@LaunchedEffect
        runCatching { LegacyImport.run() }
            .onSuccess { n ->
                prefs.edit().putBoolean("legacy_import_v1", true).apply()
                if (n > 0) {
                    refresh++
                    Toast.makeText(context, if (n == 1) "Se trajo 1 vampiro de la versión web" else "Se trajeron $n vampiros de la versión web", Toast.LENGTH_LONG).show()
                }
            }
            .onFailure { Toast.makeText(context, "No se pudieron traer los vampiros viejos: ${it.friendly()}", Toast.LENGTH_LONG).show() }
    }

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
