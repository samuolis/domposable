package io.github.samuolis.domposable.material

import io.github.samuolis.domposable.foundation.dp
import io.github.samuolis.domposable.ui.DomposableListItem
import io.github.samuolis.domposable.ui.DomposableModifier
import io.github.samuolis.domposable.ui.padding
import io.github.samuolis.domposable.ui.testId
import io.github.samuolis.domposable.ui.width
import kotlinx.browser.document
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.renderComposable
import org.w3c.dom.HTMLElement
import kotlin.test.Test
import kotlin.test.assertEquals

class HtmlListItemWidthTest {
    @Test
    fun rowsFillStartAlignedParentsThroughModifiersAndRespectExplicitWidths() {
        val root = document.createElement("div") as HTMLElement
        document.body!!.appendChild(root)
        val composition =
            renderComposable(root) {
                DomposableMaterialTheme {
                    Div(attrs = {
                        style {
                            property("width", "360px")
                            property("display", "flex")
                            property("flex-direction", "column")
                            property("align-items", "flex-start")
                        }
                    }) {
                        DomposableListItem("Short", modifier = DomposableModifier.testId("plain").padding(8.dp))
                        DomposableListItem("Open", onClick = {}, modifier = DomposableModifier.testId("action"))
                        DomposableListItem("Fixed", modifier = DomposableModifier.testId("fixed").width(160.dp))
                    }
                }
            }
        try {
            val rows = root.querySelectorAll(".d-list-item")
            assertEquals(344, (rows.item(0) as HTMLElement).offsetWidth)
            assertEquals(360, (rows.item(1) as HTMLElement).offsetWidth)
            assertEquals(160, (rows.item(2) as HTMLElement).offsetWidth)
        } finally {
            composition.dispose()
            root.parentNode?.removeChild(root)
        }
    }
}
