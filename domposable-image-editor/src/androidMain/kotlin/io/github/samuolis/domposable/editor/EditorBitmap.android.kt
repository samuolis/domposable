package io.github.samuolis.domposable.editor

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import coil3.request.ImageRequest
import coil3.request.allowHardware
import java.io.ByteArrayOutputStream

internal actual fun ImageRequest.Builder.configureEditorDecode(edge: Int) {
    allowHardware(false)
}

internal actual fun Bitmap.editorBitmap() = asImageBitmap()

@Suppress("DEPRECATION")
internal actual fun ImageBitmap.encodeEditorBitmap(
    format: EditorImageFormat,
    quality: Int,
): ByteArray {
    val encoding =
        when (format) {
            EditorImageFormat.Jpeg -> Bitmap.CompressFormat.JPEG
            EditorImageFormat.Png -> Bitmap.CompressFormat.PNG
            EditorImageFormat.Webp -> Bitmap.CompressFormat.WEBP
        }
    return ByteArrayOutputStream().use {
        check(asAndroidBitmap().compress(encoding, quality, it))
        it.toByteArray()
    }
}
