package io.github.samuolis.domposable.material

import kotlinx.browser.document
import org.w3c.dom.Element
import org.w3c.dom.HTMLInputElement
import org.w3c.dom.ParentNode
import org.w3c.dom.ShadowRoot
import org.w3c.dom.events.Event

internal actual fun protectPasswordBackingInput(): () -> Unit {
    val listener: (Event) -> Unit = { event ->
        val input = event.target as? Element
        if (input?.classList?.contains("compose-backing-field") == true &&
            input.getAttribute("inputmode") == "password"
        ) {
            if (input is HTMLInputElement) {
                input.type = "password"
            } else {
                // Compose 1.13 edits in a hidden contenteditable span. Its separate
                // semantics mirror already exposes a masked password field.
                input.setAttribute("aria-hidden", "true")
            }
        }
    }
    val roots = mutableListOf<ShadowRoot>()

    fun attach(parent: ParentNode) {
        val elements = parent.querySelectorAll("*")
        for (index in 0 until elements.length) {
            val root = (elements.item(index) as? Element)?.shadowRoot ?: continue
            // Focus transfers within a shadow root do not reach document listeners.
            root.addEventListener("focus", listener, true)
            roots += root
            attach(root)
        }
    }
    attach(document)
    return { roots.forEach { it.removeEventListener("focus", listener, true) } }
}
