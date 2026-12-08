package com.vampirefamiliar.core.data

import android.util.Log
import java.io.IOException

/**
 * Turns Supabase/network exceptions into a short Spanish message. The raw text is logged, never
 * shown: it contains the request headers (auth tokens).
 */
fun Throwable.friendly(): String {
    Log.w("VampireFamiliar", "Error", this)
    val raw = (message ?: "").lowercase()
    return when {
        "pgrst205" in raw || "could not find the table" in raw || "does not exist" in raw && "relation" in raw ->
            "Faltan las tablas de la app en Supabase: corré android/supabase/schema.sql en el SQL Editor."
        "bucket not found" in raw -> "Falta el bucket de imágenes en Supabase: corré android/supabase/schema.sql."
        "row-level security" in raw || "42501" in raw || "permission denied" in raw -> "No tenés permiso para hacer esto."
        "invalid login credentials" in raw -> "Email o contraseña incorrectos."
        "email not confirmed" in raw -> "Confirmá tu email antes de entrar."
        "user already registered" in raw -> "Ya existe una cuenta con ese email."
        this is IOException || "unable to resolve host" in raw || "timeout" in raw || "failed to connect" in raw ->
            "Sin conexión con el servidor."
        else -> (message ?: "Error inesperado")
            .substringBefore("URL:").substringBefore("Headers").lines().firstOrNull { it.isNotBlank() }?.trim()?.take(160)
            ?: "Error inesperado"
    }
}
