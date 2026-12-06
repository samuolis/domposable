package io.github.samuolis.domposable.editor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import io.github.samuolis.domposable.foundation.DomposableAlignment
import io.github.samuolis.domposable.foundation.DomposableButtonStyle
import io.github.samuolis.domposable.foundation.DomposableTextStyle
import io.github.samuolis.domposable.foundation.dp
import io.github.samuolis.domposable.ui.DomposableArrangement
import io.github.samuolis.domposable.ui.DomposableButton
import io.github.samuolis.domposable.ui.DomposableColumn
import io.github.samuolis.domposable.ui.DomposableFloatingToolbar
import io.github.samuolis.domposable.ui.DomposableFlowRow
import io.github.samuolis.domposable.ui.DomposableIcon
import io.github.samuolis.domposable.ui.DomposableIconButton
import io.github.samuolis.domposable.ui.DomposableModifier
import io.github.samuolis.domposable.ui.DomposableRadioButton
import io.github.samuolis.domposable.ui.DomposableSlider
import io.github.samuolis.domposable.ui.DomposableText
import io.github.samuolis.domposable.ui.DomposableVectorIcon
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
    val adjust: String,
    val zoom: String,
    val horizontalPosition: String,
    val verticalPosition: String,
)

private enum class EditorPanel { Ratios, Adjustments }

private val rotateIcon =
    DomposableVectorIcon(
        "M12 4a8 8 0 0 1 6 2.7V3h2v7h-7V8h3.9A6 6 0 1 0 18 13h2a8 8 0 1 1-8-9z",
    )
private val flipIcon =
    DomposableVectorIcon(
        "M11 3h2v3h-2zm0 5h2v3h-2zm0 5h2v3h-2zm0 5h2v3h-2zM2 18l7-12v12zm13 0V6l7 12zm2-2h1.5L17 13.4z",
        evenOdd = true,
    )

/** Keeps framing visible while the user chooses a ratio or opens the keyboard-accessible adjustments. */
@Composable
fun DomposableEditorToolbar(
    editor: DomposableImageEditorState,
    ratios: List<EditorAspectRatio>,
    labels: EditorToolbarLabels,
    enabled: Boolean = true,
) {
    val crop = editor.crop
    var panel by remember(editor) { mutableStateOf<EditorPanel?>(null) }
    val group = remember(editor) { "image-aspect-${Random.nextLong()}" }
    val ratioLabel = ratios.firstOrNull { it.ratio == crop.aspectRatio }?.label ?: labels.aspect
    DomposableColumn(modifier = DomposableModifier.fillMaxWidth(), gap = 6.dp, alignment = DomposableAlignment.Center) {
        when (panel) {
            EditorPanel.Ratios -> {
                DomposableFlowRow(gap = 6.dp, arrangement = DomposableArrangement.Center) {
                    ratios.forEach { ratio ->
                        DomposableRadioButton(
                            selected = crop.aspectRatio == ratio.ratio,
                            onClick = {
                                crop.selectAspectRatio(ratio.ratio)
                                panel = null
                            },
                            label = ratio.label,
                            groupName = group,
                            enabled = enabled,
                        )
                    }
                }
            }

            EditorPanel.Adjustments -> {
                EditorAdjustments(editor, labels, enabled)
            }

            null -> {
                Unit
            }
        }
        DomposableFloatingToolbar(expanded = true) {
            if (ratios.isNotEmpty()) {
                DomposableIconButton(
                    onClick = { panel = if (panel == EditorPanel.Ratios) null else EditorPanel.Ratios },
                    label = "${labels.aspect} $ratioLabel",
                    checked = panel == EditorPanel.Ratios,
                    enabled = enabled,
                ) { DomposableText(ratioLabel, style = DomposableTextStyle.Label) }
            }
            DomposableIconButton(
                editor::rotateRight,
                labels.rotate,
                enabled = enabled,
            ) { DomposableIcon(rotateIcon, null) }
            DomposableIconButton(
                editor::flipHorizontal,
                labels.flip,
                enabled = enabled,
            ) { DomposableIcon(flipIcon, null) }
            DomposableButton(
                onClick = { panel = if (panel == EditorPanel.Adjustments) null else EditorPanel.Adjustments },
                enabled = enabled,
                style =
                    if (panel ==
                        EditorPanel.Adjustments
                    ) {
                        DomposableButtonStyle.FilledTonal
                    } else {
                        DomposableButtonStyle.Text
                    },
            ) { DomposableText(labels.adjust) }
        }
    }
}

@Composable
private fun EditorAdjustments(
    editor: DomposableImageEditorState,
    labels: EditorToolbarLabels,
    enabled: Boolean,
) {
    val crop = editor.crop
    DomposableColumn(modifier = DomposableModifier.fillMaxWidth(), gap = 6.dp) {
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
