![Domposable — native apps, real DOM, responsive by design](docs/assets/brand/header.svg)

# Domposable

**Build shared Compose UIs for Android, iOS and the web. Render real HTML in the browser.**

[![CI](https://github.com/samuolis/domposable/actions/workflows/ci.yml/badge.svg)](https://github.com/samuolis/domposable/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/samuolis/domposable)](https://github.com/samuolis/domposable/releases/latest)
[![License](https://img.shields.io/badge/license-Apache%202.0-blue.svg)](LICENSE)

[Documentation](https://samuolis.github.io/domposable/) · [Shopping demo](https://samuolis.github.io/domposable/shop/) · [Playground](https://samuolis.github.io/domposable/demo/) · [API reference](https://samuolis.github.io/domposable/api/)

Domposable is a Kotlin Multiplatform UI library. Write your components and layouts in `commonMain`, then render them with Compose UI on Android and iOS or semantic HTML on Kotlin/JS. Desktop and Wasm are available as experimental targets.

Start with the included Material 3 controls, adapt them to your brand, and wrap them behind your own component names. Your app keeps its state management, dependency injection and navigation.

[Podiumas](https://podiumas.eu/) uses Domposable in production. The same Events screen shows upcoming competitions in a single list on Android and iOS and a three-column grid on desktop web.

| Android · Pixel emulator | iOS · iPhone simulator |
| :---: | :---: |
| [![Podiumas Events in the native Android app](docs/assets/examples/podiumas-android.png)](docs/assets/examples/podiumas-android.png) | [![Podiumas Events in the native iOS app](docs/assets/examples/podiumas-ios.png)](docs/assets/examples/podiumas-ios.png) |

**Desktop web**

[![Podiumas Events in a desktop browser](docs/assets/examples/podiumas-desktop.png)](docs/assets/examples/podiumas-desktop.png)

<details>
<summary>See how the navigation bar minimizes as you scroll</summary>

| Android | iOS |
| :---: | :---: |
| ![Android event list with compact navigation](docs/assets/examples/podiumas-android-scrolled.png) | ![iOS event list with compact navigation](docs/assets/examples/podiumas-ios-scrolled.png) |

</details>

<details>
<summary>See the past-events filter in Lithuanian</summary>

<img src="docs/assets/examples/podiumas-lt.png" width="360" alt="Renginiai with Įvykę selected and the Grand show tournament in Vilnius">

</details>

## Contents

- [Features](#features)
- [Quick start](#quick-start)
- [How it works](#how-it-works)
- [Supported platforms](#supported-platforms)
- [Examples](#examples)
- [Modules](#modules)
- [Documentation](#documentation)
- [Contributing](#contributing)
- [License](#license)

## Features

- **Shared components and layouts.** Write ordinary Compose functions with your own state and callbacks.
- **Real HTML.** Use browser links, form controls, headings and page landmarks, styled with CSS.
- **Customizable design systems.** Set theme defaults and per-control styles. Use an app-owned platform implementation when a control needs different behavior.
- **Adaptive layouts.** Use available width to choose breakpoints, panes and layout recipes.
- **Material 3 controls.** Start with standard components and selected expressive variants. [Browse the catalog](docs/material-catalog.md).
- **Public-page export.** Generate HTML and CSS snapshots of existing public pages at build time. Configure the exporter in Kotlin Gradle with a list of routes. [Setup and limitations](docs/page-export.md).
- **Optional navigation and screen tooling.** Add Navigation 3, browser URL handling or KSP-generated entries when you need them.

Use components directly with Compose state, an existing ViewModel, Metro, Koin or another DI container. You do not need application KSP setup or a screen registry to use the components. Existing frameworks can also [reuse the generator with their own annotations and hosts](docs/screens.md#existing-annotations-and-application-hosts).

The core uses stable Compose Multiplatform. Native controls use the stable Material 3 artifact, including selected experimental Expressive APIs. See [tested versions and platform boundaries](docs/compatibility.md).

> [!NOTE]
> This README describes `main`. Choose a published version from [Releases](https://github.com/samuolis/domposable/releases). Before 1.0, minor releases may change APIs. Check the [migration guide](docs/migration.md) when upgrading.

## Quick start

### 1. Add the library

Add `mavenCentral()` and `google()` to your repositories, then replace `<released-version>` with a version from [Releases](https://github.com/samuolis/domposable/releases).

```kotlin
val domposableVersion = "<released-version>"

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation("io.github.samuolis.domposable:domposable-ui:$domposableVersion")
            // Optional: adaptive layout helpers.
            implementation("io.github.samuolis.domposable:domposable-adaptive:$domposableVersion")
        }
    }
}
```

The UI artifact includes the shared API and platform implementations. The Material artifact remains a compatibility alias. See the [installation guide](docs/getting-started.md) and [tested toolchain](docs/compatibility.md) for Compose plugins and target setup.

### 2. Write a shared feature

```kotlin
import androidx.compose.runtime.Composable
import io.github.samuolis.domposable.foundation.*
import io.github.samuolis.domposable.material.DomposableMaterialTheme
import io.github.samuolis.domposable.ui.*

@Composable
fun ContactsScreen(onAddContact: () -> Unit) {
    DomposableColumn(
        modifier = DomposableModifier.padding(16.dp),
        gap = 12.dp,
    ) {
        DomposableText("Contacts", style = DomposableTextStyle.Title)
        DomposableButton("Add contact", onAddContact)
    }
}

@Composable
fun App(onAddContact: () -> Unit) {
    DomposableMaterialTheme {
        ContactsScreen(onAddContact)
    }
}
```

### 3. Call it from your platform host

Use Android `setContent`, iOS `ComposeUIViewController`, a desktop Compose window or Kotlin/JS `renderComposable` for HTML. The feature and its callbacks stay in `commonMain`. The host selects the platform's composition environment. An optional experimental Wasm host is available for Compose UI comparisons.

[Platform entry-point examples →](docs/getting-started.md#platform-entry-points)

## How it works

For most apps, setup is simply `DomposableMaterialTheme { AppContent() }`. The theme supplies appearance values. Shared component calls use direct platform implementations to create controls and connect events to your callbacks.

```mermaid
flowchart TB
    Feature[Shared feature composable] --> Components[Domposable component calls]
    Components --> Platform[Compile-time expect / actual]
    Platform --> Native[Compose UI: Android, iOS, desktop, Wasm]
    Platform --> HTML[Semantic HTML and CSS: Kotlin/JS]
```

Built-in components use `expect` / `actual` directly. There is no component provider
to configure. Keep your own names such as `AppButton`, wrap Domposable controls,
and set colors, typography, shapes and styles through the theme. For a different
control implementation, use an app-owned platform contract.
[Follow the component call](docs/how-it-works.md).

Set brand defaults once. Every argument is optional:

```kotlin
DomposableMaterialTheme(
    colors = brandColors,
    styles = DomposableComponentStyles(
        button = DomposableButtonAppearance(shape = DomposableShape.Circle),
    ),
) {
    FeatureScreen()
}
```

Use `DomposableTheme.styles.button.copy(...)` for a local override. Nested themes inherit their enclosing brand values. Styles are composition-scoped, so different parts of an app can use different brands.

Custom cards are shared composition too: use `DomposableBox` for overlapping image/content layers, a portable gradient for the scrim, and the same theme for controls. Use application CSS when you need it inside a custom HTML renderer. [Build a card without CSS](docs/custom-components.md#image-cards-and-overlays-without-application-css) · [Card and pane demo](https://samuolis.github.io/domposable/demo/#/composition).

[Understand the API →](docs/how-it-works.md) · [Customize a design system →](docs/design-systems.md) · [Build adaptive layouts →](docs/adaptive.md)

### Start where your app is

| Your app | Adopt | Keep in your app |
| --- | --- | --- |
| Starting a shared UI | Components, themes and adaptive helpers | Models, DI and application behaviour |
| Has a design system | [Theme defaults](docs/design-systems.md#theme-defaults-and-component-overrides) and thin adapters behind existing component names | Brand tokens, product layouts and custom controls |
| Has Navigation 3 or another router | Optional entry display, pane and browser helpers | Back stack, entry decorators, route identity and URL policy |
| Has screen annotations and codegen | Optional KSP function driver | Annotation contract, DI bindings and generated host templates |

Components and adaptive helpers do not depend on the screen registry, navigator or ViewModel adapter. KSP is optional. Your app can use Koin, Metro, another DI container or no DI.

Existing Compose UI widgets cannot run inside an HTML composition. Sharing a feature requires portable component calls or your own native/HTML adapters. Existing Compose UI screens need migration beyond changing imports. [Migrate one feature at a time →](docs/migration.md)

## Supported platforms

| Target | Rendering | Support |
| --- | --- | --- |
| Android, API 24+ | Compose UI + Material 3 | Supported |
| iOS arm64 and arm64 simulator | Compose UI + Material 3 | Supported |
| Web, Kotlin/JS | Semantic DOM + CSS + browser controls | Supported |
| JVM desktop | Compose UI + Material 3 | Experimental |
| Web, Kotlin/Wasm | Compose UI in the browser | Experimental |

HTML and Wasm support optional browser history, hash or path URLs and portable entry-state restoration. HTML collections render all keyed items by default. Columns, rows, grids and tables can opt into [bounded windowing](https://samuolis.github.io/domposable/performance/).

### Web rendering and public pages

The HTML target is a client-rendered single-page application built on Compose HTML. It does not require Wasm and does not provide server-side rendering.

The optional [public-page exporter](docs/page-export.md) captures HTML, metadata and generated CSS at build time for an explicit list of routes, including public event pages. These snapshots can display content before JavaScript starts. This is prerendering, not SSR, and it does not guarantee search-engine indexing. The exporter is available from version 0.22.0.

[Compatibility, tested versions and platform boundaries →](docs/compatibility.md)

## Examples

The same Material controls on **Android**, **iOS** and **web**, from left to right. The screenshots cycle through actions, selection and feedback.

![Buttons, selection controls and feedback across Android, iOS and HTML](docs/assets/examples/material.gif)

- [Custom components and modifiers](docs/custom-components.md): shared component APIs, app-owned CSS/HTML decoration and native `drawBehind`. Web adapters can also [attach CSS and attributes directly](docs/modifiers.md#set-html-attributes-in-jsmain).
- [Component parameter reference](docs/component-reference.md) and [modifier signatures](docs/modifier-reference.md): generated from the current API.

| Example | What to explore | Open |
| --- | --- | --- |
| **Fieldwork shop** | Responsive storefront, product pages, filters, cart and checkout | [Live app](https://samuolis.github.io/domposable/shop/) · [Walkthrough](docs/shopping.md) |
| **Documents and data** | Rich inputs, typed choices, forms, disclosure, rich text, charts and interactive tables | [Shared source](demo/src/commonMain/kotlin/io/github/samuolis/domposable/demo/ProductComponentLab.kt) · [Recipes](docs/components.md#documents-rich-inputs-and-data) |
| **Material and expressive catalog** | Theme defaults, local appearance overrides, pickers, menus, expressive actions and screen chrome | [Live catalog](https://samuolis.github.io/domposable/demo/#/material/actions) · [Shared source](demo/src/commonMain/kotlin/io/github/samuolis/domposable/demo/MaterialCatalog.kt) · [API guide](docs/material-catalog.md) |
| **Component playground** | Shared controls, theme tokens and renderer customization | [Live app](https://samuolis.github.io/domposable/demo/) · [Components](docs/components.md) |
| **HTML / Wasm comparison** | The same feature at phone, tablet and desktop widths | [Compare](https://samuolis.github.io/domposable/compare/) |
| **Browser routes** | Clean paths, deep links and browser navigation | [URL example](https://samuolis.github.io/domposable/routes/tasks/welcome/) · [Routing guide](docs/screens.md) |
| **Large collections** | Measured lists, horizontal rows, responsive grids and semantic tables | [Gallery](https://samuolis.github.io/domposable/demo/#/collection-recipes) · [Guide](docs/performance.md) |
| **Navigation policies** | Route overlays, Back previews and live models across root switches | [Recipe](https://samuolis.github.io/domposable/demo/#/navigation-policies) · [Guide](docs/recipes.md) |
| **Saved root stacks** | Independent tabs, restored drafts and caller-owned Navigation 3 scenes | [Recipe source](demo/src/commonMain/kotlin/io/github/samuolis/domposable/demo/RootStackRecipe.kt) · [Guide](docs/recipes.md) |

### Collections with real table semantics

Compare grid, row and table layouts on **Android**, **iOS** and **web**, from left to right.

![Collection screenshots cycling through grid, row and table on all three platforms](docs/assets/examples/collection.gif)

[View the static table comparison](docs/assets/examples/collection-table.png)

[Explore large collections →](docs/performance.md)

### One shopping feature, multiple platforms

The fictional Fieldwork shop shares its catalogue, cart and feature composables. On the web it uses real links and form controls, with product URLs such as `/domposable/shop/products/canvas-weekender/`.

![Fieldwork storefront at desktop and mobile browser widths](docs/assets/examples/shop-web.png)

<details>
<summary><strong>See the same shop on Android and iOS</strong></summary>

![The same Fieldwork storefront on Android and iOS](docs/assets/examples/shop-native.png)

</details>

<details>
<summary><strong>Compare shared controls on mobile and semantic HTML</strong></summary>

![Domposable shared components on mobile and semantic HTML](docs/assets/examples/components.png)

![The same delivery preferences feature on Android and semantic HTML](docs/assets/examples/selection-controls.png)

![Material selection controls on Android and semantic HTML](docs/assets/examples/material-selection.png)

See the [Material catalog](docs/material-catalog.md) for standard and expressive variants, theme configuration and per-component overrides.

![App-owned components and modifier decoration on Android and semantic HTML](docs/assets/examples/custom-extensions.png)

The [extension example](docs/custom-components.md) combines a custom label, native drawing and HTML/CSS decoration while keeping counter and input state in shared code.

</details>

### A modular app for feature teams

The [modular shopping example](docs/modular-demo.md) separates catalog and checkout into **API and implementation modules**. Metro injects entry-owned ViewModels, a composition local supplies typed navigation, and optional KSP generates feature entries. The [screen guide](docs/screens.md) also shows manual registration and direct Navigation 3 integration.

## Modules

Use the pieces your application needs. All artifacts use `io.github.samuolis.domposable:<artifact>:<released-version>`.

### Components and design

| Artifact | Purpose |
| --- | --- |
| `domposable-foundation` | Portable values and theme tokens |
| `domposable-ui` | Shared components, platform implementations and ordered modifiers |
| `domposable-design-material` | Compatibility alias for `domposable-ui` |
| `domposable-adaptive` | Content-sized breakpoints, preferences and pane recipes |
| `domposable-rive` | Optional native and HTML Rive animation component |

### Optional screen integration

| Artifact | Purpose |
| --- | --- |
| `domposable-screens` | Typed registration and entry-owned resources/saveables |
| `domposable-navigation3` | Navigation 3 hosts and HTML/Wasm browser history |
| `domposable-lifecycle-viewmodel` | AndroidX entry ownership and optional state/action helpers |
| `domposable-ksp` | Generated typed entries and feature entry lists |

### Optional build tooling

| Artifact | Purpose |
| --- | --- |
| `domposable-export-gradle` | Public HTML/CSS snapshots from Kotlin Gradle and a route list (0.22.0+) |

## Documentation

| I want to… | Read |
| --- | --- |
| Install Domposable and set up platform hosts | [Getting started](docs/getting-started.md) |
| Understand components, props and platform implementations | [How the API works](docs/how-it-works.md) |
| Use shared controls with examples | [Components](docs/components.md) |
| Configure Material 3 and expressive components | [Material catalog](docs/material-catalog.md) |
| Adapt a feature to its available space | [Adaptive layouts](docs/adaptive.md) |
| Build or customize a design system | [Design systems](docs/design-systems.md) |
| Add screens, Navigation 3 or generated entries | [Screens and navigation](docs/screens.md) |
| Export marketing and public event pages as HTML | [Public-page export](docs/page-export.md) |
| Integrate Koin, Metro or Kobweb | [Integrations](docs/integrations.md) |
| Follow the API/implementation module example | [Modular app walkthrough](docs/modular-demo.md) |
| Check supported versions and limitations | [Compatibility](docs/compatibility.md) |
| Compare Wasm input and accessibility | [Shared input lab and tested boundaries](docs/wasm.md) |
| Browse generated declarations | [API reference](https://samuolis.github.io/domposable/api/) |

## Contributing

Bug reports and focused contributions are welcome. Start with [CONTRIBUTING.md](CONTRIBUTING.md) for local setup, validation and maintainer workflows, or [open an issue](https://github.com/samuolis/domposable/issues).

PR checks cover ktlint, detekt, Android lint, JVM/Android [coverage floors](docs/coverage.md), required [binary API checks](docs/binary-compatibility.md), packaged consumers, and functional and screenshot tests for Android, desktop, HTML and Wasm. iOS has compilation, ABI and packaged-consumer checks. Simulator runtime checks are not automatic release gates. CI keeps reports and captures in GitHub Actions artifacts. API baseline changes need compatibility, migration and version-impact notes.

## License

[Apache License 2.0](LICENSE). Copyright 2026 Samuolis.
