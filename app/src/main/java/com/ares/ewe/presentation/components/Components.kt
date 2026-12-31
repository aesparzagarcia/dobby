package com.ares.ewe.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ares.ewe.core.theme.DobbyColors
import kotlinx.coroutines.delay

/**
 * Reserve space above [FloatingBottomNavBar] so scrollable tab content is not covered.
 */
val MainTabContentBottomInset = 96.dp

private const val BarFallbackAlpha = 0.94f
/** Colores de la barra inferior. Mismos valores que `TabBarPalette` en iOS. */
private object NavBarColors {
    val Selected = DobbyColors.Primary
    val Unselected = Color(0xFF5C5C5C)
    val Capsule = Color.Black.copy(alpha = 0.08f)
    val Lens = Color.White.copy(alpha = 0.45f)
    val LensBorder = Color.Black.copy(alpha = 0.12f)

    /** Aclara el vidrio para que las fotos de atrás no ensucien los textos. */
    const val GlassTintAlpha = 0.72f
}

private const val LiftedScale = 1.16f
private const val TravelMillis = 240L

/**
 * Barra flotante de vidrio. La cápsula sigue al dedo, se levanta como lente y se asienta
 * en la pestaña elegida. [glass] debe capturar el contenido que queda detrás.
 */
@Composable
fun FloatingBottomNavBar(
    currentTab: MainTab,
    onTabSelected: (MainTab) -> Unit,
    glass: PhotoGlassState,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp)
            .height(62.dp)
    ) {
        // Aparte del contenido: el vidrio recorta y la cápsula levantada sobresale de la barra.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .shadow(10.dp, CircleShape, clip = false)
                .photoGlass(
                    glass,
                    tintAlpha = NavBarColors.GlassTintAlpha,
                    fallbackAlpha = BarFallbackAlpha,
                )
        )
        FloatingNavItems(
            currentTab = currentTab,
            onTabSelected = onTabSelected,
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
        )
    }
}

@Composable
private fun FloatingNavItems(
    currentTab: MainTab,
    onTabSelected: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = MainTab.entries
    val latestOnTabSelected by rememberUpdatedState(onTabSelected)
    var fingerX by remember { mutableStateOf<Float?>(null) }
    // Pestaña donde ya descansa la cápsula; mientras difiere de la actual, va en camino.
    var settledTab by remember { mutableStateOf(currentTab) }
    LaunchedEffect(currentTab) {
        if (settledTab != currentTab) {
            delay(TravelMillis)
            settledTab = currentTab
        }
    }

    BoxWithConstraints(modifier = modifier) {
        val itemWidth = maxWidth / tabs.size
        val itemWidthPx = with(LocalDensity.current) { itemWidth.toPx() }
        val finger = fingerX
        val highlighted = finger?.let { tabAt(it, itemWidthPx) } ?: currentTab
        val capsuleX by animateFloatAsState(
            targetValue = finger
                ?.let { (it - itemWidthPx / 2f).coerceIn(0f, itemWidthPx * (tabs.size - 1)) }
                ?: (itemWidthPx * currentTab.ordinal),
            animationSpec = spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMediumLow),
            label = "capsuleX",
        )
        val lift by animateFloatAsState(
            targetValue = if (finger != null || settledTab != currentTab) 1f else 0f,
            animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow),
            label = "capsuleLift",
        )

        Box(
            modifier = Modifier
                .width(itemWidth)
                .fillMaxHeight()
                .graphicsLayer {
                    translationX = capsuleX
                    val scale = 1f + (LiftedScale - 1f) * lift
                    scaleX = scale
                    scaleY = scale
                }
                .drawBehind {
                    val glassAmount = lift.coerceIn(0f, 1f)
                    val radius = CornerRadius(size.height / 2f)
                    drawRoundRect(
                        color = NavBarColors.Capsule,
                        alpha = 1f - glassAmount,
                        cornerRadius = radius,
                    )
                    drawRoundRect(
                        color = NavBarColors.Lens,
                        alpha = glassAmount,
                        cornerRadius = radius,
                    )
                    drawRoundRect(
                        color = NavBarColors.LensBorder,
                        alpha = glassAmount,
                        cornerRadius = radius,
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(itemWidthPx) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        down.consume()
                        fingerX = down.position.x
                        try {
                            while (true) {
                                val change = awaitPointerEvent().changes
                                    .firstOrNull { it.id == down.id } ?: break
                                if (change.changedToUp()) {
                                    change.consume()
                                    latestOnTabSelected(tabAt(change.position.x, itemWidthPx))
                                    break
                                }
                                if (!change.pressed || change.isConsumed) break
                                change.consume()
                                fingerX = change.position.x
                            }
                        } finally {
                            fingerX = null
                        }
                    }
                },
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { tab ->
                FloatingNavItem(
                    tab = tab,
                    selected = currentTab == tab,
                    highlighted = highlighted == tab,
                    onSelect = { onTabSelected(tab) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        }
    }
}

private fun tabAt(x: Float, itemWidth: Float): MainTab {
    val tabs = MainTab.entries
    return tabs[(x / itemWidth).toInt().coerceIn(0, tabs.lastIndex)]
}

@Composable
private fun FloatingNavItem(
    tab: MainTab,
    selected: Boolean,
    highlighted: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val color by animateColorAsState(
        targetValue = if (highlighted) {
            NavBarColors.Selected
        } else {
            NavBarColors.Unselected
        },
        label = "navItemColor",
    )
    Column(
        // El toque lo maneja la barra; esto lo expone a TalkBack.
        modifier = modifier.semantics(mergeDescendants = true) {
            role = Role.Tab
            this.selected = selected
            onClick {
                onSelect()
                true
            }
        },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(24.dp),
        )
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
