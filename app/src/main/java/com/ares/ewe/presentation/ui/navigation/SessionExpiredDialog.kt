package com.ares.ewe.presentation.ui.navigation

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable

/** Explica por qué el cliente volvió a Inicio como invitado. Puede seguir viendo el catálogo. */
@Composable
fun SessionExpiredDialog(onLogin: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tu sesión venció") },
        text = {
            Text(
                "Tus pedidos y direcciones siguen guardados en tu cuenta. " +
                    "Inicia sesión para verlos.",
            )
        },
        confirmButton = {
            TextButton(onClick = onLogin) { Text("Iniciar sesión") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Ahora no") }
        },
    )
}
