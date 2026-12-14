package io.github.samuolis.domposable.material

import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import io.github.samuolis.domposable.ui.DomposableSnackbarDuration
import io.github.samuolis.domposable.ui.DomposableSnackbarHost
import io.github.samuolis.domposable.ui.DomposableSnackbarHostState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h640dp-mdpi")
class NativeSnackbarExitTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun dismissalKeepsCustomContentUntilExitFinishes() = verifyExit(queueNext = false)

    @Test
    fun queuedRequestDoesNotReplaceOutgoingContent() = verifyExit(queueNext = true)

    private fun verifyExit(queueNext: Boolean) {
        val state = DomposableSnackbarHostState()
        compose.setContent {
            DomposableMaterialTheme {
                DomposableSnackbarHost(state) { Text("Custom ${it.message}") }
                LaunchedEffect(state) {
                    state.showSnackbar("first", duration = DomposableSnackbarDuration.Indefinite)
                    if (queueNext) state.showSnackbar("second", duration = DomposableSnackbarDuration.Indefinite)
                }
            }
        }
        compose.onNodeWithText("Custom first").assertExists()
        compose.mainClock.autoAdvance = false
        compose.runOnIdle { checkNotNull(state.currentSnackbarData).dismiss() }
        repeat(3) {
            compose.mainClock.advanceTimeByFrame()
            compose.onNodeWithText("first").assertDoesNotExist()
            compose.onNodeWithText("Custom first").assertExists()
        }
        compose.mainClock.advanceTimeBy(1000)
        compose.onNodeWithText("Custom first").assertDoesNotExist()
        if (queueNext) compose.onNodeWithText("Custom second").assertExists()
    }
}
