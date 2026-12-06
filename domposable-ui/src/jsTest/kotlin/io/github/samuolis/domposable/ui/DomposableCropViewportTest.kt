package io.github.samuolis.domposable.ui

import io.github.samuolis.domposable.foundation.dp
import kotlinx.browser.document
import kotlinx.browser.window
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.promise
import org.jetbrains.compose.web.renderComposable
import org.w3c.dom.HTMLElement
import org.w3c.dom.events.Event
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DomposableCropViewportTest {
    @Test
    fun rectangularViewportPansPinchesAndReturnsToOneFinger() =
        CoroutineScope(Dispatchers.Unconfined).promise {
            val root = document.createElement("div")
            document.body!!.appendChild(root)
            val state = DomposableCropState(800, 600, 4.0 / 3)
            val composition =
                renderComposable(root) {
                    DomposableCropViewport(state, DomposableModifier.width(320.dp)) {}
                }
            try {
                suspendCoroutine { continuation ->
                    window.requestAnimationFrame { continuation.resume(Unit) }
                }
                val viewport = root.querySelector("[style*='touch-action']") as HTMLElement
                val bounds = viewport.getBoundingClientRect()
                assertEquals(320.0, bounds.width, 0.1)
                assertEquals(240.0, bounds.height, 0.1)
                // Synthetic events do not register an active pointer with the browser.
                viewport.asDynamic().setPointerCapture = { _: Int -> }
                viewport.dispatchEvent(pointer("pointerdown", 1, 120))
                viewport.dispatchEvent(pointer("pointerdown", 2, 200))
                viewport.dispatchEvent(pointer("pointermove", 1, 80))
                assertTrue(state.region.width < 600)
                viewport.dispatchEvent(pointer("pointerup", 2, 200))
                val beforePan = state.region
                viewport.dispatchEvent(pointer("pointermove", 1, 70))
                assertEquals(beforePan.width, state.region.width, 0.001)
                assertTrue(state.region.left > beforePan.left)
            } finally {
                composition.dispose()
                root.parentNode?.removeChild(root)
            }
        }

    private fun pointer(
        type: String,
        id: Int,
        x: Int,
    ): Event {
        val options = js("({})")
        options.pointerId = id
        options.clientX = x
        options.clientY = 120
        options.button = 0
        val construct: (
            String,
            dynamic,
        ) -> Event = js("(function (type, options) { return new PointerEvent(type, options); })")
        return construct(type, options)
    }
}
