package example.consumer

import androidx.compose.runtime.Composable
import io.github.samuolis.domposable.editor.DomposableEditorImage
import io.github.samuolis.domposable.editor.DomposableEditorToolbar
import io.github.samuolis.domposable.editor.DomposableImageEditor
import io.github.samuolis.domposable.editor.EditedImage
import io.github.samuolis.domposable.editor.EditorAspectRatio
import io.github.samuolis.domposable.editor.EditorImageFormat
import io.github.samuolis.domposable.editor.EditorToolbarLabels
import io.github.samuolis.domposable.editor.rememberDomposableEditorSession
import io.github.samuolis.domposable.ui.DomposableButton
import io.github.samuolis.domposable.ui.DomposableColumn

@Composable
fun PhotoEditor(
    photoId: String,
    load: suspend () -> DomposableEditorImage,
    onFailure: (Exception) -> Unit,
    upload: suspend (EditedImage) -> Unit,
) {
    val session = rememberDomposableEditorSession(photoId, 1.0, onError = onFailure, load = load)
    val state = session.editor ?: return
    DomposableColumn {
        DomposableImageEditor(state, "Photo preview")
        DomposableEditorToolbar(
            state,
            listOf(EditorAspectRatio("1:1", 1.0), EditorAspectRatio("4:3", 4.0 / 3)),
            EditorToolbarLabels(
                "Aspect ratio",
                "Rotate right",
                "Flip horizontal",
                "Adjust",
                "Zoom",
                "Horizontal position",
                "Vertical position",
            ),
            enabled = !session.saving,
        )
        DomposableButton("Reset", state::reset, enabled = !session.saving)
        DomposableButton(
            "Done",
            { session.confirm(EditorImageFormat.Jpeg, 1920, 85, upload) },
            enabled = !session.saving,
        )
    }
}
