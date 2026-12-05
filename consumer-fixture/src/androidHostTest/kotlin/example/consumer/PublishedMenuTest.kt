package example.consumer

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.samuolis.domposable.material.DomposableMaterialTheme
import io.github.samuolis.domposable.ui.DomposableMenu
import io.github.samuolis.domposable.ui.DomposableMenuItem
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PublishedMenuTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun publishedMenuOpensWithConsumerMaterialVersion() {
        var clicks = 0
        val pinned = mutableStateOf(false)
        compose.setContent {
            DomposableMaterialTheme {
                DomposableMenu(
                    expanded = true,
                    onDismiss = {},
                    items =
                        listOf(
                            DomposableMenuItem("Edit", { clicks++ }),
                            DomposableMenuItem("Pin", { pinned.value = !pinned.value }, checked = pinned.value),
                            DomposableMenuItem("Current folder", { clicks++ }, selected = true),
                        ),
                )
            }
        }
        compose
            .onNodeWithText("Pin")
            .assertIsNotSelected()
            .performClick()
            .assertIsSelected()
        compose.onNodeWithText("Current folder").assertIsSelected()
        compose.onNodeWithText("Edit").performClick()
        compose.runOnIdle { assertEquals(1, clicks) }
    }
}
