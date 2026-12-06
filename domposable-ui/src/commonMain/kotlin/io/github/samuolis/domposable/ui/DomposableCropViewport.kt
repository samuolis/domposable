package io.github.samuolis.domposable.ui

import androidx.compose.runtime.Composable

/**
 * A fixed-aspect crop viewport with pan and pinch. Paint the oriented source image in [content]
 * using the provided source region, and use that same region to export.
 *
 * The caller owns image loading, encoding, dialog controls and keyboard-accessible alternatives
 * to gestures. The viewport should be given a bounded width.
 */
@Composable
fun DomposableCropViewport(
    state: DomposableCropState,
    modifier: DomposableModifier = DomposableModifier,
    content: @Composable (DomposableCropRegion) -> Unit,
) {
    RenderDomposableCropViewport(state, modifier) {
        content(state.region)
    }
}

@Composable
internal expect fun RenderDomposableCropViewport(
    state: DomposableCropState,
    modifier: DomposableModifier,
    content: @Composable () -> Unit,
)
