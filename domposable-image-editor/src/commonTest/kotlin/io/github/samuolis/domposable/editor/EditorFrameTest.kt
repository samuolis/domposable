package io.github.samuolis.domposable.editor

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EditorFrameTest {
    private val source = DomposableEditorImage(80, 60, { _, _ -> }, { _, _, _, _ -> error("unused") })

    @Test
    fun quarterTurnsAndMirrorsComposeInVisibleCoordinates() {
        val state = DomposableImageEditorState(source, 1.0)

        fun point(
            x: Double,
            y: Double,
        ): Pair<Double, Double> {
            val m = state.frame().matrix()
            return (m.scaleX * x + m.shearX * y + m.offsetX) to (m.shearY * x + m.scaleY * y + m.offsetY)
        }
        val pointBefore = point(0.7, 0.3)
        state.rotateRight()
        val rotated = point(0.7, 0.3)
        assertEquals(1 - pointBefore.second, rotated.first, 1e-8)
        assertEquals(pointBefore.first, rotated.second, 1e-8)
        state.flipHorizontal()
        val flipped = point(0.7, 0.3)
        assertEquals(1 - rotated.first, flipped.first, 1e-8)
        state.rotateRight()
        val turnedMirror = point(0.7, 0.3)
        assertEquals(1 - flipped.second, turnedMirror.first, 1e-8)
        assertEquals(flipped.first, turnedMirror.second, 1e-8)
        state.reset()
        assertEquals(pointBefore, point(0.7, 0.3))
    }

    @Test
    fun flippedOffCenterCropKeepsTheSelectedSourceAndRespectsOutputLimits() {
        val state = DomposableImageEditorState(source, 4.0 / 3)
        state.crop.zoomTo(2.0)
        state.crop.positionAt(1.0, 0.0)
        state.flipHorizontal()
        assertEquals(0.0, state.crop.horizontalPosition)
        assertEquals(40 to 30, state.frame().outputSize(80, 60, 1920))
        assertEquals(20 to 15, state.frame().outputSize(800, 600, 20))
        state.rotateRight()
        assertTrue(state.crop.region.left >= 0)
    }
}
