package com.ares.ewe.presentation.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable

/** La versión nueva ya se descargó; instalarla reinicia la app. */
@Composable
fun UpdateReadyDialog(
    onInstall: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Actualización lista") },
        text = { Text("Dobbi se va a reiniciar para instalar la nueva versión.") },
        confirmButton = {
            TextButton(onClick = onInstall) { Text("Reiniciar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Más tarde") }
        },
    )
}
