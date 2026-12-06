package io.github.samuolis.domposable.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Img
import org.w3c.dom.HTMLElement
import org.w3c.dom.pointerevents.PointerEvent
import kotlin.math.hypot

@Composable
internal actual fun RenderDomposableCropViewport(
    state: DomposableCropState,
    modifier: DomposableModifier,
    content: @Composable () -> Unit,
) {
    val pointers = remember(state) { mutableMapOf<Int, CropPointer>() }
    DomposableHtmlModifiers(modifier) {
        Div(attrs = {
            domposableAttributes(modifier)
            style {
                property("position", "relative")
                property("width", "100%")
                property("aspect-ratio", state.aspectRatio.toString())
                property("overflow", "hidden")
                property("touch-action", "none")
            }
            addEventListener("pointerdown") { event ->
                val pointer = event.nativeEvent as PointerEvent
                val host = pointer.currentTarget as HTMLElement
                if (pointer.button.toInt() == 0 && pointers.size < 2) {
                    val bounds = host.getBoundingClientRect()
                    pointers[pointer.pointerId] =
                        CropPointer(
                            pointer.clientX - bounds.left,
                            pointer.clientY - bounds.top,
                        )
                    host.asDynamic().setPointerCapture(pointer.pointerId)
                }
            }
            addEventListener("pointermove") { event ->
                val pointer = event.nativeEvent as PointerEvent
                val old = pointers[pointer.pointerId] ?: return@addEventListener
                val host = pointer.currentTarget as HTMLElement
                val bounds = host.getBoundingClientRect()
                if (bounds.width <= 0 || bounds.height <= 0) return@addEventListener
                val next = CropPointer(pointer.clientX - bounds.left, pointer.clientY - bounds.top)
                val second = pointers.entries.firstOrNull { it.key != pointer.pointerId }?.value
                pointers[pointer.pointerId] = next
                val oldCenter = second?.let(old::midpoint) ?: old
                val newCenter = second?.let(next::midpoint) ?: next
                val oldDistance = second?.let(old::distanceTo) ?: 0.0
                val newDistance = second?.let(next::distanceTo) ?: 0.0
                val zoom = if (oldDistance > 0 && newDistance > 0) newDistance / oldDistance else 1.0

                state.transform(
                    anchorX = oldCenter.x / bounds.width,
                    anchorY = oldCenter.y / bounds.height,
                    panX = (newCenter.x - oldCenter.x) / bounds.width,
                    panY = (newCenter.y - oldCenter.y) / bounds.height,
                    zoomFactor = zoom,
                )
            }
            listOf("pointerup", "pointercancel", "lostpointercapture").forEach { type ->
                addEventListener(type) { event ->
                    pointers.remove((event.nativeEvent as PointerEvent).pointerId)
                }
            }
        }) {
            content()
        }
    }
}

private data class CropPointer(
    val x: Double,
    val y: Double,
) {
    fun midpoint(other: CropPointer) = CropPointer((x + other.x) / 2, (y + other.y) / 2)

    fun distanceTo(other: CropPointer): Double = hypot(x - other.x, y - other.y)
}

/** Displays a browser image using the same oriented source rectangle supplied for Canvas export. */
@Composable
fun DomposableCropImage(
    source: String,
    state: DomposableCropState,
    description: String,
    modifier: DomposableModifier = DomposableModifier,
) {
    DomposableCropViewport(state, modifier) { region ->
        Img(src = source, alt = description, attrs = {
            attr("draggable", "false")
            style {
                property("position", "absolute")
                property("width", "${100.0 * state.sourceWidth / region.width}%")
                property("height", "${100.0 * state.sourceHeight / region.height}%")
                property("left", "${-100.0 * region.left / region.width}%")
                property("top", "${-100.0 * region.top / region.height}%")
                property("max-width", "none")
                property("max-height", "none")
                property("pointer-events", "none")
            }
        })
    }
}
