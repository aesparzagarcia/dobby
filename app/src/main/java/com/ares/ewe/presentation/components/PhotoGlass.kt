package com.ares.ewe.presentation.components

import android.os.Build
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.dp

private val GlassBlurRadius = 12.dp
private val GlassBorder = Color.Black.copy(alpha = 0.08f)
private const val GlassTintAlpha = 0.5f
private const val GlassFallbackAlpha = 0.72f

/** Older versions cannot blur, or do not refresh the blur when the photo changes. */
private val supportsGlassBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S_V2

/** Shares what a photo draws with the glass buttons placed on top of it. */
@Stable
class PhotoGlassState internal constructor(internal val photo: GraphicsLayer) {
    internal var photoPosition by mutableStateOf(Offset.Zero)
}

@Composable
fun rememberPhotoGlassState(): PhotoGlassState {
    val layer = rememberGraphicsLayer()
    return remember(layer) { PhotoGlassState(layer) }
}

/** Marks the content that shows blurred through [photoGlass]. */
fun Modifier.photoGlassSource(state: PhotoGlassState): Modifier =
    if (!supportsGlassBlur) {
        this
    } else {
        onGloballyPositioned { state.photoPosition = it.positionInWindow() }
            .drawWithContent {
                state.photo.record { this@drawWithContent.drawContent() }
                drawLayer(state.photo)
            }
    }

/**
 * Frosted circle that blurs the photo behind it. Before Android 12L it is only translucent.
 * On a wide element the circle becomes a capsule.
 * Must not be placed inside the content marked with [photoGlassSource].
 */
@Composable
fun Modifier.photoGlass(
    state: PhotoGlassState,
    tintAlpha: Float = GlassTintAlpha,
    fallbackAlpha: Float = GlassFallbackAlpha,
): Modifier {
    val outlined = Modifier.border(1.dp, GlassBorder, CircleShape).clip(CircleShape)
    if (!supportsGlassBlur) {
        return then(outlined).drawBehind { drawRect(Color.White.copy(alpha = fallbackAlpha)) }
    }
    val blurred = rememberGraphicsLayer()
    var position by remember { mutableStateOf(Offset.Zero) }
    return onGloballyPositioned { position = it.positionInWindow() }
        .then(outlined)
        .drawBehind {
            val offset = position - state.photoPosition
            val radius = GlassBlurRadius.toPx()
            blurred.renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
            blurred.record {
                translate(-offset.x, -offset.y) { drawLayer(state.photo) }
            }
            drawLayer(blurred)
            drawRect(Color.White.copy(alpha = tintAlpha))
        }
}
