package com.ares.ewe.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import com.ares.ewe.core.theme.DobbyColors
import kotlinx.coroutines.delay

private val ImagePlaceholderGray = Color(0xFFF3F4F6)
private const val SpinnerDelayMillis = 200L

/**
 * [backdropAspect] is the container's width / height. When set, the bars left by
 * [ContentScale.Fit] are filled with a blurred copy of the photo, unless the photo
 * already has a white or transparent background.
 *
 * [contentPadding] insets the photo but not the blurred fill, which still covers the container.
 */
@Composable
fun LoadingAsyncImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    placeholderBackground: Color = ImagePlaceholderGray,
    backdropAspect: Float? = null,
    contentPadding: PaddingValues = PaddingValues(),
    error: @Composable (() -> Unit)? = null,
) {
    if (model == null) {
        Box(
            modifier = modifier.background(placeholderBackground).padding(contentPadding),
            contentAlignment = Alignment.Center,
        ) {
            error?.invoke()
        }
        return
    }

    // `AsyncImage` instead of `SubcomposeAsyncImage`: subcomposition made every new row of a list
    // drop several frames while scrolling.
    val state = remember(model) { mutableStateOf<AsyncImagePainter.State>(AsyncImagePainter.State.Empty) }
    Box(
        modifier = modifier.background(placeholderBackground),
        contentAlignment = Alignment.Center,
        propagateMinConstraints = true,
    ) {
        if (backdropAspect != null) {
            LoadedImageBackdrop(state = state, model = model, containerAspect = backdropAspect)
        }
        AsyncImage(
            model = model,
            contentDescription = contentDescription,
            modifier = Modifier.padding(contentPadding),
            onState = { state.value = it },
            contentScale = contentScale,
        )
        ImageStatusOverlay(state = state, contentPadding = contentPadding, error = error)
    }
}

// These read the state on their own, so a loaded photo does not recompose the whole image.

@Composable
private fun LoadedImageBackdrop(
    state: State<AsyncImagePainter.State>,
    model: Any,
    containerAspect: Float,
) {
    val success = state.value as? AsyncImagePainter.State.Success ?: return
    ImageBackdrop(
        drawable = success.result.drawable,
        cacheKey = success.result.memoryCacheKey?.key ?: model.toString(),
        containerAspect = containerAspect,
    )
}

@Composable
private fun ImageStatusOverlay(
    state: State<AsyncImagePainter.State>,
    contentPadding: PaddingValues,
    error: @Composable (() -> Unit)?,
) {
    when (state.value) {
        is AsyncImagePainter.State.Loading -> DelayedSpinner()
        is AsyncImagePainter.State.Error -> Box(
            modifier = Modifier.fillMaxSize().padding(contentPadding),
            contentAlignment = Alignment.Center,
        ) {
            error?.invoke()
        }
        else -> Unit
    }
}

/** Photos already in memory load before the delay, so they never create the animated spinner. */
@Composable
private fun DelayedSpinner() {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(SpinnerDelayMillis)
        visible = true
    }
    if (!visible) return
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(24.dp),
            strokeWidth = 2.dp,
            color = DobbyColors.Primary,
        )
    }
}
