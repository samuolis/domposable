# Floating pill navigation adapter

`DomposablePillNavigationBar` declares keyed destinations and delegates its Compose renderer to the independent Compose Pill library. Wrap a page in `DomposablePillBackdropHost`, and place `DomposablePillBackdropSource` around content behind the bar. The navigation item callbacks and application routes remain caller-owned. See `consumer-fixture/src/commonMain/kotlin/example/consumer/PillConsumer.kt` for a portable example.

Compose targets support solid, frosted and custom glass appearances. A missing source uses the library's solid fallback. Semantic HTML renders an ordinary accessible navigation element and does not promise the Compose visual effect, collapse animation or scrubbing. HTML retains safe destination links, including modified clicks, and exposes the supplied accessible name and badge.

The dependency is limited to `composeUiMain`; no Compose nodes run under the DOM applier. The adapter uses the published Compose Pill 0.3.0 artifact. The Material navigation catalog demonstrates the shared API on both renderers.

HTML keeps destination labels visible and uses CSS for the pill surface and backdrop. Collapse, drag and scrub are Compose Pill interactions.
