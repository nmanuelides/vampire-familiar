package com.vampirefamiliar.core.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.vampirefamiliar.core.data.AuthRepository
import io.github.jan.supabase.auth.status.SessionStatus

/** Shows the login until Supabase has a session, then [content]. */
@Composable
fun AuthGate(subtitle: String, content: @Composable () -> Unit) {
    val auth = remember { AuthRepository() }
    val status by auth.sessionStatus.collectAsState()
    when (status) {
        is SessionStatus.Authenticated -> content()
        is SessionStatus.Initializing -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        else -> LoginScreen(subtitle, auth)
    }
}
