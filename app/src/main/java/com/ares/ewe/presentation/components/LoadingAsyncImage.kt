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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import com.ares.ewe.core.theme.DobbyColors

private val ImagePlaceholderGray = Color(0xFFF3F4F6)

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

    SubcomposeAsyncImage(
        model = model,
        contentDescription = contentDescription,
        modifier = modifier.background(placeholderBackground),
        contentScale = contentScale,
        loading = {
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
        },
        error = {
            Box(
                modifier = Modifier.fillMaxSize().padding(contentPadding),
                contentAlignment = Alignment.Center,
            ) {
                error?.invoke()
            }
        },
        success = { success ->
            if (backdropAspect != null) {
                ImageBackdrop(
                    drawable = success.result.drawable,
                    cacheKey = success.result.memoryCacheKey?.key ?: model.toString(),
                    containerAspect = backdropAspect,
                )
            }
            SubcomposeAsyncImageContent(modifier = Modifier.padding(contentPadding))
        },
    )
}
