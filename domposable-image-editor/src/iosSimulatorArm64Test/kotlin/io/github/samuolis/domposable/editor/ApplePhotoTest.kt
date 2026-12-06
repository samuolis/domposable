package io.github.samuolis.domposable.editor

import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.platform.registerSkikoComposeImplementation
import coil3.ImageLoader
import coil3.PlatformContext
import kotlinx.coroutines.runBlocking
import kotlin.io.encoding.Base64
import kotlin.test.Test
import kotlin.test.assertEquals

class ApplePhotoTest {
    @Test
    @OptIn(InternalComposeUiApi::class)
    fun cropsAHeicPhotoToAnUploadablePng() =
        runBlocking {
            registerSkikoComposeImplementation()
            val context = PlatformContext.INSTANCE
            val loader = ImageLoader.Builder(context).build()
            try {
                val photo = loadDomposableEditorImage(Base64.decode(HEIC), loader, context)
                assertEquals(setOf(60, 80), setOf(photo.width, photo.height))
                val state = DomposableImageEditorState(photo, 1.0)
                val encoded = state.export(EditorImageFormat.Png, 32)
                assertEquals(32, encoded.width)
                assertEquals(32, encoded.height)
                assertEquals("PNG", encoded.bytes.decodeToString(1, 4))
            } finally {
                loader.shutdown()
            }
        }

    private companion object {
        // Synthetic two-color HEIC encoded with Apple's ImageIO.
        const val HEIC =
            "AAAAJGZ0eXBoZWljAAAAAG1pZjFNaVBybWlhZk1pSEJoZWljAAABwm1ldGEAAAAAAAAAIWhkbHIAAAAAAAAAAHBpY3QA" +
                "AAAAAAAAAAAAAAAAAAAAJGRpbmYAAAAcZHJlZgAAAAAAAAABAAAADHVybCAAAAABAAAADnBpdG0AAAAAAAEAAAA4aWlu" +
                "ZgAAAAAAAgAAABVpbmZlAgAAAAABAABodmMxAAAAABVpbmZlAgAAAQACAABFeGlmAAAAABppcmVmAAAAAAAAAA5jZHNj" +
                "AAIAAQABAAAA5WlwcnAAAADEaXBjbwAAABNjb2xybmNseAACAAIABoAAAAAMY2xsaQDLAEAAAAAUaXNwZQAAAAAAAABQ" +
                "AAAAPAAAAAlpcm90AwAAABBwaXhpAAAAAAMICAgAAABwaHZjQwEDcAAAALAAAAAAAB7wAPz9+PgAAAsDoAABABdAAQwB" +
                "//8DcAAAAwCwAAADAAADAB5wJKEAAQAiQgEBA3AAAAMAsAAAAwAAAwAeoBQgQcFN4h7kWVTcCAgYAqIAAQAJRAHAYXLI" +
                "RFNkAAAAGWlwbWEAAAAAAAAAAQABBoECAwWGhAAAACxpbG9jAAAAAEQAAAIAAQAAAAEAAAIaAAAAQgACAAAAAQAAAfYA" +
                "AAAkAAAAAW1kYXQAAAAAAAAAdgAAAAZFeGlmAABNTQAqAAAACAABARIAAwAAAAEABgAAAAAAAAAAAD4oAa+jY0aBfP/9" +
                "2s//9uX7L9AHsPzFkF/nV/uYq/8Bn//+KWenWKnun/4c6/Bigf9vheO2ABegJ2EnLUO9uA=="
    }
}
