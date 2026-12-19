package com.ares.ewe.presentation.ui.navigation

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable

/** La cuenta solo puede estar abierta en un dispositivo: explica por qué se cerró la sesión. */
@Composable
fun SessionReplacedDialog(onAcknowledge: () -> Unit) {
    AlertDialog(
        onDismissRequest = onAcknowledge,
        title = { Text("Se cerró tu sesión") },
        text = {
            Text(
                "Tu cuenta se abrió en otro dispositivo. Si no fuiste tú, vuelve a iniciar sesión " +
                    "y comunícate con Dobbi.",
            )
        },
        confirmButton = {
            TextButton(onClick = onAcknowledge) { Text("Entendido") }
        },
    )
}
