# Architecture

How the Undercroft mobile client is put together, and why. [CLAUDE.md](../CLAUDE.md) has
the hard rules and conventions, and [ROADMAP.md](ROADMAP.md) has the order of work.
[HANDOFF.md](HANDOFF.md) is the brief this was planned from.

## Decisions

The maintainer made these on 2026-12-17 and 2026-12-18. They set everything below.

| # | Question | Decision |
| --- | --- | --- |
| 1 | Who is it for, and how does it authenticate? | **The maintainer and invited testers only.** Each tester gets their own API key from the maintainer and pastes it into Settings. It is kept in the Android Keystore or the iOS Keychain, and never compiled in. No public release is planned (see [Not planned](#not-planned)). |
| 2 | How does the app get the API client? | **The API repo's Kotlin SDK, with iOS targets added there (API‑A), built from a pinned git submodule with a Gradle composite build.** Publishing to a Maven repository can come later. |
| 3 | Platforms | **Android and iOS.** Shared code stays in `commonMain`, so desktop stays cheap to add, but it is not planned. |
| 4 | Map | **MapLibre for Compose, in Phase 6**, with **OpenFreeMap** tiles (keyless; the OpenFreeMap, OpenMapTiles and OpenStreetMap attribution is shown on the map). |
| 5 | Sharing | **Share as text, no deep links.** Save the report (`POST /v1/reports`) and share the `rpt_` id with the postcode and UPRN. Another app user opens it with "Open saved report". |
| 6 | History and offline | **Pointer-only history.** No report bodies on the device, so no offline viewing. |
| 7 | API licence decisions (DATA-LICENCES.md "Before launch") | Not needed for a tester-only app. Any public release would need them first. |
| 8 | Identity | Repo `charles-niekirk/undercroft-mobile`. App id and bundle id **`live.undercroft.app`**. Kotlin packages under `live.undercroft`. |
| — | DI and navigation | **Metro** and **Navigation 3** (the maintainer's choice). |
| — | Top-level navigation | **A tab bar, native on iOS** (SwiftUI `TabView`, so it gets Liquid Glass), Material 3 `NavigationBar` on Android. |

## Modules

```
undercroft-mobile/
├── sdk/undercroft/            git submodule → charles-niekirk/undercroft at a pinned commit.
│                              Only sdks/kotlin is built (includeBuild). Never edited here.
├── core/                      KMP library (android, iosArm64, iosSimulatorArm64). No Compose.
├── designsystem/              KMP + Compose: theme, severity visuals, card components.
├── composeApp/                KMP + Compose: screens, ViewModels, Nav3, Metro graph.
│                              Builds the iOS framework `ComposeApp`.
├── androidApp/                com.android.application `live.undercroft.app`.
├── iosApp/                    Xcode project: SwiftUI shell with a native TabView.
├── fixtures/                  JSON and SSE fixtures with fictional values, for tests.
└── gradle/libs.versions.toml  Every version, pinned.
```

- **Why AGP 9 needs `androidApp`.** With AGP 9, `com.android.application` can't share a
  module with the Kotlin Multiplatform plugin, and `androidTarget` is deprecated. The
  shared modules use `com.android.kotlin.multiplatform.library`, and the app is its own
  module.
- **Why `core` and `designsystem` are separate.** Parallel PRs in Phase 1 touch different
  modules. `core` also stays free of Compose, so its tests are fast and run on every
  target.

### The SDK as a composite build

`settings.gradle.kts` calls `includeBuild("sdk/undercroft/sdks/kotlin")`. The SDK's
coordinates (`undercroft:undercroft-client`) are substituted by the included build, so
`core` declares `implementation("undercroft:undercroft-client")` (or a catalog alias) and
Gradle builds it from source. The SDK generates its models from
`sdk/undercroft/openapi.json` at build time, so the pinned commit fixes both the client
and the contract.

- **Kotlin alignment.** The SDK and this build both apply the Kotlin plugin. They must be
  the same version (2.5.0 today), or Gradle loads two copies of the plugin. Bump Kotlin
  in the API repo first, then move the submodule. `settings.gradle.kts` enforces it: the
  build stops if the catalog's `kotlin`, `ktor`, `kotlinx-serialization`,
  `kotlinx-coroutines` or `kotlinx-datetime` differs from the SDK's catalog.
- **Android consumes the SDK's `jvm()` variant** (and so its OkHttp engine). 0.4
  confirmed this resolves for `core`, an Android KMP library; iOS gets the SDK's
  `iosArm64` and `iosSimulatorArm64` klibs, with the Darwin engine.
- **`core` keeps the SDK as `implementation`.** Its models reach `composeApp` only through
  what `core` exposes; a module that needs them directly adds the dependency itself.
  `designsystem` does (1.2): its components take the SDK's models (`CatchCard`, `Summary`,
  `Jurisdiction`, `Attribution`, …), so it declares `api(libs.undercroft.client)`, and
  `composeApp` gets the models through it.
- **The SDK's warnings** (deprecated `kotlinx.datetime.Instant` in its generated models)
  show in our build output but don't fail it: `allWarningsAsErrors` covers our
  subprojects, not the included build.
- **CI** checks out with `submodules: true`. On Linux, Kotlin cross-compiles the iOS
  klibs (the SDK's and ours) but disables linking and the simulator tests, which run on
  macOS only.
- **Moving the pin** is its own PR (`build(sdk): bump to <sha>`), which states which API
  changes it brings in.

## Navigation

Three top-level tabs:

| Tab | Contents | Arrives in |
| --- | --- | --- |
| **Search** | Postcode entry and recent searches → address picker → report → card detail | 0.2 (placeholder), 1.4, 2.x, 3.x |
| **Saved** | History of saved reports, "Open saved report" | 4.2, 4.3 |
| **Settings** | API key, base URL, data sources, About | 0.2 (placeholder), 1.1, 5.1 |

- **iOS.** A SwiftUI shell owns a native `TabView`. On iOS 26 and later, built with
  Xcode 26 or later, it gets the Liquid Glass tab bar. Each tab hosts its own
  `ComposeUIViewController`, exported from `composeApp`'s iosMain as
  `IosEntryPoint.shared.searchTabViewController()` and the others. All of them share one
  Metro graph, created once per process on first use.
- **Android.** The same per-tab Compose roots sit in a Compose `Scaffold` with a
  Material 3 `NavigationBar`.
- **Back stacks.** Each tab has its own Navigation 3 back stack of `@Serializable`
  `NavKey`s. iOS state saving needs a `SavedStateConfiguration` with the keys registered
  polymorphically, so each tab keeps a small key registry.
- **Nav keys carry only** a postcode, a UPRN or a saved-report id. Never address text or
  report data (rule 8).
- **Switching tabs from code.** A shared `TabRouter` (a `StateFlow<AppTab>` in the graph)
  handles jumps such as a 401 sending the user to Settings. The Android scaffold collects
  it. Swift can't collect a `StateFlow`, so iosMain adds `TabRouter.current` and
  `TabRouter.observe { }` (returns a subscription to cancel), and the shell's
  `TabSelection` mirrors it both ways. The enum is `AppTab`, not `Tab`, so it doesn't
  clash with SwiftUI's `Tab`.
- **ViewModels** are scoped to their nav entry with the lifecycle ViewModel nav-entry
  decorator, so popping the report screen clears its ViewModel and cancels its stream.
  Android's scaffold takes a hidden tab out of the composition, which the decorator would
  count as popping every entry. So (from 1.4) a tab's back stack and decorated entries live
  in a state holder (`rememberSearchTabState()`, via `rememberDecoratedNavEntries`) that the
  scaffold remembers above the tabs. Switching tabs then keeps a report streaming.
  0.2 confirmed it is multiplatform:
  `org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-navigation3` 2.11.0 publishes
  `iosArm64` and `iosSimulatorArm64`. The first PR with a ViewModel adds it, and passes
  `rememberViewModelStoreNavEntryDecorator()` after the saveable-state decorator in each
  tab's `NavDisplay`.
- **Nav3 artifacts.** JetBrains publishes only `navigation3-ui`. It brings Google's
  multiplatform `androidx.navigation3:navigation3-runtime` 1.2.0, which has
  `rememberNavBackStack(SavedStateConfiguration, …)` for iOS.
- **iOS deployment target: iOS 18.5** (set in 0.2). 18 gives SwiftUI's value-based `Tab`
  API. Compose 1.13's bundled ICU data is built for 18.5, so a lower target gets a linker
  warning. Liquid Glass shows on 26 and later, and older systems get the standard tab
  bar.
- **Android:** `minSdk` 26, `compileSdk` 37.2 (maplibre-compose needs API 37.2 to compile
  against, and Compose 1.13 needs 37.1), `targetSdk` 37.

## Dependency injection

Metro (compile-time). There is one `@DependencyGraph AppGraph`, created by
`androidApp`'s `Application` and by the iOS entry point, and shared by every tab.

- Bindings: the `ClientProvider`, repositories, `SecretStore`, DataStores, `Clock`,
  `TabRouter`.
- **ViewModels** are injected through Metro's ViewModel integration (metrox). 0.2
  confirmed `dev.zacsweers.metro:metrox-viewmodel` and `metrox-viewmodel-compose` 1.6.1
  publish `iosArm64` and `iosSimulatorArm64`, so no hand-written factory is needed. The
  first PR with a ViewModel adds `metrox-viewmodel-compose`: `AppGraph` extends
  `ViewModelGraph`, ViewModels use `@ViewModelKey` with `@ContributesIntoMap(AppScope::class)`,
  the tab roots provide `LocalMetroViewModelFactory`, and screens call `metroViewModel()`.
- **Creating the graph.** `composeApp` exposes `createAppGraph()`, so the app shells
  don't apply the Metro compiler plugin. 0.2's graph holds only `TabRouter`.
- **Kotlin coupling.** Metro is a compiler plugin. A Kotlin bump (made in step with the
  SDK) needs a Metro release that supports the new Kotlin.

## Data layer (`core`)

### Client

- **`ClientProvider`** holds one `UndercroftClient` per (base URL, key). It rebuilds the
  client when Settings change and closes the old one. It exposes `StateFlow<ClientState>`
  (`NoKey`, `Ready`).
- **Ktor plugins:** no `Logging` that could print headers, and no `HttpCache`. Report
  bodies must never be cached.
- **Calls go only through the SDK's hand-written API:** `streamReport`, `reports.*` with
  `bodyOrThrow()`, and `UndercroftException`. Never `reports.reportStream`.

### Report stream state

`ReportRepository.stream(postcode, uprn): Flow<ReportState>`

```
Streaming(cardsById: Map<String, CatchCard>)   // insertion-ordered; cards replace by id in place
   ├─ summary arrives  → Complete(summary, cards ordered by summary.cardIds)
   └─ anything else    → Failed(UiError)         // cards discarded
```

- **The implementation** is `StreamingReportRepository` (1.3). It takes a
  `ReportEventSource` (`client::streamReport`) or an `UndercroftClient`, and a `Clock`
  for `Retry-After` countdowns. Nothing is emitted before the first card, and the flow
  never throws for a failed report.
- **The summary is the report.** A card whose id is not in `card_ids` is shown while
  streaming but left out of `Complete`, so the cards and the counts agree. A `card_ids`
  entry with no card fails the report (`INCOMPLETE_REPORT`): a missing card is not a clear
  one.

- **What counts as failure.** Anything but a `summary` ends in `Failed`:
  `UndercroftException` (a refusal before the stream, or an `error` event),
  `IncompleteStreamException`, `SseLimitException`, `UnexpectedResponseException`, or the
  engine's I/O exception for a dropped connection. A partial set of cards is not a
  report, and a missing card is not a clear one.
- **While streaming,** the UI groups cards by category and marks the report "in
  progress". Ordering by `card_ids` (RED first) happens when the summary lands.
- **Cancellation.** Collection runs in the report ViewModel's scope. Leaving the screen
  cancels the request, and the server stops the report's work.

### Errors

`UiError` maps a problem `slug` to user-facing text and an action. Code branches on the
slug, never the title.

| Slug(s) | Shown as | Action |
| --- | --- | --- |
| `invalid-postcode`, `postcode-not-found`, `unsupported-territory`, `invalid-uprn` | A message on the postcode field | Edit |
| `unauthorized` | "Your API key was refused" | Go to Settings |
| `rate-limited`, `overloaded`, `not-ready`, `geocoder-unavailable`, `report-expiring`, `saved-report-limit` | A message with a countdown from `retryAfterSeconds` | Retry, enabled when the countdown ends |
| `saved-report-not-found` | "This saved report has expired, or never existed" | — |
| `timeout`, `internal`, others, network errors | A generic failure | Retry |

There are no automatic retry loops.

In `core` (1.3), the rows are `UiError.InvalidQuery`, `KeyRefused`, `TryLater` (with
`retryAfter`, and `retryAt` from the injected `Clock`), `SavedReportNotFound` and
`Generic`, each with its `action`. 1.4 adds `NoKey` (no key saved, so no request was
made; action Go to Settings), from `ClientReportEventSource`. `Throwable.toUiError(clock)` builds them. A 401 with
no problem body is `KeyRefused`; any other refusal with no problem body, a non-SSE
answer, or a body that doesn't decode is `Generic(UNEXPECTED_RESPONSE)`. They hold no
text: the screens pick their strings.

### Secrets and settings

- **`SecretStore` (expect/actual)** holds only the API key.
  - **Android:** an AES-256-GCM key in Android Keystore (no user authentication) encrypts
    the API key, and the ciphertext and IV go in a DataStore file. `androidx.security-crypto`
    is deprecated and not used.
  - **iOS:** Keychain, `kSecClassGenericPassword`,
    `kSecAttrAccessibleWhenUnlockedThisDeviceOnly`.
  - KSafe is the fallback if the hand-written version proves troublesome.
- **Android backup** excludes the secret store and the history file
  (`dataExtractionRules` and `fullBackupContent`). A restored ciphertext could not be
  decrypted anyway.
- **Key format** is checked as `uc_live_<12 hex>_<64 hex>` before saving. "Check key"
  calls `GET /v1/sources`, which needs a key.
- **Settings DataStore:** the base URL. The default is `https://api.undercroft.live`.
  Plain HTTP is allowed only to `localhost` and `10.0.2.2`, and only in debug builds
  (Android network security config, iOS ATS exception in the Debug configuration).
- **Debug prefill.** Debug builds may prefill the key from `local.properties`
  (`undercroft.apiKey`) through a generated debug-only source set. Release builds never
  read it.

### History and retention

There is one DataStore file of `HistoryEntry`:

```kotlin
data class HistoryEntry(
    val postcode: String,
    val uprn: String?,              // a string, never Long
    val label: String,              // postcode + UPRN, or a name the user typed; never EPC address text
    val savedReportId: String?,     // rpt_…
    val expiresAt: Instant?,        // from the saved report
    val lastViewedAt: Instant,
)
```

- Saved entries are dropped at `expiresAt`. Unsaved entries are dropped 30 days after
  `lastViewedAt`. There are at most 50 entries, the oldest dropped first.
- Entries are purged on app start and on every read, against an injected `Clock`.
- Opening an entry refetches: a saved id → `GET /v1/reports/{id}`; otherwise a fresh
  stream.

## UI (`designsystem`, `composeApp`)

### Severity

| Severity | Label | Icon | Colour |
| --- | --- | --- | --- |
| `RED` | Serious | filled warning | red |
| `AMBER` | Worth checking | outlined warning | amber |
| `INFO` | For information | info | neutral blue |
| `CLEAR` | Nothing recorded | outlined circle (never a tick) | neutral grey, never green |
| `UNAVAILABLE` | Not checked | dashed circle | muted, plus the reason |
| `UNRECOGNISED` | Unrecognised result | question mark | neutral |

1.2 settled the wording above; it lives in `designsystem`'s `strings.xml`, with the
unavailable reasons, precision note headings and banner headings. The rules are fixed:
never colour alone, never a tick, no "safe" or "no risk".

### Report screen

- Header: the postcode (and building, if one was chosen in this session), the precision
  statement, and `precision_note` when present.
- The jurisdiction banner, then summary counts (red, amber, info, clear, and unavailable
  apart).
- Cards, each with its severity, title, summary and caveats.
- Attributions as a footer on the same screen.
- **The Ofcom logo** is fetched with Ktor from the attribution's URL and drawn with
  `decodeToImageBitmap`. If the fetch fails, the attribution text is shown instead.
  Coil isn't used: it needs a newer compileSdk, and one image doesn't justify it.

### Card detail

Card detail shows caveats, then provenance:

- match type in words, distance, source, dataset with a link, licence;
- retrieved at and data as of;
- cached, and stale (prominent).

Phase 3 adds per-card-id renderers for `details`, with a generic key/value renderer as
the fallback for unknown ids or shapes. From Phase 6 it shows the card's `geometry` on a
map.

### Strings and accessibility

All user-facing strings are Compose resources from 1.2 onwards, so the app can be
localised. Each module keeps its own `composeResources/values/strings.xml`
(`designsystem`'s generated `Res` is internal to it). Text the API sends (titles,
summaries, caveats, banners, precision notes, attributions) is shown as it comes. 5.2 audits semantics, font scaling, contrast and touch targets.

## Map (Phase 6)

- **Library: maplibre-compose 0.21.0**, which is pre-1.0. It renders with MapLibre Native.
  6.1 chose it over 0.22.0 on 2026-12-19, after checking Maven Central and both releases'
  notes on GitHub:
  - **0.22.0** (released 2026-12-17) replaced MapLibre Native on every platform with
    mln-rs, an experimental Rust engine of about 300k new lines. Its notes say bugs are
    likely and ask apps to test before shipping. It was two days old, and it is the only
    release that requires Kotlin 2.5.0.
  - **0.21.0** (2026-12-03) is built with Kotlin 2.4.21 and Compose Multiplatform 1.13.0.
    Kotlin 2.5.0 reads its JVM classes and iOS klibs: `composeApp` compiles and links for
    Android and `iosSimulatorArm64` with `allWarningsAsErrors`. Its engine is the
    long-standing C++ one.
  - Both need Android `compileSdk` 37.2, so 6.1 raised it from 37.1.
  - Moving to 0.22.x later means:
    - dropping the Android runtime artifact and the iOS linker flags;
    - renamed packages, and camera padding renamed to `focus`;
    - testing the new renderer on both platforms.
- **Setup.** `composeApp` depends on `org.maplibre.compose:maplibre-compose`.
  - **Android:** `androidApp` adds `maplibre-compose-runtime-opengl-android` (MapLibre
    Native for OpenGL ES) as `runtimeOnly`. OpenGL ES runs on every device and emulator;
    the Vulkan runtime would drop devices without a Vulkan driver.
  - **iOS:** it renders with Metal and needs no runtime artifact. `ComposeApp` is a static
    framework, so the app links MapLibre's system libraries: `OTHER_LDFLAGS` is set in
    `iosApp/Configuration/Config.xcconfig`. The library has no `iosX64`, which matches our
    targets.
- **Tiles:** OpenFreeMap's styles: `positron` in the light theme and `dark` in the dark
  theme. Both are muted, so the severity colours stand out. No key is needed.
  - These requests are the one network call besides Undercroft and the Ofcom logo (hard
    rule 1).
  - **The attribution is always visible.** It sits in a strip under the map, outside the
    map's own overlay, so nothing collapses it: the style's own attribution once it has
    loaded, and OpenFreeMap's wording until then.
- **The report map** (`composeApp` `live.undercroft.app.map`) shows the report's
  `coordinates.wgs84` and each card's `geometry` (GeoJSON, WGS84).
  - **The point** is a Compose marker placed at the position. Its label states the
    precision: "This postcode's centre" (the API's wording), "The chosen building", or a
    generic label for an unrecognised precision.
  - **Shapes are styled by severity, never by colour alone.** `ShapeStyle` gives each drawn
    severity its own fill pattern (`fill-pattern` tiles), outline dash and line width, and
    an icon badge (the designsystem's severity icon) on each shape. A legend under the map
    pairs each pattern with the severity's icon, label and count.
  - **What isn't drawn:** UNAVAILABLE ("not checked") never is. UNRECOGNISED gets its own
    style, never CLEAR's. A card whose geometry isn't valid WGS84 GeoJSON is left off.
  - **`CardShapes`** parses the geometry and finds each shape's bounds and icon point. It
    is pure Kotlin and tested in `commonTest`.
  - **Static map.** The map doesn't pan or zoom (`MapInteractions.None`), because it sits
    in the scrolling report. The camera fits the point and every shape.
  - **Screenshots.** MapLibre doesn't run under Robolectric or in previews. Under
    `LocalInspectionMode` the map draws a still placeholder with the point marker, so the
    screenshot tests cover the marker, the attribution and the legend, but not the
    rendered tiles.
- **The detail map (6.2)** reuses `CardShapes`, `ShapeStyle` and the map setup for one card.

## Testing

| Layer | How |
| --- | --- |
| `core` | `commonTest` on every target with Ktor `MockEngine`, `fixtures/`, Turbine and an injected `Clock`. |
| `designsystem` | Roborazzi screenshot tests on the Android host (Robolectric, native graphics, SDK 36 pinned), in light and dark, from the fixtures; goldens in `designsystem/screenshots/`. `verifyRoborazziAndroidHostTest` checks them and `recordRoborazziAndroidHostTest` rewrites them. iOS screenshot testing is experimental in Roborazzi and isn't used. Logic tests (severity mapping, caveats, the logo loader) run in `commonTest`. |
| `composeApp` | ViewModel tests in `commonTest`, plus screenshots of whole screens with fake repositories. |
| Platform code | `SecretStore` round-trip tests. The iOS Keychain may refuse access from the simulator test runner without entitlements; if so, test against a fake and record the gap in the PR. |
| End to end | By hand, against the live API with your own key, recorded in the PR's test plan. Never automated. |

Fixtures are fictional: `ZZ1 1ZZ`-style postcodes and 9-prefixed UPRNs.
[fixtures/README.md](../fixtures/README.md) lists them. SSE fixtures are plain text files
replayed through `MockEngine` with `Content-Type: text/event-stream`.

- **Reading them on every target.** `core`'s `generateFixtureSources` task embeds
  `fixtures/` in `commonTest` as Kotlin strings (`FixtureFiles`), so the same tests run on
  the Android host and the iOS simulator with no file access. The kit lives in `core`'s
  `commonTest`, so only `core`'s tests see it; `composeApp`'s tests use fake repositories.
- **`FixtureApi`** (`core` `commonTest`, `live.undercroft.core.testing`) is a fake API: a
  `MockEngine` that serves the fixtures by method, path and query, answers `unauthorized`
  without `Fixtures.API_KEY` and `route-not-found` for anything else, and records requests.
  Tests add or override routes (`stream(…, Fixtures.Streams.CUT_OFF)`,
  `problem(…, "rate-limited", retryAfterSeconds = 30)`) and call `client()`.
- **`FixtureDecodeTest`** decodes every fixture through the SDK and checks it keeps the
  API's contract (summary counts, card order, CLEAR caveat, reasons only on UNAVAILABLE).
  A new fixture fails it until it has a case there.

## Versions

Verified on the web on 2026-12-17, and again by 0.2 on 2026-12-18 against Maven Central,
Google Maven, the Gradle plugin portal, GitHub releases and the Kotlin docs
(`docs/v.list` gives Kotlin 2.5.0's tested range: Gradle 8.14–9.8.1, AGP 8.8.2–9.4.1,
Xcode 27). Newer releases are noted where we don't take them.

| Piece | Version | Notes |
| --- | --- | --- |
| Kotlin | 2.5.0 | Latest stable. Equals the SDK's pin. |
| Ktor | 3.6.2 | The SDK's pin (from 0.4). 3.6.3 is out; bump it with the SDK. |
| kotlinx.serialization / coroutines / datetime | 1.13.0 / 1.11.0 / 0.8.0 | The SDK's pins. 0.2 uses serialization and coroutines; both resolve to these. coroutines 1.12.0-rc01 and datetime 0.9.0 are out. |
| Compose Multiplatform | 1.13.0 | Compiler plugin `org.jetbrains.kotlin.plugin.compose` 2.5.0. Libraries by coordinate (`org.jetbrains.compose.runtime:runtime` etc.), Material 3 is `org.jetbrains.compose.material3:material3` 1.13.0. 1.14.0-alpha01 is out. |
| Android Gradle Plugin | 9.4.1 | The newest AGP that Kotlin 2.5.0 is tested with. AGP 9.5.3 exists but is untested with it. |
| Gradle | 9.8.1 | The newest Gradle that Kotlin 2.5.0 is tested with (9.9.4 exists). The wrapper pins the distribution's SHA-256. |
| compileSdk / targetSdk / minSdk | 37.2 / 37 / 26 | **Changed in 0.2:** Compose 1.13's AARs require compileSdk 37.1. **Changed in 6.1:** maplibre-compose requires 37.2 (`minorApiLevel = 2`); AGP 9.4.1 accepts it and installs the platform. minSdk 26 is above Compose's floor of 24 and maplibre-compose's of 24. |
| androidx.activity | 1.13.0 | `activity-compose`, for `androidApp`. |
| Navigation 3 (multiplatform) | `org.jetbrains.androidx.navigation3:navigation3-ui` 1.2.0 | Brings `androidx.navigation3:navigation3-runtime` 1.2.0. 1.3.0-alpha01 is out. |
| Lifecycle (multiplatform) | `org.jetbrains.androidx.lifecycle` 2.11.0 | `runtime-compose` from 0.2. `viewmodel-compose` and `viewmodel-navigation3` (the nav3 ViewModel decorator, published for iOS) arrive with the first ViewModel. |
| Metro | 1.6.1 | Supports Kotlin 2.5.0 and iOS. `metrox-viewmodel(-compose)` 1.6.1 is multiplatform. |
| DataStore | 1.3.0 | `datastore-preferences-core`, multiplatform. Added in 1.1. 1.4.0-alpha01 is out. |
| Roborazzi / Robolectric | 1.82.0 / 4.18.1 | Android host only. Added in 1.2. The tests pin Robolectric's SDK to 36, so goldens don't move with its default. |
| ktlint / ktlint-gradle / compose-rules | 2.0.0 / 15.0.1 / 0.7.0 | **Coordinates changed:** ktlint 2 is `io.github.ktlint.core` (Pinterest no longer maintains it); compose-rules is `io.nlopez.compose.rules:ktlint`, and 0.7.0 is the first release for ktlint 2. Both target Java 17 bytecode. detekt 2 is still alpha. |
| Turbine | 1.2.1 | Added with the first Flow test. |
| maplibre-compose | 0.21.0 | Chosen in 6.1 (see Map). MapLibre Native, built on Kotlin 2.4.21; with the OpenGL ES Android runtime. 0.22.0 is out, with an experimental Rust renderer. |
| Xcode | 27 | Kotlin 2.5.0's tested Xcode. GitHub's `macos-latest` ships 26.x, so `ios.yml` pins the `xcode-27` runner and fails if the Xcode major version isn't 27. |

### Lint and warnings

- The root build applies ktlint-gradle to every subproject, with ktlint 2.0.0 and the
  compose-rules ruleset. `check` (and so `build`) runs `ktlintCheck`.
- `.editorconfig` sets `ktlint_official`, 120 columns, and lets `@Composable` functions be
  PascalCase. `chain-method-continuation` is off for `*.kts` only, so catalog lookups
  like `libs.versions.android.minSdk.get().toInt()` stay on one line.
- `allWarningsAsErrors` is set on every Kotlin compilation in our subprojects. The SDK
  is an included build, not a subproject, so its generated code is exempt.

## Work in the API repo

This repo never edits the API repo. What the client needs from it is done there, under
its own CLAUDE.md, and this repo then pins the result.

- **API‑A: Kotlin SDK iOS targets** (needed before 0.4). Add `iosArm64()` and
  `iosSimulatorArm64()` (no `iosX64`) and `ktor-client-darwin` in `iosMain`, with a macOS
  CI job running `iosSimulatorArm64Test`. Check that an Android KMP consumer resolves the
  `jvm()` variant. Update the README's "Targets".

## Not planned

- **A public release.** A key shipped in an app is public, and one key's rate limit
  would be shared by every install. A public app would first need, in the API repo:
  - per-install keys issued behind Play Integrity and App Attest, with per-install limits,
    or a backend-for-frontend that holds the key;
  - the eight owner decisions in the API's DATA-LICENCES.md "Before launch";
  - a privacy notice for EPC personal data.
- **Deep links** (App Links, Universal Links). They need `.well-known` files served from
  a domain, which is a deploy change in the API repo.
- **Offline report viewing.** It conflicts with the retention rules.
- **Desktop and web targets.**
