package io.github.samuolis.domposable.ui

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.toPixelMap
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DomposableCropImageTest {
    @Test
    fun offCenterCropExportsTheSelectedSourcePixels() {
        val image = ImageBitmap(80, 60)
        val canvas = Canvas(image)
        canvas.drawRect(Rect(0f, 0f, 80f, 60f), Paint().apply { color = Color.Red })
        canvas.drawRect(Rect(40f, 0f, 80f, 60f), Paint().apply { color = Color.Blue })

        val state = DomposableCropState(80, 60, 4.0 / 3)
        state.zoomTo(2.0)
        state.positionAt(1.0, 0.0)

        val cropped = renderDomposableCrop(image, state.region, 40, 30)
        assertEquals(40, cropped.width)
        assertEquals(30, cropped.height)
        val pixels = cropped.toPixelMap()
        assertEquals(Color.Blue, pixels[2, 2])
        assertEquals(Color.Blue, pixels[38, 28])
    }
}
