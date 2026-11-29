package com.ares.ewe.presentation.ui.main.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.RoomService
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ares.ewe.core.util.shopTypeLabelEs
import com.ares.ewe.domain.cart.ComboCart
import com.ares.ewe.domain.model.ProductDetail
import com.ares.ewe.domain.model.ProductOptionGroup
import com.ares.ewe.domain.model.ProductVariant
import com.ares.ewe.presentation.components.LoadingAsyncImage
import com.ares.ewe.presentation.components.ProductImagePlaceholder
import java.util.Locale

private val CardOverlap = 24.dp
private val RatingPillBg = Color(0xFFF3F4F6)
private val MutedText = Color(0xFF6B7280)
private val QuantityPillBg = Color(0xFFF3F4F6)
private val ClosedGray = Color(0xFF6B7280)
private val PromoOrange = Color(0xFFFF8A3D)
private val OverlayButtonBg = Color.White

@Composable
fun ProductDetailHero(
    imageUrls: List<String>,
    cartItemCount: Int,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onCartClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val imageCount = imageUrls.size.coerceAtLeast(1)
    val currentPage = remember {
        derivedStateOf {
            if (imageCount <= 1) 0
            else listState.firstVisibleItemIndex.coerceIn(0, imageCount - 1)
        }
    }
    val displayUrls = if (imageUrls.isEmpty()) listOf<String?>(null) else imageUrls

    Box(modifier = modifier.fillMaxWidth().aspectRatio(1f)) {
        LazyRow(
            state = listState,
            modifier = Modifier.fillMaxSize(),
        ) {
            itemsIndexed(displayUrls) { _, url ->
                Box(
                    modifier = Modifier
                        .fillParentMaxWidth()
                        .fillMaxSize()
                        .background(Color.White),
                    contentAlignment = Alignment.Center,
                ) {
                    LoadingAsyncImage(
                        model = url,
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .padding(
                                start = 16.dp,
                                end = 16.dp,
                                top = 20.dp,
                                bottom = CardOverlap + 12.dp,
                            ),
                        contentScale = ContentScale.Fit,
                        placeholderBackground = Color.White,
                        error = { ProductImagePlaceholder() },
                    )
                }
            }
        }

        if (displayUrls.size > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 36.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                displayUrls.forEachIndexed { index, _ ->
                    Box(
                        modifier = Modifier
                            .size(if (index == currentPage.value) 8.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (index == currentPage.value) Color.White
                                else Color.White.copy(alpha = 0.55f),
                            ),
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProductDetailOverlayIconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
            }
            Spacer(modifier = Modifier.weight(1f))
            CartIconBadge(itemCount = cartItemCount, onClick = onCartClick)
        }

        ProductDetailOverlayIconButton(
            onClick = onFavoriteClick,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = CardOverlap + 12.dp),
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = if (isFavorite) "Quitar de favoritos" else "Agregar a favoritos",
                tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun ProductDetailOverlayIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(44.dp)
            .shadow(4.dp, CircleShape)
            .clip(CircleShape)
            .background(OverlayButtonBg),
    ) {
        content()
    }
}

@Composable
private fun ProductShopHeader(
    shopName: String,
    shopLogoUrl: String?,
    shopType: String?,
    shopRate: Float,
    shopRatingCount: Int,
    onClick: (() -> Unit)?,
) {
    val rowModifier = if (onClick != null) {
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    } else {
        Modifier.fillMaxWidth()
    }
    Row(
        modifier = rowModifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .border(1.dp, Color(0xFFE8E8ED), CircleShape)
                .background(RatingPillBg),
            contentAlignment = Alignment.Center,
        ) {
            LoadingAsyncImage(
                model = shopLogoUrl,
                contentDescription = shopName,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                placeholderBackground = RatingPillBg,
                error = {
                    Icon(
                        imageVector = Icons.Default.Store,
                        contentDescription = null,
                        tint = MutedText,
                        modifier = Modifier.size(18.dp),
                    )
                },
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = shopName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (onClick != null) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MutedText,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Text(
                text = shopTypeLabelEs(shopType),
                style = MaterialTheme.typography.bodySmall,
                color = MutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        RatingDisplay(
            rate = shopRate,
            ratingCount = shopRatingCount.takeIf { it > 0 },
        )
    }
}

private fun comboChooseLabel(minSelect: Int, maxSelect: Int): String {
    if (minSelect == 0) {
        return if (maxSelect == 1) "Extra opcional" else "Elige hasta $maxSelect"
    }
    if (minSelect == maxSelect) {
        return if (minSelect == 1) "Elige 1 opción" else "Elige $minSelect opciones"
    }
    return "Elige $minSelect a $maxSelect opciones"
}

@Composable
private fun ProductComboPicker(
    groups: List<ProductOptionGroup>,
    selectedOptionIds: List<String>,
    onToggle: (String, String) -> Unit,
) {
    var expandedId by remember(groups.map { it.id }) {
        mutableStateOf(groups.firstOrNull()?.id)
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        groups.forEachIndexed { index, group ->
            val expanded = expandedId == group.id
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, Color(0xFFE8E8ED), RoundedCornerShape(16.dp))
                    .background(Color.White),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expandedId = if (expanded) null else group.id }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(contentAlignment = Alignment.BottomStart) {
                        LoadingAsyncImage(
                            model = group.imageUrl?.takeIf { it.isNotBlank() },
                            contentDescription = group.name,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop,
                            placeholderBackground = Color(0xFFF5F5F7),
                            error = {
                                Icon(
                                    imageVector = Icons.Default.Restaurant,
                                    contentDescription = null,
                                    tint = Color(0xFF1C1C1E),
                                    modifier = Modifier.size(22.dp),
                                )
                            },
                        )
                        Box(
                            modifier = Modifier
                                .offset(x = (-4).dp, y = 4.dp)
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1C1C1E)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "${index + 1}",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp),
                    ) {
                        Text(
                            text = group.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = comboChooseLabel(group.minSelect, group.maxSelect),
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedText,
                        )
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (expanded) "Cerrar" else "Abrir",
                        tint = Color(0xFF8E8E93),
                    )
                }
                if (expanded) {
                    Column(
                        modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        group.options.forEach { option ->
                            val selected = option.id in selectedOptionIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(
                                        1.dp,
                                        if (selected) Color(0xFF1C1C1E) else Color(0xFFE8E8ED),
                                        RoundedCornerShape(14.dp),
                                    )
                                    .clickable { onToggle(group.id, option.id) }
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, Color(0xFF1C1C1E), CircleShape)
                                        .background(if (selected) Color(0xFF1C1C1E) else Color.White),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = option.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    modifier = Modifier.weight(1f),
                                )
                                if (ComboCart.showsOptionPrice(group, option, selectedOptionIds)) {
                                    Text(
                                        text = "+${formatProductMoney(option.price)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MutedText,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProductDetailInfoCard(
    product: ProductDetail,
    ratingCount: Int,
    deliveryEtaLabel: String,
    isProductAvailable: Boolean,
    modifier: Modifier = Modifier,
    selectedVariantId: String = "",
    onSelectVariant: (ProductVariant) -> Unit = {},
    selectedOptionIds: List<String> = emptyList(),
    onToggleOption: (String, String) -> Unit = { _, _ -> },
    shopName: String? = null,
    shopLogoUrl: String? = null,
    shopType: String? = null,
    shopRate: Float = 0f,
    shopRatingCount: Int = 0,
    onShopClick: (() -> Unit)? = null,
) {
    val validDiscount = product.discount.coerceIn(0, 100)
    val showPromotion = product.hasPromotion && validDiscount > 0
    val showVariants = product.hasMultiplePresentations &&
        product.shopType?.equals("CAR_WASH", ignoreCase = true) != true
    val sizePrice = if (showVariants) {
        product.variants.firstOrNull { it.id == selectedVariantId }?.price
            ?: product.variants.minOfOrNull { it.price }
            ?: product.price
    } else {
        product.price
    }
    val optionExtras = ComboCart.chargedExtra(product.optionGroups, selectedOptionIds)
    val charged = sizePrice + optionExtras
    val unitPrice = if (showPromotion) charged * (1 - validDiscount / 100.0) else charged
    val primary = MaterialTheme.colorScheme.primary
    val statusColor = if (isProductAvailable) primary else ClosedGray

    Card(
        modifier = modifier
            .fillMaxWidth()
            .offset(y = -CardOverlap),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
        ) {
            if (!shopName.isNullOrBlank() || !shopLogoUrl.isNullOrBlank()) {
                ProductShopHeader(
                    shopName = shopName ?: "Tienda",
                    shopLogoUrl = shopLogoUrl,
                    shopType = shopType,
                    shopRate = shopRate,
                    shopRatingCount = shopRatingCount,
                    onClick = onShopClick,
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            Text(
                text = product.name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )

            if (product.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = product.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedText,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (product.hasComboChoices) {
                if (showVariants) {
                    ProductVariantPicker(
                        variants = product.variants,
                        selectedId = selectedVariantId,
                        hasPromotion = product.hasPromotion,
                        discount = product.discount,
                        onSelect = onSelectVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
                ProductComboPicker(
                    groups = product.optionGroups,
                    selectedOptionIds = selectedOptionIds,
                    onToggle = onToggleOption,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = formatProductMoney(unitPrice),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            } else if (showVariants) {
                ProductVariantPicker(
                    variants = product.variants,
                    selectedId = selectedVariantId,
                    hasPromotion = product.hasPromotion,
                    discount = product.discount,
                    onSelect = onSelectVariant,
                )
            } else if (showPromotion) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = formatProductMoney(unitPrice),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(PromoOrange)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "-$validDiscount%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                        Text(
                            text = formatProductMoney(product.price),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            textDecoration = TextDecoration.LineThrough,
                        )
                    }
                }
            } else {
                Text(
                    text = formatProductMoney(unitPrice),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = Color(0xFFE8E8ED))
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.AccessTime,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = deliveryEtaLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = primary,
                        fontWeight = FontWeight.Medium,
                    )
                }
                VerticalDivider(
                    modifier = Modifier.height(18.dp),
                    color = primary.copy(alpha = 0.25f),
                )
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.RoomService,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isProductAvailable) "Disponible" else "No disponible",
                        style = MaterialTheme.typography.labelMedium,
                        color = statusColor,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}

@Composable
fun ProductDetailBottomBar(
    quantity: Int,
    lineTotal: Double,
    isProductAvailable: Boolean,
    canAddCombo: Boolean = true,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onAddToCart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val canAdd = quantity > 0 && isProductAvailable && canAddCombo

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        shadowElevation = 12.dp,
        color = Color.White,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(QuantityPillBg)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onDecrement,
                    enabled = quantity > 1,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        Icons.Default.Remove,
                        contentDescription = "Disminuir cantidad",
                        tint = primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Text(
                    text = quantity.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.width(28.dp),
                    textAlign = TextAlign.Center,
                )
                IconButton(
                    onClick = onIncrement,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = "Aumentar cantidad",
                        tint = primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .background(if (canAdd) primary else primary.copy(alpha = 0.45f))
                    .then(if (canAdd) Modifier.clickable(onClick = onAddToCart) else Modifier)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.ShoppingCart,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Añadir al carrito",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier.weight(1f),
                )
                VerticalDivider(
                    modifier = Modifier
                        .height(16.dp)
                        .padding(horizontal = 8.dp),
                    thickness = 1.dp,
                    color = Color.White.copy(alpha = 0.35f),
                )
                Text(
                    text = formatProductMoney(lineTotal),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
            }
        }
    }
}

private fun formatProductMoney(amount: Double): String =
    "$${String.format(Locale.US, "%.2f", amount)}"
