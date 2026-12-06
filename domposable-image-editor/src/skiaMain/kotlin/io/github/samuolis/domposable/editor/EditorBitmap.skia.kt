package io.github.samuolis.domposable.editor

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.jetbrains.skia.impl.use

internal actual fun Bitmap.editorBitmap() = asComposeImageBitmap()

internal actual fun ImageBitmap.encodeEditorBitmap(
    format: EditorImageFormat,
    quality: Int,
): ByteArray {
    val encoding =
        when (format) {
            EditorImageFormat.Jpeg -> EncodedImageFormat.JPEG
            EditorImageFormat.Png -> EncodedImageFormat.PNG
            EditorImageFormat.Webp -> EncodedImageFormat.WEBP
        }
    return Image.makeFromBitmap(asSkiaBitmap()).use { image ->
        checkNotNull(image.encodeToData(encoding, quality)).use { it.bytes }
    }
}
