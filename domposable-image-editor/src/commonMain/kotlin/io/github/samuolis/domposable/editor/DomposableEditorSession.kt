package io.github.samuolis.domposable.editor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

/** Owns loading and confirmation for a single dialog. Disposal cancels pending work. */
class DomposableEditorSession internal constructor(
    private val scope: CoroutineScope,
    private val onError: (Exception) -> Unit,
) {
    var editor: DomposableImageEditorState? by mutableStateOf(null)
        internal set
    var saving: Boolean by mutableStateOf(false)
        private set

    fun confirm(
        format: EditorImageFormat,
        maxEdge: Int,
        quality: Int,
        onResult: suspend (EditedImage) -> Unit,
    ) {
        val current = editor ?: return
        if (saving) return
        saving = true
        // Capture the exact visible frame before any later pointer event can change it.
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                val image = current.export(format, maxEdge, quality)
                ensureActive()
                onResult(image)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (
                @Suppress("TooGenericExceptionCaught") error: Exception,
            ) {
                onError(error)
            } finally {
                saving = false
            }
        }
    }
}

@Composable
fun rememberDomposableEditorSession(
    sourceKey: Any,
    initialRatio: Double,
    maxZoom: Double = 8.0,
    onError: (Exception) -> Unit,
    load: suspend () -> DomposableEditorImage,
): DomposableEditorSession =
    key(sourceKey, initialRatio, maxZoom) {
        val latestError by rememberUpdatedState(onError)
        val scope = rememberCoroutineScope()
        val session = remember { DomposableEditorSession(scope) { latestError(it) } }
        LaunchedEffect(session) {
            try {
                val image = load()
                ensureActive()
                session.editor = DomposableImageEditorState(image, initialRatio, maxZoom)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (
                @Suppress("TooGenericExceptionCaught") error: Exception,
            ) {
                latestError(error)
            }
        }
        session
    }
