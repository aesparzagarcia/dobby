package com.ares.ewe.presentation.ui.main.profile

import android.annotation.SuppressLint
import android.content.Intent
import android.view.ViewGroup
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.ares.ewe.core.theme.DobbyColors

/** Opciones de «Únete al equipo» en el perfil. Cada una abre su formulario de registro. */
enum class JoinTeamOption(val path: String, val title: String, val icon: ImageVector) {
    Restaurant("restaurante", "Quiero ser restaurante", Icons.Default.Restaurant),
    Shop("tienda", "Quiero ser tienda", Icons.Default.Storefront),
    Courier("repartidor", "Quiero ser repartidor", Icons.Default.DeliveryDining),
    ;

    val url: String get() = "https://dobby-frontend-wwru.onrender.com/registro/$path"

    companion object {
        fun fromPath(path: String?): JoinTeamOption? = entries.find { it.path == path }
    }
}

@Composable
fun JoinTeamSection(
    onOptionClick: (JoinTeamOption) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        ProfileSectionHeader(title = "Únete al equipo")
        ProfileMenuCard(modifier = Modifier.padding(top = 8.dp)) {
            JoinTeamOption.entries.forEachIndexed { index, option ->
                if (index > 0) ProfileMenuDivider()
                ProfileMenuRow(
                    title = option.title,
                    icon = option.icon,
                    onClick = { onOptionClick(option) },
                    iconTint = Color(0xFF6B7280),
                    iconBackground = Color(0xFFF2F2F7),
                )
            }
        }
    }
}

/** Formulario de registro dentro de la app. */
@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JoinTeamScreen(
    option: JoinTeamOption,
    onBack: () -> Unit,
) {
    var webView by remember { mutableStateOf<WebView?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var hasFailed by remember { mutableStateOf(false) }

    // El botón atrás del teléfono primero regresa dentro del sitio.
    BackHandler {
        val web = webView
        if (!hasFailed && web != null && web.canGoBack()) web.goBack() else onBack()
    }

    Scaffold(
        containerColor = Color.White,
        topBar = {
            TopAppBar(
                title = { Text(text = option.title, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White),
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding(),
            contentAlignment = Alignment.Center,
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    WebView(context).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                        // El formulario es una página React: sin JavaScript no funciona.
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView,
                                request: WebResourceRequest,
                            ): Boolean {
                                val scheme = request.url.scheme?.lowercase()
                                if (scheme == "http" || scheme == "https") return false
                                // Correo, teléfono y similares los abre el sistema.
                                if (scheme in ExternalSchemes) {
                                    runCatching {
                                        view.context.startActivity(Intent(Intent.ACTION_VIEW, request.url))
                                    }
                                }
                                return true
                            }

                            override fun onPageFinished(view: WebView, url: String?) {
                                isLoading = false
                            }

                            override fun onReceivedError(
                                view: WebView,
                                request: WebResourceRequest,
                                error: WebResourceError,
                            ) {
                                if (request.isForMainFrame) hasFailed = true
                            }
                        }
                        loadUrl(option.url)
                        webView = this
                    }
                },
                onRelease = { web ->
                    webView = null
                    web.destroy()
                },
            )

            if (hasFailed) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "No se pudo abrir el formulario. Revisa tu conexión e inténtalo de nuevo.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Button(
                        onClick = {
                            hasFailed = false
                            isLoading = true
                            webView?.loadUrl(option.url)
                        },
                    ) {
                        Text("Reintentar")
                    }
                }
            } else if (isLoading) {
                CircularProgressIndicator(color = DobbyColors.Primary)
            }
        }
    }
}

private val ExternalSchemes = setOf("mailto", "tel", "sms", "whatsapp")
