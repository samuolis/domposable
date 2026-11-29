package io.github.samuolis.domposable.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf

internal val LocalDomposableNativeMenuFocusable = staticCompositionLocalOf { true }

/**
 * Opens a menu without taking native window focus when [nativeFocusable] is false. This lets an
 * existing text input keep its keyboard open. A non-focusable menu cannot receive native Back
 * events; the caller must handle Back while it is open. HTML retains its standard menu focus
 * behavior. Existing menu overloads remain focusable by default.
 */
@Composable
fun DomposableMenu(
    props: DomposableMenuProps,
    nativeFocusable: Boolean,
    modifier: DomposableModifier = DomposableModifier,
    content: @Composable () -> Unit = {},
) {
    CompositionLocalProvider(LocalDomposableNativeMenuFocusable provides nativeFocusable) {
        DomposableMenu(props, modifier, content)
    }
}
