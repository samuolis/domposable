package io.github.samuolis.domposable.ui

import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.Canvas as ComposeCanvas

@Composable
internal actual fun RenderDomposableCropViewport(
    state: DomposableCropState,
    modifier: DomposableModifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier
            .aspectRatio(state.aspectRatio.toFloat())
            .toComposeModifier()
            .clipToBounds()
            .then(
                Modifier.pointerInput(state) {
                    detectTransformGestures { anchor, pan, zoom, _ ->
                        if (size.width > 0 && size.height > 0 && zoom > 0f) {
                            state.transform(
                                anchorX = anchor.x.toDouble() / size.width,
                                anchorY = anchor.y.toDouble() / size.height,
                                panX = pan.x.toDouble() / size.width,
                                panY = pan.y.toDouble() / size.height,
                                zoomFactor = zoom.toDouble(),
                            )
                        }
                    }
                },
            ),
    ) {
        content()
    }
}

/** Displays an oriented bitmap of the whole source image. A downsampled preview is also accepted. */
@Composable
fun DomposableCropImage(
    image: ImageBitmap,
    state: DomposableCropState,
    description: String,
    modifier: DomposableModifier = DomposableModifier,
) {
    DomposableCropViewport(state, modifier) { region ->
        val horizontalScale = image.width.toDouble() / state.sourceWidth
        val verticalScale = image.height.toDouble() / state.sourceHeight
        val preview =
            DomposableCropRegion(
                left = region.left * horizontalScale,
                top = region.top * verticalScale,
                width = region.width * horizontalScale,
                height = region.height * verticalScale,
            )
        ComposeCanvas(Modifier.fillMaxSize().semantics { contentDescription = description }) {
            drawIntoCanvas { it.drawCrop(image, preview, size.width, size.height) }
        }
    }
}

/** Rasterizes the selected source rectangle at a caller-chosen output size. */
fun renderDomposableCrop(
    image: ImageBitmap,
    region: DomposableCropRegion,
    outputWidth: Int,
    outputHeight: Int,
): ImageBitmap {
    require(outputWidth > 0 && outputHeight > 0)
    require(
        region.left >= 0 && region.top >= 0 && region.width > 0 && region.height > 0 &&
            region.left <= image.width - region.width && region.top <= image.height - region.height,
    )
    return ImageBitmap(outputWidth, outputHeight).also {
        Canvas(it).drawCrop(image, region, outputWidth.toFloat(), outputHeight.toFloat())
    }
}

private fun Canvas.drawCrop(
    image: ImageBitmap,
    region: DomposableCropRegion,
    width: Float,
    height: Float,
) {
    save()
    try {
        scale(width / region.width.toFloat(), height / region.height.toFloat())
        translate(-region.left.toFloat(), -region.top.toFloat())
        drawImage(image, Offset.Zero, Paint().apply { filterQuality = FilterQuality.Medium })
    } finally {
        restore()
    }
}
