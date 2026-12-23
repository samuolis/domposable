package io.github.samuolis.domposable.material

import io.github.samuolis.domposable.ui.DomposableModalLayout
import kotlinx.browser.window
import org.w3c.dom.HTMLElement
import org.w3c.dom.events.Event
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

private const val HTML_MODAL_SWIPE_SELECTOR = ".d-sheet-drag-handle,.d-dialog-header"
private const val HTML_MODAL_SWIPE_CONTROL_SELECTOR =
    "button,input,textarea,select,a,[role=button],[contenteditable=true],[tabindex]"
private const val HTML_MODAL_HORIZONTAL_SLOP = 12.0
private const val HTML_MODAL_MIN_SWIPE_DISTANCE = 32.0
private const val HTML_MODAL_MIN_SWIPE_VELOCITY = 0.6
private const val HTML_MODAL_MIN_SWIPE_THRESHOLD = 72.0
private const val HTML_MODAL_MAX_SWIPE_THRESHOLD = 120.0
private const val HTML_MODAL_SWIPE_THRESHOLD_FRACTION = 0.2
private const val HTML_MODAL_PARTIAL_ANCHOR_HEIGHT_FRACTION = 0.49
private const val HTML_MODAL_SHEET_TRANSITION_MS = 180
private const val HTML_MODAL_SAMPLE_INTERVAL_MS = 16.0
private const val HTML_MODAL_VELOCITY_MAX_AGE_MS = 100.0
private const val HTML_MODAL_ANCHOR_TRANSITION =
    "max-height 180ms ease-out, translate 180ms ease-out"

private data class ModalSwipeStart(
    val pointerId: Int,
    val target: HTMLElement,
    val x: Double,
    val y: Double,
    val time: Double,
)

private fun isHorizontalSwipe(
    dx: Double,
    dy: Double,
): Boolean = abs(dx) > max(HTML_MODAL_HORIZONTAL_SLOP, abs(dy))

private fun isSignificantSwipe(
    distance: Double,
    elapsed: Double,
    height: Double,
): Boolean {
    val threshold =
        min(
            HTML_MODAL_MAX_SWIPE_THRESHOLD,
            max(
                HTML_MODAL_MIN_SWIPE_THRESHOLD,
                height * HTML_MODAL_SWIPE_THRESHOLD_FRACTION,
            ),
        )
    val magnitude = abs(distance)
    val sufficientDistance = magnitude >= threshold
    val sufficientVelocity =
        magnitude >= HTML_MODAL_MIN_SWIPE_DISTANCE && magnitude / elapsed >= HTML_MODAL_MIN_SWIPE_VELOCITY
    return sufficientDistance || sufficientVelocity
}

private fun findModalSwipeStart(
    event: Event,
    sheet: HTMLElement,
): ModalSwipeStart? {
    if (!isSheetDragHandleVisible(sheet)) return null
    val pointer = event.asDynamic()
    val target = event.target as? HTMLElement
    val area = target?.closest(HTML_MODAL_SWIPE_SELECTOR) as? HTMLElement
    val control = target?.closest(HTML_MODAL_SWIPE_CONTROL_SELECTOR)
    val primaryPointer = pointer.isPrimary == true && pointer.button == 0
    val validArea = area != null && sheet.contains(area)
    val startsOnContent = control == null || area?.contains(control) != true
    if (!primaryPointer || !validArea || !startsOnContent) return null
    val pointerId = (pointer.pointerId as? Number)?.toInt() ?: return null
    val x = (pointer.clientX as? Number)?.toDouble() ?: return null
    val y = (pointer.clientY as? Number)?.toDouble() ?: return null
    return ModalSwipeStart(pointerId, area!!, x, y, event.timeStamp.toDouble())
}

internal fun isSheetDragHandleVisible(sheet: HTMLElement): Boolean {
    val handle = sheet.querySelector(".d-sheet-drag-handle") as? HTMLElement ?: return false
    return window.getComputedStyle(handle).display != "none"
}

internal fun installModalSheetSwipe(
    sheet: HTMLElement,
    layout: DomposableModalLayout,
    skipPartiallyExpanded: Boolean,
    dismiss: () -> Unit,
): () -> Unit = ModalSheetSwipeController(sheet, layout, skipPartiallyExpanded, dismiss).install()

@Suppress("TooManyFunctions")
private class ModalSheetSwipeController(
    private val sheet: HTMLElement,
    private val layout: DomposableModalLayout,
    private val skipPartiallyExpanded: Boolean,
    private val dismiss: () -> Unit,
) {
    private var pointerId: Int? = null
    private var captureTarget: HTMLElement? = null
    private var startX = 0.0
    private var startY = 0.0
    private var startTime = 0.0
    private var distance = 0.0
    private var startHeight = 0.0
    private var initialMaxHeight = ""
    private var partialAnchor = false
    private var sampleY = 0.0
    private var sampleTime = 0.0
    private var velocity = 0.0
    private var dismissTimer: Int? = null

    private val down: (Event) -> Unit = { event -> handleDown(event) }
    private val move: (Event) -> Unit = { event -> handleMove(event) }
    private val up: (Event) -> Unit = { event -> handleUp(event) }
    private val cancel: (Event) -> Unit = { event ->
        if (pointerId != null && event.asDynamic().pointerId == pointerId) reset()
    }

    fun install(): () -> Unit {
        sheet.addEventListener("pointerdown", down)
        sheet.addEventListener("pointermove", move)
        sheet.addEventListener("pointerup", up)
        sheet.addEventListener("pointercancel", cancel)
        sheet.addEventListener("lostpointercapture", cancel)
        return {
            sheet.removeEventListener("pointerdown", down)
            sheet.removeEventListener("pointermove", move)
            sheet.removeEventListener("pointerup", up)
            sheet.removeEventListener("pointercancel", cancel)
            sheet.removeEventListener("lostpointercapture", cancel)
            dismissTimer?.let { window.clearTimeout(it) }
            dismissTimer = null
            reset()
        }
    }

    private fun handleDown(event: Event) {
        if (pointerId != null || dismissTimer != null) return
        val start = findModalSwipeStart(event, sheet) ?: return
        pointerId = start.pointerId
        startX = start.x
        startY = start.y
        startTime = start.time
        sampleY = start.y
        sampleTime = start.time
        velocity = 0.0
        startHeight = sheet.getBoundingClientRect().height
        initialMaxHeight = sheet.style.getPropertyValue("max-height")
        partialAnchor = hasPartialAnchor()
        captureTarget = start.target
        if (jsTypeOf(start.target.asDynamic().setPointerCapture) == "function") {
            start.target.asDynamic().setPointerCapture(start.pointerId)
        }
    }

    private fun handleMove(event: Event) {
        if (pointerId == null || event.asDynamic().pointerId != pointerId) return
        if (!isSheetDragHandleVisible(sheet)) {
            reset()
            return
        }
        val pointer = event.asDynamic()
        val dx = (pointer.clientX as Number).toDouble() - startX
        val dy = (pointer.clientY as Number).toDouble() - startY
        if (distance == 0.0 && isHorizontalSwipe(dx, dy)) {
            reset()
            return
        }
        distance = dy
        updateVelocity((pointer.clientY as Number).toDouble(), event.timeStamp.toDouble())
        renderDrag()
        if (event.cancelable) event.preventDefault()
    }

    private fun updateVelocity(
        pointerY: Double,
        now: Double,
    ) {
        val elapsed = now - sampleTime
        if (elapsed >= HTML_MODAL_SAMPLE_INTERVAL_MS) {
            velocity = (pointerY - sampleY) / elapsed
            sampleY = pointerY
            sampleTime = now
        }
    }

    private fun renderDrag() {
        sheet.style.setProperty("transition", "none")
        val expanded = sheet.classList.contains("d-sheet-expanded")
        val movingBetweenAnchors = if (expanded) distance > 0 else distance < 0
        if (partialAnchor && movingBetweenAnchors) {
            val height = max(0.0, startHeight - distance)
            val boundary = if (expanded) layout.partialSheetMaxHeightCss() else layout.modalMaxHeightCss()
            val value =
                when {
                    boundary == null -> "${height}px"
                    expanded -> "max($boundary, ${height}px)"
                    else -> "min($boundary, ${height}px)"
                }
            sheet.style.setProperty("max-height", value)
            sheet.style.setProperty("translate", "0 0")
        } else {
            if (initialMaxHeight.isEmpty()) {
                sheet.style.removeProperty("max-height")
            } else {
                sheet.style.setProperty("max-height", initialMaxHeight)
            }
            sheet.style.setProperty("translate", "0 ${max(0.0, distance)}px")
        }
    }

    @Suppress("CyclomaticComplexMethod")
    private fun handleUp(event: Event) {
        if (pointerId == null || event.asDynamic().pointerId != pointerId) return
        if (!isSheetDragHandleVisible(sheet)) {
            reset()
            return
        }
        val elapsed = max(1.0, event.timeStamp.toDouble() - startTime)
        if (!updateDistanceFromPointerUp(event)) {
            reset()
            return
        }
        val expanded = sheet.classList.contains("d-sheet-expanded")
        val hasPartialAnchor = partialAnchor
        val recentVelocity =
            if (event.timeStamp.toDouble() - sampleTime <=
                HTML_MODAL_VELOCITY_MAX_AGE_MS
            ) {
                velocity
            } else {
                0.0
            }
        val flick =
            abs(distance) >= HTML_MODAL_MIN_SWIPE_DISTANCE &&
                abs(recentVelocity) >= HTML_MODAL_MIN_SWIPE_VELOCITY && recentVelocity * distance > 0
        val significant = flick || isSignificantSwipe(distance, elapsed, sheet.getBoundingClientRect().height)
        val downward = distance > 0.0
        if (!significant || !isTopmostModal(sheet)) {
            settle()
            return
        }
        when {
            !downward && !expanded && hasPartialAnchor -> {
                releasePointer()
                expand()
            }

            downward && expanded && hasPartialAnchor -> {
                releasePointer()
                collapse()
            }

            downward -> {
                dismissWithMotion()
            }

            else -> {
                settle()
            }
        }
    }

    private fun dismissWithMotion() {
        releasePointer()
        if (window.matchMedia("(prefers-reduced-motion: reduce)").matches) {
            dismiss()
            return
        }
        sheet.style.setProperty("transition", "translate 180ms cubic-bezier(.4,0,1,1)")
        sheet.style.setProperty("translate", "0 ${window.innerHeight}px")
        dismissTimer =
            window.setTimeout({
                dismissTimer = null
                dismiss()
            }, HTML_MODAL_SHEET_TRANSITION_MS)
    }

    private fun settle() {
        releasePointer()
        sheet.style.setProperty(
            "transition",
            "translate 220ms cubic-bezier(.2,.8,.2,1), max-height 220ms cubic-bezier(.2,.8,.2,1)",
        )
        sheet.style.setProperty("translate", "0 0")
        if (initialMaxHeight.isEmpty()) {
            sheet.style.removeProperty("max-height")
        } else {
            sheet.style.setProperty("max-height", initialMaxHeight)
        }
    }

    private fun updateDistanceFromPointerUp(event: Event): Boolean {
        val pointer = event.asDynamic()
        val endY = (pointer.clientY as? Number)?.toDouble() ?: return true
        val endX = (pointer.clientX as? Number)?.toDouble()
        val dx = endX?.minus(startX) ?: 0.0
        val dy = endY - startY
        if (endX != null && isHorizontalSwipe(dx, dy)) return false
        distance = dy
        return true
    }

    private fun releasePointer() {
        val captured = pointerId
        pointerId = null
        val hasCapture = jsTypeOf(captureTarget?.asDynamic()?.hasPointerCapture) == "function"
        val captureIsHeld =
            captured != null && hasCapture && captureTarget?.asDynamic()?.hasPointerCapture(captured) == true
        if (captureIsHeld) captureTarget?.asDynamic()?.releasePointerCapture(captured!!)
        captureTarget = null
        distance = 0.0
    }

    private fun reset() {
        val wasDragging = pointerId != null
        releasePointer()
        sheet.style.removeProperty("translate")
        sheet.style.removeProperty("transition")
        if (wasDragging && initialMaxHeight.isNotEmpty()) sheet.style.setProperty("max-height", initialMaxHeight)
    }

    private fun expand() {
        sheet.classList.add("d-sheet-expanded")
        sheet.style.setProperty(
            "transition",
            HTML_MODAL_ANCHOR_TRANSITION,
        )
        sheet.style.setProperty("translate", "0 0")
        val expandedMaxHeight = layout.modalMaxHeightCss()
        if (expandedMaxHeight == null) {
            sheet.style.removeProperty("max-height")
        } else {
            sheet.style.setProperty("max-height", expandedMaxHeight)
        }
    }

    private fun collapse() {
        sheet.classList.remove("d-sheet-expanded")
        sheet.style.setProperty(
            "transition",
            HTML_MODAL_ANCHOR_TRANSITION,
        )
        sheet.style.setProperty("translate", "0 0")
        sheet.style.setProperty("max-height", layout.partialSheetMaxHeightCss())
    }

    private fun hasPartialAnchor(): Boolean {
        if (skipPartiallyExpanded) return false
        val bounds = sheet.getBoundingClientRect()
        return sheet.scrollHeight > sheet.clientHeight + 1 ||
            bounds.height >= window.innerHeight * HTML_MODAL_PARTIAL_ANCHOR_HEIGHT_FRACTION
    }
}
