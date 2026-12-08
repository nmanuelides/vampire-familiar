package com.vampirefamiliar.core.ui

import com.vampirefamiliar.core.data.friendly
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import com.vampirefamiliar.core.ui.GothicButton
import androidx.compose.material3.MaterialTheme
import com.vampirefamiliar.core.ui.GothicField
import androidx.compose.material3.Text
import com.vampirefamiliar.core.ui.GhostButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.vampirefamiliar.core.R
import com.vampirefamiliar.core.data.AuthRepository
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(subtitle: String, auth: AuthRepository = remember { AuthRepository() }) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var register by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    BloodBackground {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            GothicPanel(Modifier.popIn().widthIn(max = 440.dp), crest = true) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Medallion(Modifier.padding(top = 8.dp), size = 104.dp, active = true) {
                        Image(painterResource(R.drawable.app_logo), null, Modifier.height(64.dp))
                    }
                    GothicTitle("Vampire", subtitle = subtitle, big = true, align = Alignment.CenterHorizontally)
                    GothicField(
                        email, { email = it }, Modifier.fillMaxWidth(), label = { Text("Email") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    )
                    GothicField(
                        password, { password = it }, Modifier.fillMaxWidth(), label = { Text("Contraseña") }, singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    )
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    GothicButton(
                        enabled = !busy && email.isNotBlank() && password.length >= 6,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            busy = true; error = null
                            scope.launch {
                                runCatching { if (register) auth.signUp(email.trim(), password) else auth.signIn(email.trim(), password) }
                                    .onFailure { error = it.friendly() }
                                busy = false
                            }
                        },
                    ) { Text(if (register) "Crear cuenta" else "Entrar") }
                    GhostButton(onClick = { register = !register }) {
                        Text(if (register) "Ya tengo cuenta" else "Crear una cuenta nueva", color = Palette.Ash)
                    }
                }
            }
        }
    }
}
