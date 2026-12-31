package com.ares.ewe.presentation.ui.update

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ares.ewe.core.theme.DobbyColors
import com.ares.ewe.presentation.viewmodel.update.RequiredUpdateViewModel
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.UpdateAvailability
import kotlinx.coroutines.launch

/** La versión dev usa otro paquete que no está en Play. */
private const val PLAY_PACKAGE = "com.ares.ewe"

/** Reemplaza toda la app cuando la versión instalada es menor a la mínima. */
@Composable
fun RequiredUpdateScreen(viewModel: RequiredUpdateViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var opening by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { }

    fun update() {
        opening = true
        scope.launch {
            try {
                val info = viewModel.updateInfo()
                val availability = info?.updateAvailability()
                val canUpdateHere =
                    availability == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS ||
                        availability == UpdateAvailability.UPDATE_AVAILABLE
                val started = info != null && canUpdateHere &&
                    info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) &&
                    viewModel.updateManager.startUpdateFlowForResult(
                        info,
                        launcher,
                        AppUpdateOptions.newBuilder(AppUpdateType.IMMEDIATE).build(),
                    )
                if (!started) openPlayStore(context)
            } finally {
                opening = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .safeDrawingPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(modifier = Modifier.weight(1f))
        Icon(
            imageVector = Icons.Outlined.SystemUpdate,
            contentDescription = null,
            tint = DobbyColors.Primary,
            modifier = Modifier.size(64.dp),
        )
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "Actualiza Dobbi",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = DobbyColors.TextPrimary,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Esta versión ya no funciona. Instala la nueva para seguir haciendo pedidos.",
            style = MaterialTheme.typography.bodyLarge,
            color = DobbyColors.TextSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.weight(1f))
        Button(
            onClick = ::update,
            enabled = !opening,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Text("Actualizar", fontWeight = FontWeight.SemiBold)
        }
    }
}

private fun openPlayStore(context: Context) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$PLAY_PACKAGE")))
    } catch (_: ActivityNotFoundException) {
        try {
            context.startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/apps/details?id=$PLAY_PACKAGE"),
                ),
            )
        } catch (_: ActivityNotFoundException) {
            // Sin Play Store ni navegador no hay a dónde mandar al cliente.
        }
    }
}
