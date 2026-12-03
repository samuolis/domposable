# Wasm input and accessibility

The Wasm demo renders the same shared feature sources through Compose UI. Open the input lab as [semantic HTML](https://samuolis.github.io/domposable/demo/#/inputs) or [Wasm](https://samuolis.github.io/domposable/wasm/#/inputs) to compare a labelled form, validation, disabled controls and a help dialog.

```kotlin
var name by rememberSaveable { mutableStateOf("") }
var privatePhrase by remember { mutableStateOf("") }

DomposableTextField(name, { name = it }, "Display name")
DomposableTextField(
    privatePhrase,
    { privatePhrase = it },
    "Private phrase",
    purpose = DomposableInputPurpose.Password,
)
```

The example retains ordinary drafts through browser restoration. Its sample password stays in memory and is never registered with browser-history saveables; a page refresh clears it. The Material adapter keeps its internal password editor state in `remember`, leaving persistence to the application instead of automatically saving private text. The purpose controls native keyboard input and password masking, while HTML uses a native password input. The Wasm semantics mirror exposes a masked password field. Domposable hides the underlying password editor from the accessibility tree so it cannot announce the unmasked value.

## Supported baseline and test boundaries

The Wasm comparison uses **Compose Multiplatform 1.13.0** with its experimental accessibility mirror. Semantic HTML is the primary web renderer; use it for browser forms and accessible web applications.

Chromium checks exercise native keyboard text input, Unicode, password masking and exclusion from browser history, controlled callbacks, disabled canvas interactions, navigation draft retention and action/Escape dismissal. Screenshot checks cover the shared layouts. These are functional and visual checks, not a guarantee of accessible Wasm controls.

HTML retains native labelled controls, checked/disabled/error state, modal focus isolation and zero-violation WCAG 2 A/AA checks in Chromium, Firefox and WebKit. Native host tests retain their own form validation, state and dialog assertions.

The comparison host explicitly enables the upstream mirror:

```kotlin
ComposeViewport(document.getElementById("root")!!, configure = {
    isA11YEnabled = true
}) {
    DemoApp()
}
```

## Stable-bridge audit

Compose Multiplatform 1.13.0 exposes field names, toggle roles and state, disabled state, and modal semantics. The Chromium comparison checks them alongside canvas interaction and rendered dialog dismissal.

The WCAG audit runs all WCAG 2 A/AA axe rules and pins the exact findings. The current input lab has two headings without levels, three tabs without a tablist parent, an invalid orientation attribute on a scrolling region, and the canvas’s generic role. The report is written to `build/accessibility/wasm-input-lab.json` before the assertion, including on failure. The [Compose bridge source](https://repo.maven.apache.org/maven2/org/jetbrains/compose/ui/ui-wasm-js/1.13.0/ui-wasm-js-1.13.0-sources.jar) is available for comparison.

Wasm remains an experimental comparison. Physical screen-reader review is deferred, and these checks do not establish parity with HTML or native assistive technology. No stable 1.0 release is scheduled.

## Reproduce

```sh
./gradlew :demo:jsBrowserDevelopmentWebpack :demo:wasmJsBrowserDevelopmentWebpack
python scripts/ci/browser_preview.py
npx playwright test tests/browser/input-lab.spec.ts
./gradlew :demo:jvmTest --tests '*InputLabTest'
```
