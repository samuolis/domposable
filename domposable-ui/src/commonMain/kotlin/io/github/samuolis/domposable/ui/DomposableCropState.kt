package io.github.samuolis.domposable.ui

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

private const val VIEWPORT_CENTER = 0.5

/** A rectangular crop in pixels of the oriented source image, before output sizing. */
data class DomposableCropRegion(
    val left: Double,
    val top: Double,
    val width: Double,
    val height: Double,
)

/** Shared framing for a fixed rectangular viewport and its exported source region. */
@Stable
class DomposableCropState(
    val sourceWidth: Int,
    val sourceHeight: Int,
    private val initialAspectRatio: Double,
    val maxZoom: Double = 8.0,
) {
    init {
        require(sourceWidth > 0 && sourceHeight > 0)
        require(initialAspectRatio.toFloat().let { it.isFinite() && it > 0 })
        require(maxZoom.isFinite() && maxZoom >= 1)
    }

    var aspectRatio: Double by mutableStateOf(initialAspectRatio)
        private set

    var region: DomposableCropRegion by mutableStateOf(centeredRegion(initialAspectRatio))
        private set

    val zoom: Double
        get() = centeredRegion(aspectRatio).width / region.width

    val horizontalPosition: Double
        get() = position(region.left, sourceWidth - region.width)

    val verticalPosition: Double
        get() = position(region.top, sourceHeight - region.height)

    /** Sets zoom around the viewport center, for keyboard and slider controls. */
    fun zoomTo(value: Double) {
        require(value.isFinite())
        transform(VIEWPORT_CENTER, VIEWPORT_CENTER, 0.0, 0.0, value.coerceIn(1.0, maxZoom) / zoom)
    }

    /** Sets the crop position between the source edges, in fractions from 0 to 1. */
    fun positionAt(
        horizontal: Double,
        vertical: Double,
    ) {
        require(horizontal.isFinite() && vertical.isFinite())
        val current = region
        region =
            current.copy(
                left = (sourceWidth - current.width) * horizontal.coerceIn(0.0, 1.0),
                top = (sourceHeight - current.height) * vertical.coerceIn(0.0, 1.0),
            )
    }

    /** Changes the frame to a centered crop at the selected aspect ratio. */
    fun selectAspectRatio(ratio: Double) {
        require(ratio.toFloat().let { it.isFinite() && it > 0 })
        if (ratio == aspectRatio) return
        aspectRatio = ratio
        region = centeredRegion(ratio)
    }

    /** Restores the initial frame and centered position. */
    fun reset() {
        aspectRatio = initialAspectRatio
        region = centeredRegion(initialAspectRatio)
    }

    /**
     * Applies a pan and zoom in viewport fractions. The source point at the previous anchor
     * follows that anchor as it moves by the pan, until the crop reaches the image boundary.
     */
    fun transform(
        anchorX: Double,
        anchorY: Double,
        panX: Double,
        panY: Double,
        zoomFactor: Double,
    ) {
        require(anchorX.isFinite() && anchorY.isFinite() && panX.isFinite() && panY.isFinite())
        require(zoomFactor.isFinite() && zoomFactor > 0)
        val current = region
        val base = centeredRegion(aspectRatio)
        val zoom = (base.width / current.width * zoomFactor).coerceIn(1.0, maxZoom)
        val width = base.width / zoom
        val height = base.height / zoom
        val left = current.left + current.width * anchorX - width * (anchorX + panX)
        val top = current.top + current.height * anchorY - height * (anchorY + panY)
        region =
            DomposableCropRegion(
                left = left.coerceIn(0.0, sourceWidth - width),
                top = top.coerceIn(0.0, sourceHeight - height),
                width = width,
                height = height,
            )
    }

    private fun position(
        offset: Double,
        room: Double,
    ) = if (room > 0) offset / room else VIEWPORT_CENTER

    private fun centeredRegion(ratio: Double): DomposableCropRegion {
        val width = minOf(sourceWidth.toDouble(), sourceHeight * ratio)
        val height = minOf(sourceHeight.toDouble(), width / ratio)
        return DomposableCropRegion(
            left = (sourceWidth - width) / 2,
            top = (sourceHeight - height) / 2,
            width = width,
            height = height,
        )
    }
}
