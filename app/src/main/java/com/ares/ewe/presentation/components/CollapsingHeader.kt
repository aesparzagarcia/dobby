package com.ares.ewe.presentation.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Encabezado que se oculta con el dedo al bajar la lista y regresa en cuanto se sube un poco. */
@Stable
class CollapsingHeaderState internal constructor(
    private val scrollState: ScrollableState,
    private val scope: CoroutineScope,
) {
    internal var fullHeight = 0f
    internal var hidden by mutableFloatStateOf(0f)
        private set
    private var settleJob: Job? = null

    /** 0 = visible, 1 = oculto. */
    internal val progress: Float
        get() = if (fullHeight > 0f) (hidden / fullHeight).coerceIn(0f, 1f) else 0f

    val nestedScrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (available.y == 0f) return Offset.Zero
            settleJob?.cancel()
            // Sin más contenido abajo no hay razón para ganar espacio.
            if (available.y < 0f && !scrollState.canScrollForward) return Offset.Zero
            val previous = hidden
            hidden = (previous - available.y).coerceIn(0f, fullHeight)
            return Offset(0f, previous - hidden)
        }

        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
            if (hidden > 0f && hidden < fullHeight) {
                settle(if (progress > 0.5f) fullHeight else 0f)
            }
            return Velocity.Zero
        }
    }

    fun expand() {
        if (hidden > 0f) settle(0f)
    }

    private fun settle(target: Float) {
        settleJob?.cancel()
        settleJob = scope.launch {
            animate(
                initialValue = hidden,
                targetValue = target,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            ) { value, _ -> hidden = value.coerceIn(0f, fullHeight) }
        }
    }
}

@Composable
fun rememberCollapsingHeaderState(scrollState: ScrollableState): CollapsingHeaderState {
    val scope = rememberCoroutineScope()
    return remember(scrollState, scope) { CollapsingHeaderState(scrollState, scope) }
}

/** Reduce el alto del contenido conforme se oculta y lo desliza hacia arriba. */
fun Modifier.collapsingHeader(state: CollapsingHeaderState): Modifier =
    clipToBounds().layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        state.fullHeight = placeable.height.toFloat()
        val height = (placeable.height - state.hidden).roundToInt().coerceIn(0, placeable.height)
        layout(placeable.width, height) {
            placeable.place(0, height - placeable.height)
        }
    }

/** Desvanece y encoge el elemento entre los avances [from] y [to] del encabezado. */
fun Modifier.collapsingHeaderItem(
    state: CollapsingHeaderState,
    from: Float,
    to: Float,
): Modifier = graphicsLayer {
    val amount = ((state.progress - from) / (to - from)).coerceIn(0f, 1f)
    alpha = 1f - amount
    val scale = 1f - 0.12f * amount
    scaleX = scale
    scaleY = scale
    transformOrigin = TransformOrigin(0.5f, 1f)
}

/**
 * Título, buscador y filtros. Al bajar, el título se oculta, el buscador toma su lugar y se queda fijo,
 * y los filtros se esconden detrás de él.
 */
@Composable
fun PinnedSearchHeader(
    state: CollapsingHeaderState,
    color: Color,
    title: @Composable () -> Unit,
    search: @Composable () -> Unit,
    categories: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Layout(
        content = {
            Box { title() }
            Box(modifier = Modifier.background(color)) { search() }
            Box { categories() }
        },
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds(),
    ) { measurables, constraints ->
        val childConstraints = constraints.copy(minHeight = 0)
        val (titleItem, searchItem, categoriesItem) = measurables.map { it.measure(childConstraints) }
        val collapsible = titleItem.height + categoriesItem.height
        state.fullHeight = collapsible.toFloat()

        val hidden = state.hidden.roundToInt().coerceIn(0, collapsible)
        // Primero sube todo hasta que se va el título; después solo suben los filtros.
        val titleShift = hidden.coerceAtMost(titleItem.height)
        layout(constraints.maxWidth, collapsible + searchItem.height - hidden) {
            // Lo que ya quedó oculto no se coloca, para que no reciba toques.
            if (titleShift < titleItem.height) {
                titleItem.placeWithLayer(0, -titleShift) {
                    alpha = 1f - (titleShift / (titleItem.height * 0.8f)).coerceIn(0f, 1f)
                }
            }
            if (hidden < collapsible) {
                categoriesItem.placeWithLayer(0, titleItem.height + searchItem.height - hidden) {
                    alpha = 1f -
                        ((hidden - titleShift) / (categoriesItem.height * 0.8f)).coerceIn(0f, 1f)
                }
            }
            searchItem.place(0, titleItem.height - titleShift, zIndex = 1f)
        }
    }
}

private val EdgeFadeHeight = 32.dp

/**
 * Desvanece la lista en [color] al llegar al encabezado, para que las fotos no se corten en una línea.
 * Va encima de la lista, en su propia capa: así el scroll no la redibuja ni redibuja la lista.
 */
@Composable
fun TopEdgeFade(scrollState: ScrollableState, color: Color, modifier: Modifier = Modifier) {
    // Solo cambia al dejar el inicio o volver a él, no en cada paso del scroll.
    val alpha = animateFloatAsState(
        targetValue = if (scrollState.canScrollBackward) 1f else 0f,
        label = "topEdgeFade",
    )
    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .height(EdgeFadeHeight)
            .graphicsLayer { this.alpha = alpha.value }
            .drawWithCache {
                val brush = Brush.verticalGradient(
                    0f to color,
                    0.35f to color.copy(alpha = 0.8f),
                    0.7f to color.copy(alpha = 0.3f),
                    1f to color.copy(alpha = 0f),
                )
                onDrawBehind { drawRect(brush) }
            },
    )
}

/** Cierra el teclado al arrastrar la lista, sin recomponer la pantalla. */
@Composable
fun ClearFocusOnDrag(interactionSource: InteractionSource) {
    val focusManager = LocalFocusManager.current
    LaunchedEffect(interactionSource, focusManager) {
        interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start) focusManager.clearFocus()
        }
    }
}
