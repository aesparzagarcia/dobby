package com.ares.ewe.presentation.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Encabezado que se oculta con el dedo al bajar la lista y regresa en cuanto se sube un poco. */
@Stable
class CollapsingHeaderState internal constructor(
    private val listState: LazyListState,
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
            if (available.y < 0f && !listState.canScrollForward) return Offset.Zero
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
fun rememberCollapsingHeaderState(listState: LazyListState): CollapsingHeaderState {
    val scope = rememberCoroutineScope()
    return remember(listState, scope) { CollapsingHeaderState(listState, scope) }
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
