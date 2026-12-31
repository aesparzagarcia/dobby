package com.ares.ewe.presentation.ui.main.home

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Facebook
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Whatsapp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.ares.ewe.core.theme.DobbyColors
import com.ares.ewe.domain.model.Ad
import com.ares.ewe.presentation.components.LoadingAsyncImage
import com.ares.ewe.presentation.viewmodel.main.home.AdDetailViewModel

/** Width / height of the ad image. Same value as iOS `AdDetailPalette.imageAspect`. */
private const val AdImageAspect = 2f

private class AdLink(
    val icon: ImageVector,
    val title: String,
    val value: String,
    val onClick: () -> Unit,
)

private class AdMainAction(val label: String, val onClick: () -> Unit)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdDetailScreen(
    onBack: () -> Unit,
    onCartClick: () -> Unit = {},
    onOpenShop: (shopId: String, shopName: String) -> Unit = { _, _ -> },
    viewModel: AdDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val cartItemCount by viewModel.cartItemCount.collectAsState(0)
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val copyCoupon: (String) -> Unit = { code ->
        clipboard.setText(AnnotatedString(code))
        // Android 13+ already shows its own confirmation.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            Toast.makeText(context, "Cupón copiado", Toast.LENGTH_SHORT).show()
        }
    }
    val mainAction = uiState.ad?.let { mainActionFor(it, context, onOpenShop, copyCoupon) }

    Scaffold(
        containerColor = DobbyColors.ScreenBackground,
        topBar = {
            TopAppBar(
                title = { Text("Anuncio") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    CartIconBadge(itemCount = cartItemCount, onClick = onCartClick)
                }
            )
        },
        bottomBar = {
            if (mainAction != null) {
                AdMainActionBar(mainAction)
            }
        },
    ) { paddingValues ->
        val ad = uiState.ad
        when {
            uiState.isLoading -> CenteredBox(paddingValues) { CircularProgressIndicator() }
            ad == null -> CenteredBox(paddingValues) {
                Text(
                    text = uiState.errorMessage ?: "Anuncio no encontrado",
                    color = MaterialTheme.colorScheme.error,
                )
            }
            else -> AdContent(
                ad = ad,
                context = context,
                onCopyCoupon = copyCoupon,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
            )
        }
    }
}

@Composable
private fun CenteredBox(paddingValues: PaddingValues, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun AdContent(
    ad: Ad,
    context: Context,
    onCopyCoupon: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        LoadingAsyncImage(
            model = ad.imageUrl,
            contentDescription = ad.name,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(AdImageAspect)
                .clip(RoundedCornerShape(16.dp)),
            // The whole image is always visible; the blurred copy fills what is left.
            contentScale = ContentScale.Fit,
            placeholderBackground = DobbyColors.CardSurface,
            backdropAspect = AdImageAspect,
            error = {
                Text(
                    text = ad.name.take(1).uppercase(),
                    style = MaterialTheme.typography.displayMedium,
                    color = DobbyColors.TextSecondary,
                )
            },
        )

        AdHeader(ad)
        AdCoupon(ad, onCopyCoupon)

        ad.description.clean()?.let { description ->
            Text(
                text = description,
                style = MaterialTheme.typography.bodyLarge,
                color = DobbyColors.IconBorder,
            )
        }

        AdLinkSection("Contacto", contactLinks(ad, context))
        AdLinkSection("Enlaces", webLinks(ad, context))
    }
}

@Composable
private fun AdHeader(ad: Ad) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (ad.logoUrl != null) {
            LoadingAsyncImage(
                model = ad.logoUrl,
                contentDescription = null,
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop,
                placeholderBackground = DobbyColors.CardSurface,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = ad.name,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = DobbyColors.TextPrimary,
            )
            ad.category.clean()?.takeIf { it != "Otros" }?.let { category ->
                Text(
                    text = category,
                    style = MaterialTheme.typography.bodyMedium,
                    color = DobbyColors.TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun AdCoupon(ad: Ad, onCopy: (String) -> Unit) {
    val code = ad.couponCode.clean()
    val discount = ad.discountPercent?.takeIf { it in 1..100 }
    if (code == null && discount == null) return

    Surface(shape = RoundedCornerShape(16.dp), color = DobbyColors.CardSurface) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (code != null) Modifier.clickable { onCopy(code) } else Modifier)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(Icons.Default.LocalOffer, contentDescription = null, tint = DobbyColors.TextPrimary)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (discount != null) "$discount% de descuento" else "Cupón",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = DobbyColors.TextPrimary,
                )
                if (code != null) {
                    Text(
                        text = if (discount != null) "Cupón: $code" else code,
                        style = MaterialTheme.typography.bodyMedium,
                        color = DobbyColors.IconBorder,
                    )
                }
            }
            if (code != null) {
                Icon(
                    Icons.Default.ContentCopy,
                    contentDescription = "Copiar cupón",
                    tint = DobbyColors.TextSecondary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun AdLinkSection(title: String, links: List<AdLink>) {
    if (links.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = DobbyColors.TextPrimary,
        )
        Surface(shape = RoundedCornerShape(16.dp), color = DobbyColors.CardSurface) {
            Column {
                links.forEachIndexed { index, link ->
                    if (index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 68.dp),
                            color = DobbyColors.Divider,
                        )
                    }
                    AdLinkRow(link)
                }
            }
        }
    }
}

@Composable
private fun AdLinkRow(link: AdLink) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = link.onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(DobbyColors.SurfaceMuted),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = link.icon,
                contentDescription = null,
                tint = DobbyColors.TextPrimary,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = link.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = DobbyColors.TextPrimary,
            )
            Text(
                text = link.value,
                style = MaterialTheme.typography.bodyMedium,
                color = DobbyColors.TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = DobbyColors.TextSecondary,
        )
    }
}

@Composable
private fun AdMainActionBar(action: AdMainAction) {
    Surface(color = DobbyColors.CardSurface, shadowElevation = 12.dp) {
        Button(
            onClick = action.onClick,
            modifier = Modifier
                .navigationBarsPadding()
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = DobbyColors.Primary,
                contentColor = DobbyColors.OnPrimary,
            ),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Text(
                text = action.label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Button set in the admin. Null when it has no action or the data that action needs is missing. */
private fun mainActionFor(
    ad: Ad,
    context: Context,
    onOpenShop: (String, String) -> Unit,
    onCopyCoupon: (String) -> Unit,
): AdMainAction? {
    val text = ad.buttonText.clean()
    return when (ad.buttonAction) {
        "OPEN_STORE" -> ad.linkedStoreId.clean()?.let { id ->
            AdMainAction(text ?: "Ver tienda") { onOpenShop(id, ad.name) }
        }
        "OPEN_URL" -> webUrl(ad.websiteUrl)?.let { url ->
            AdMainAction(text ?: "Abrir enlace") { context.openLink(Intent.ACTION_VIEW, url) }
        }
        "CALL" -> phoneUri(ad.contactPhone)?.let { uri ->
            AdMainAction(text ?: "Llamar") { context.openLink(Intent.ACTION_DIAL, uri) }
        }
        "WHATSAPP" -> whatsAppUrl(ad.whatsapp)?.let { url ->
            AdMainAction(text ?: "Enviar WhatsApp") { context.openLink(Intent.ACTION_VIEW, url) }
        }
        "APPLY_COUPON" -> ad.couponCode.clean()?.let { code ->
            AdMainAction(text ?: "Copiar cupón") { onCopyCoupon(code) }
        }
        else -> null
    }
}

private fun contactLinks(ad: Ad, context: Context): List<AdLink> = buildList {
    phoneUri(ad.contactPhone)?.let { uri ->
        add(AdLink(Icons.Default.Call, "Llamar", ad.contactPhone.orEmpty().trim()) {
            context.openLink(Intent.ACTION_DIAL, uri)
        })
    }
    whatsAppUrl(ad.whatsapp)?.let { url ->
        add(AdLink(Icons.Default.Whatsapp, "WhatsApp", ad.whatsapp.orEmpty().trim()) {
            context.openLink(Intent.ACTION_VIEW, url)
        })
    }
    ad.email.clean()?.let { email ->
        add(AdLink(Icons.Default.Email, "Correo", email) {
            context.openLink(Intent.ACTION_SENDTO, "mailto:${Uri.encode(email, "@")}")
        })
    }
    ad.address.clean()?.let { address ->
        add(AdLink(Icons.Default.LocationOn, "Dirección", address) {
            context.openLink(Intent.ACTION_VIEW, "geo:0,0?q=${Uri.encode(address)}")
        })
    }
}

private fun webLinks(ad: Ad, context: Context): List<AdLink> = buildList {
    fun addWeb(icon: ImageVector, title: String, url: String?) {
        if (url == null) return
        add(AdLink(icon, title, displayUrl(url)) { context.openLink(Intent.ACTION_VIEW, url) })
    }
    addWeb(Icons.Default.Language, "Sitio web", webUrl(ad.websiteUrl))
    addWeb(Icons.Default.Facebook, "Facebook", socialUrl(ad.facebookUrl, "facebook.com"))
    addWeb(Icons.Default.PhotoCamera, "Instagram", socialUrl(ad.instagramUrl, "instagram.com"))
}

private fun Context.openLink(action: String, uri: String) {
    runCatching { startActivity(Intent(action, Uri.parse(uri))) }
        .onFailure { Toast.makeText(this, "No se pudo abrir", Toast.LENGTH_SHORT).show() }
}

private fun String?.clean(): String? = this?.trim()?.takeIf { it.isNotEmpty() }

/** Accepts links typed without `https://`. Only web links are opened. */
private fun webUrl(raw: String?): String? {
    val value = raw.clean()?.takeIf { text -> text.none { it.isWhitespace() } } ?: return null
    return when {
        value.startsWith("https://", ignoreCase = true) || value.startsWith("http://", ignoreCase = true) -> value
        "://" in value -> null
        else -> "https://$value"
    }
}

/** Also accepts just the user name, with or without `@`. */
private fun socialUrl(raw: String?, host: String): String? {
    val value = raw.clean() ?: return null
    return if ("/" in value || value.contains(host, ignoreCase = true)) {
        webUrl(value)
    } else {
        webUrl("$host/${value.removePrefix("@")}")
    }
}

private fun displayUrl(url: String): String =
    url.substringAfter("://").removePrefix("www.").substringBefore("?").trimEnd('/')

private fun phoneUri(raw: String?): String? =
    raw?.filter { it.isDigit() || it == '+' }?.takeIf { it.isNotEmpty() }?.let { "tel:$it" }

/** The admin asks for the 10-digit number, and wa.me needs the country code. */
private fun whatsAppUrl(raw: String?): String? {
    val digits = raw?.filter { it.isDigit() }?.takeIf { it.isNotEmpty() } ?: return null
    return "https://wa.me/${if (digits.length == 10) "52$digits" else digits}"
}
