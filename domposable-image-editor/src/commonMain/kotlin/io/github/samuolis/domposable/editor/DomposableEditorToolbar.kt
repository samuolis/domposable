package io.github.samuolis.domposable.editor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.samuolis.domposable.foundation.DomposableButtonStyle
import io.github.samuolis.domposable.foundation.DomposableTextStyle
import io.github.samuolis.domposable.foundation.dp
import io.github.samuolis.domposable.ui.DomposableArrangement
import io.github.samuolis.domposable.ui.DomposableButton
import io.github.samuolis.domposable.ui.DomposableColumn
import io.github.samuolis.domposable.ui.DomposableFlowRow
import io.github.samuolis.domposable.ui.DomposableModifier
import io.github.samuolis.domposable.ui.DomposableRadioButton
import io.github.samuolis.domposable.ui.DomposableSlider
import io.github.samuolis.domposable.ui.DomposableText
import io.github.samuolis.domposable.ui.fillMaxWidth
import kotlin.random.Random

data class EditorAspectRatio(
    val label: String,
    val ratio: Double,
) {
    init {
        require(label.isNotBlank() && ratio.isFinite() && ratio > 0)
    }
}

data class EditorToolbarLabels(
    val aspect: String,
    val rotate: String,
    val flip: String,
    val zoom: String,
    val horizontalPosition: String,
    val verticalPosition: String,
)

/** Keyboard-accessible controls for the same state as the touch viewport. */
@Composable
fun DomposableEditorToolbar(
    editor: DomposableImageEditorState,
    ratios: List<EditorAspectRatio>,
    labels: EditorToolbarLabels,
    enabled: Boolean = true,
) {
    val crop = editor.crop
    val group = remember(editor) { "image-aspect-${Random.nextLong()}" }
    DomposableColumn(modifier = DomposableModifier.fillMaxWidth(), gap = 6.dp) {
        DomposableText(labels.aspect, style = DomposableTextStyle.Label)
        DomposableFlowRow(gap = 6.dp, arrangement = DomposableArrangement.Center) {
            ratios.forEach { ratio ->
                DomposableRadioButton(
                    selected = crop.aspectRatio == ratio.ratio,
                    onClick = { crop.selectAspectRatio(ratio.ratio) },
                    label = ratio.label,
                    groupName = group,
                    enabled = enabled,
                )
            }
        }
        DomposableFlowRow(gap = 6.dp, arrangement = DomposableArrangement.Center) {
            DomposableButton(onClick = editor::rotateRight, enabled = enabled, style = DomposableButtonStyle.Text) {
                DomposableText(labels.rotate)
            }
            DomposableButton(onClick = editor::flipHorizontal, enabled = enabled, style = DomposableButtonStyle.Text) {
                DomposableText(labels.flip)
            }
        }
        EditorSlider(
            labels.zoom,
            crop.zoom.toFloat(),
            1f..crop.maxZoom.toFloat(),
            enabled,
        ) { crop.zoomTo(it.toDouble()) }
        EditorSlider(labels.horizontalPosition, (crop.horizontalPosition * 100).toFloat(), 0f..100f, enabled) {
            crop.positionAt(it / 100.0, crop.verticalPosition)
        }
        EditorSlider(labels.verticalPosition, (crop.verticalPosition * 100).toFloat(), 0f..100f, enabled) {
            crop.positionAt(crop.horizontalPosition, it / 100.0)
        }
    }
}

@Composable
private fun EditorSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    change: (Float) -> Unit,
) {
    if (label.isBlank()) return
    DomposableText(label, style = DomposableTextStyle.Label)
    DomposableSlider(value = value, onValueChange = change, label = label, range = range, steps = 19, enabled = enabled)
}
