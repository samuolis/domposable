package io.github.samuolis.domposable.editor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.samuolis.domposable.ui.DomposableCropRegion
import io.github.samuolis.domposable.ui.DomposableCropState
import io.github.samuolis.domposable.ui.DomposableCropViewport
import io.github.samuolis.domposable.ui.DomposableModifier
import kotlin.math.min
import kotlin.math.roundToInt

private const val QUARTER_TURNS = 4
internal const val FULL_QUALITY = 100

enum class EditorImageFormat(
    val mimeType: String,
) {
    Jpeg("image/jpeg"),
    Png("image/png"),
    Webp("image/webp"),
}

class EditedImage internal constructor(
    val bytes: ByteArray,
    val mimeType: String,
    val width: Int,
    val height: Int,
)

/** A decoded, upright preview and its export source. Keep it scoped to one editing dialog. */
class DomposableEditorImage internal constructor(
    val width: Int,
    val height: Int,
    internal val paint: @Composable (EditorFrame, String) -> Unit,
    internal val encode: suspend (EditorFrame, EditorImageFormat, Int, Int) -> EditedImage,
)

@Stable
class DomposableImageEditorState(
    val image: DomposableEditorImage,
    private val initialRatio: Double,
    private val maxZoom: Double = 8.0,
) {
    private var turns by mutableStateOf(0)
    private var mirrored by mutableStateOf(false)
    var crop by mutableStateOf(newCrop(initialRatio))
        private set

    private fun newCrop(ratio: Double): DomposableCropState =
        if (turns % 2 == 0) {
            DomposableCropState(image.width, image.height, ratio, maxZoom)
        } else {
            DomposableCropState(image.height, image.width, ratio, maxZoom)
        }

    /** Turn the photo clockwise about the point currently framed. */
    fun rotateRight() {
        val old = crop
        val region = old.region
        val x = (region.left + region.width / 2) / old.sourceWidth
        val y = (region.top + region.height / 2) / old.sourceHeight
        turns = (turns + if (mirrored) QUARTER_TURNS - 1 else 1) % QUARTER_TURNS
        crop =
            newCrop(old.aspectRatio).also {
                it.zoomTo(old.zoom)
                val r = it.region

                fun position(
                    center: Double,
                    size: Int,
                    span: Double,
                ): Double = if (size <= span) 0.0 else ((center * size - span / 2) / (size - span)).coerceIn(0.0, 1.0)
                it.positionAt(position(1 - y, it.sourceWidth, r.width), position(x, it.sourceHeight, r.height))
            }
    }

    /** Reflect the framed photo about its horizontal center. */
    fun flipHorizontal() {
        mirrored = !mirrored
        crop.positionAt(1 - crop.horizontalPosition, crop.verticalPosition)
    }

    fun reset() {
        turns = 0
        mirrored = false
        crop = newCrop(initialRatio)
    }

    internal fun frame() = EditorFrame(turns, mirrored, crop.region, crop.sourceWidth, crop.sourceHeight)

    /** Encode once at confirmation. The output never exceeds the decoded source or maxEdge. */
    suspend fun export(
        format: EditorImageFormat,
        maxEdge: Int,
        quality: Int = 90,
    ): EditedImage {
        require(maxEdge > 0 && quality in 0..FULL_QUALITY)
        return image.encode(frame(), format, maxEdge, quality)
    }
}

@Composable
fun DomposableImageEditor(
    state: DomposableImageEditorState,
    description: String,
    modifier: DomposableModifier = DomposableModifier,
) {
    DomposableCropViewport(state.crop, modifier) { state.image.paint(state.frame(), description) }
}

internal data class EditorFrame(
    val turns: Int,
    val mirrored: Boolean,
    val region: DomposableCropRegion,
    val width: Int,
    val height: Int,
) {
    fun outputSize(
        sourceWidth: Int,
        sourceHeight: Int,
        maxEdge: Int,
    ): Pair<Int, Int> {
        val swapped = turns % 2 != 0
        val w = region.width * (if (swapped) sourceHeight else sourceWidth) / width
        val h = region.height * (if (swapped) sourceWidth else sourceHeight) / height
        val scale = min(1.0, maxEdge / maxOf(w, h))
        return (w * scale).roundToInt().coerceAtLeast(1) to (h * scale).roundToInt().coerceAtLeast(1)
    }

    // Maps unit source coordinates to unit viewport coordinates, including user orientation.
    fun matrix(): EditorMatrix {
        val sx = width / region.width
        val sy = height / region.height
        val a = intArrayOf(1, 0, -1, 0)[turns]
        val b = intArrayOf(0, 1, 0, -1)[turns]
        val mirror = if (mirrored) -1 else 1
        val tx = if (turns == 1 || turns == 2) 1 else 0
        val ty = if (turns >= 2) 1 else 0
        return EditorMatrix(
            mirror * a * sx,
            b * sy,
            -mirror * b * sx,
            a * sy,
            (if (mirrored) 1 - tx else tx) * sx - region.left / region.width,
            ty * sy - region.top / region.height,
        )
    }
}

internal data class EditorMatrix(
    val scaleX: Double,
    val shearY: Double,
    val shearX: Double,
    val scaleY: Double,
    val offsetX: Double,
    val offsetY: Double,
)
