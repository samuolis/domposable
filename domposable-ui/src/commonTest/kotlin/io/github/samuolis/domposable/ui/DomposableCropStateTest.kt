package io.github.samuolis.domposable.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class DomposableCropStateTest {
    @Test
    fun offCenterPinchKeepsSourcePointUnderMovingFingers() {
        val crop = DomposableCropState(800, 600, 4.0 / 3)
        crop.transform(anchorX = 0.25, anchorY = 0.5, panX = 0.125, panY = 0.25, zoomFactor = 2.0)

        assertEquals(DomposableCropRegion(50.0, 75.0, 400.0, 300.0), crop.region)
    }

    @Test
    fun zoomAndPanClampToImageBoundsAndResetRestoresInitialAspect() {
        val crop = DomposableCropState(800, 600, 4.0 / 3, maxZoom = 2.0)
        crop.transform(anchorX = 0.5, anchorY = 0.5, panX = -2.0, panY = -2.0, zoomFactor = 8.0)
        assertEquals(DomposableCropRegion(400.0, 300.0, 400.0, 300.0), crop.region)

        crop.selectAspectRatio(1.0)
        assertEquals(DomposableCropRegion(100.0, 0.0, 600.0, 600.0), crop.region)
        crop.reset()
        assertEquals(DomposableCropRegion(0.0, 0.0, 800.0, 600.0), crop.region)
        assertEquals(4.0 / 3, crop.aspectRatio)
    }
}
