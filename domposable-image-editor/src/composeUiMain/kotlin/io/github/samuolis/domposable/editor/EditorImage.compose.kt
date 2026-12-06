package io.github.samuolis.domposable.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import coil3.Bitmap
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.request.CachePolicy
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.size.Precision
import coil3.size.Scale
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.ceil
import androidx.compose.ui.graphics.Canvas as BitmapCanvas

private const val PREVIEW_EDGE = 2048

/** Load a local Coil model using the host's ImageLoader. A larger decode is deferred until export. */
suspend fun loadDomposableEditorImage(
    model: Any,
    loader: ImageLoader,
    context: PlatformContext,
): DomposableEditorImage {
    suspend fun decode(edge: Int): Pair<ImageBitmap, Boolean> {
        val request =
            ImageRequest
                .Builder(context)
                .data(model)
                .memoryCachePolicy(CachePolicy.DISABLED)
                .size(edge, edge)
                .precision(Precision.INEXACT)
                .scale(Scale.FIT)
                .apply { configureEditorDecode(edge) }
                .build()
        return when (val result = loader.execute(request)) {
            is SuccessResult -> result.image.toBitmap().editorBitmap() to result.isSampled
            is ErrorResult -> throw result.throwable
        }
    }
    val (preview, sampled) = decode(PREVIEW_EDGE)
    return editorImage(preview) { edge ->
        if (sampled &&
            edge > maxOf(preview.width, preview.height)
        ) {
            decode(edge).first
        } else {
            preview
        }
    }
}

/** Open an already oriented bitmap without another decode. */
fun domposableEditorImage(bitmap: ImageBitmap): DomposableEditorImage = editorImage(bitmap) { bitmap }

private fun editorImage(
    preview: ImageBitmap,
    source: suspend (Int) -> ImageBitmap,
) = DomposableEditorImage(
    preview.width,
    preview.height,
    paint = { frame, description ->
        Canvas(Modifier.fillMaxSize().semantics { contentDescription = description }) {
            drawIntoCanvas { it.drawFrame(preview, frame, size.width, size.height) }
        }
    },
    encode = { frame, format, maxEdge, quality ->
        val fraction = maxOf(frame.region.width, frame.region.height) / maxOf(frame.width, frame.height)
        val bitmap = source(ceil(maxEdge / fraction).toInt())
        withContext(Dispatchers.Default) {
            val (w, h) = frame.outputSize(bitmap.width, bitmap.height, maxEdge)
            val output = ImageBitmap(w, h)
            BitmapCanvas(output).drawFrame(bitmap, frame, w.toFloat(), h.toFloat())
            EditedImage(output.encodeEditorBitmap(format, quality), format.mimeType, w, h)
        }
    },
)

private fun BitmapCanvas.drawFrame(
    bitmap: ImageBitmap,
    frame: EditorFrame,
    width: Float,
    height: Float,
) {
    val m = frame.matrix()
    val transform =
        Matrix().apply {
            this[0, 0] = (m.scaleX * width / bitmap.width).toFloat()
            this[0, 1] = (m.shearY * height / bitmap.width).toFloat()
            this[1, 0] = (m.shearX * width / bitmap.height).toFloat()
            this[1, 1] = (m.scaleY * height / bitmap.height).toFloat()
            this[3, 0] = (m.offsetX * width).toFloat()
            this[3, 1] = (m.offsetY * height).toFloat()
        }
    save()
    try {
        concat(transform)
        drawImage(bitmap, Offset.Zero, Paint().apply { filterQuality = FilterQuality.Medium })
    } finally {
        restore()
    }
}

internal expect fun ImageRequest.Builder.configureEditorDecode(edge: Int)

internal expect fun Bitmap.editorBitmap(): ImageBitmap

internal expect fun ImageBitmap.encodeEditorBitmap(
    format: EditorImageFormat,
    quality: Int,
): ByteArray
