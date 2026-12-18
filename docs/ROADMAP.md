# Roadmap

Undercroft mobile is built in 8 phases (0–7) of small PRs. Each entry below is one PR,
with its ID, title, suggested branch name, dependencies, model, scope and a "Done when".
See [CLAUDE.md](../CLAUDE.md) for how a PR is built and how the orchestrator runs this
file, and [ARCHITECTURE.md](ARCHITECTURE.md) for the design.

**How to read this file**

- **Depends on** lists the PRs that must be merged before the session starts. Everything
  else can run at the same time.
- **∥** marks a PR that can run in parallel with its siblings once its dependencies have
  merged. [Waves](#waves) lists them.
- Each PR runs in its own Claude Code session or subagent, in its own worktree, using the
  session prompt in [CLAUDE.md](../CLAUDE.md#per-pr-session-prompt).
- **Model** is the model the orchestrator starts the PR's session with. Opus 5.5
  (`claude-opus-5-5`) is for design-heavy or subtle work. Sonnet 5.5
  (`claude-sonnet-5-5`) is for well-specified or repetitive work.
- **🔑** marks a PR that needs something from the maintainer first. The entry says what.
- **API‑** marks work in the API repo (`charles-niekirk/undercroft`), done there under
  its own CLAUDE.md. It is listed here only because this repo waits for it.
- Tick the checkbox in the PR itself, as its own commit (`docs(roadmap): tick <ID>`).
- Branch names follow `<type>/<pr-id>-<slug>`; the slug shown is a suggestion.

---

## Waves

What can run at once. Each wave starts when everything it depends on has merged.

| Wave | PRs |
| --- | --- |
| 1 | API‑A (API repo) ∥ 0.2 |
| 2 | 0.3 ∥ 0.4 |
| 3 | 1.1 ∥ 1.2 ∥ 1.3 |
| 4 | 1.4 |
| 5 | 2.1 ∥ 3.1 ∥ 4.1 ∥ 4.2 ∥ 5.1 ∥ 6.1 |
| 6 | 2.2 ∥ 3.2 ∥ 3.3 ∥ 3.4 ∥ 4.3 ∥ 6.2 |
| 7 | 5.2 ∥ 7.3 |
| 8 | 7.1 ∥ 7.2 (🔑 first) |

---

## Prerequisite in the API repo

- [x] **API‑A Kotlin SDK iOS targets** — in `charles-niekirk/undercroft`, branch
  `feat/sdk-ios-targets` (that PR adds itself to the API repo's roadmap)
  - Depends on: nothing
  - Model: **Sonnet 5.5** (a build-file change and one CI job)
  - `sdks/kotlin`:
    - add `iosArm64()` and `iosSimulatorArm64()` (no `iosX64`; Kotlin 2.5.0 no longer
      supports Intel Mac hosts);
    - `ktor-client-darwin` in `iosMain`.
  - A macOS CI job runs `./gradlew iosSimulatorArm64Test` for the SDK.
  - Check that an Android KMP library consumer resolves the SDK's `jvm()` variant. Add
    an Android target only if it doesn't.
  - Update the README's "Targets" section. Kotlin and Ktor stay on their pins.
  - Done when: the SDK's tests pass on JVM and the iOS simulator, and the PR is merged.
    Tick this box in this repo in 0.4.

## Phase 0 — Foundation

- [x] **0.1 Create repo and planning docs** — `chore/0.1-create-repo`
  - Public repo `charles-niekirk/undercroft-mobile` with README, LICENSE-MIT,
    LICENSE-APACHE and `.gitignore`.
  - `CLAUDE.md`, `docs/ROADMAP.md` (this file) and `docs/ARCHITECTURE.md`, plus
    `docs/HANDOFF.md` from the API repo.
- [x] **0.2 Project skeleton and tab shell** — `chore/0.2-skeleton`
  - Depends on: 0.1
  - Model: **Opus 5.5** (the AGP 9 module split, the SwiftUI ↔ Compose tab shell, and Metro
    and Nav3 wiring set patterns every later PR copies)
  - Gradle wrapper 9.8.1 and `gradle/libs.versions.toml`. Re-check the versions in
    ARCHITECTURE.md, and record any change there.
  - Modules `core`, `designsystem` and `composeApp` (on
    `com.android.kotlin.multiplatform.library`), and `androidApp`
    (`com.android.application`).
  - Targets: Android, `iosArm64`, `iosSimulatorArm64`.
  - `iosApp` Xcode project building the `ComposeApp` framework.
  - App id and bundle id `live.undercroft.app`. iOS deployment target chosen (iOS 17 or
    later) and recorded.
  - Tab shell:
    - iOS: a SwiftUI `TabView` hosting one `ComposeUIViewController` per tab.
    - Android: a `Scaffold` with a Material 3 `NavigationBar`.
    - Search and Settings tabs are placeholders.
  - An empty Metro `AppGraph`, a Nav3 back stack and key registry per tab, and the
    `TabRouter`.
  - Lint: ktlint 2 with compose-rules (or record why not), `.editorconfig`,
    `allWarningsAsErrors` for our modules.
  - Confirm whether metrox ViewModel and the lifecycle nav3 ViewModel decorator have
    multiplatform artifacts, and record the answer in ARCHITECTURE.md.
  - Update CLAUDE.md "Commands" with the real task names.
  - Done when: `./gradlew build` and lint pass, and the Android debug app and iOS simulator
    app both launch showing two tabs. On iOS the tab bar is the native `TabView`.
- [x] **0.3 CI** ∥ — `ci/0.3-ci`
  - Depends on: 0.2
  - Model: **Sonnet 5.5** (standard workflow wiring)
  - GitHub Actions:
    - **Linux (the PR gate, `ci.yml`):** `./gradlew build` (compile, lint, Android host and
      common tests). Roborazzi verify joins it in 1.2, which adds the task.
    - **macOS (`ios.yml`), not a PR gate:** the `xcode-27` runner (pinned, with a guard on
      the Xcode major version), `iosSimulatorArm64Test`, and `xcodebuild` of the simulator
      app without signing. Runs on pushes to main, nightly and on demand. **Owner decision,
      2026-12-18:** GitHub's macOS arm64 hosted runners are not being assigned to this
      owner's repositories, so a required macOS job would block every PR. Each PR's test
      plan records a local `./gradlew iosSimulatorArm64Test` instead (and the `xcodebuild`
      simulator build when `iosApp` changes).
  - Checkout with `submodules: true` from the start. Gradle caching
    (`gradle/actions/setup-gradle`).
  - Dependabot for gradle, github-actions and gitsubmodule.
  - A PR template matching the body in CLAUDE.md (with its Rules checklist). Issue
    templates: bug, and rule breach (a card shown in a way that breaks a hard rule).
  - Done when: the Linux job is green on the PR. The macOS workflow is triggered once from
    the branch; it isn't required to pass.
- [ ] **0.4 SDK wiring and fixtures** ∥ — `build/0.4-sdk`
  - Depends on: 0.2, API‑A
  - Model: **Opus 5.5** (a composite build across repos, and fixtures every later test uses)
  - Submodule `sdk/undercroft` pinned to API‑A's merge commit on the API repo's `main`.
  - `includeBuild("sdk/undercroft/sdks/kotlin")`. `core` depends on
    `undercroft:undercroft-client`.
  - `fixtures/`, hand-written from `openapi.json` with fictional values (`ZZ1 1ZZ`,
    `900000000001`):
    - Reports for England, Wales, Scotland and NI, at both precisions, with a
      `precision_note`, a stale card, each severity and each unavailable reason.
    - Address lists (EPC and ONSUD entries, a source that didn't answer, the
      `address_notice`), sources, and a saved report.
    - A problem body for each slug.
    - SSE streams: complete, keep-alives, duplicate id, `error` event, cut off
      mid-stream, an unknown enum value, an unknown event name.
  - A `MockEngine` test kit in `core`'s `commonTest`, which serves fixtures by route.
  - Tick API‑A in this file.
  - Done when: a decode smoke test over every fixture passes on Android host and iOS
    simulator, and CI is green.

## Phase 1 — Core flow

- [ ] **1.1 Settings and secure key storage** — `feat/1.1-settings`
  - Depends on: 0.4
  - Model: **Opus 5.5** (security-sensitive platform code)
  - `SecretStore` expect/actual:
    - Android: Keystore AES-GCM, with the ciphertext in DataStore.
    - iOS: Keychain, `WhenUnlockedThisDeviceOnly`.
  - Android backup rules exclude it.
  - Settings DataStore with the base URL. Cleartext only to localhost and `10.0.2.2` in
    debug builds (network security config, ATS exception in Debug).
  - Settings tab:
    - key entry, masked, with the format check;
    - "Check key" (`GET /v1/sources`);
    - "Remove key";
    - base URL.
  - `ClientProvider`: rebuilds and closes `UndercroftClient` on change.
  - Debug-only prefill from `local.properties`.
  - Done when tests cover:
    - the store round-trip (or a recorded Keychain gap);
    - format validation;
    - client rebuild and close;
    - that no header reaches any logger;
    - the key surviving an app restart on both platforms (manual).
- [ ] **1.2 Design system** ∥ — `feat/1.2-design-system`
  - Depends on: 0.4
  - Model: **Opus 5.5** (the client's hard rules live in these components)
  - Theme, light and dark.
  - Severity tokens: label, icon and colour, per ARCHITECTURE.md (never a tick, never
    green for CLEAR). `UNRECOGNISED` is handled.
  - Components:
    - a card summary (severity, title, summary, caveats always visible, stale badge);
    - an unavailable card with its reason;
    - the precision statement and precision note;
    - the jurisdiction banner;
    - summary counts (unavailable apart);
    - the attribution block, with the Ofcom logo (Ktor fetch + `decodeToImageBitmap`,
      text fallback).
  - All strings in Compose resources.
  - Done when: Roborazzi screenshots cover each severity, each unavailable reason, stale,
    both precisions, each `PrecisionFallback`, each nation's banner and attributions (with
    and without the logo), in light and dark.
- [ ] **1.3 Report stream state** ∥ — `feat/1.3-report-state`
  - Depends on: 0.4
  - Model: **Opus 5.5** (stream semantics and cancellation are subtle)
  - `ReportRepository.stream(postcode, uprn): Flow<ReportState>`:
    - `Streaming`, `Complete` and `Failed`;
    - cards replace by id, and are ordered by `card_ids` when the summary arrives;
    - with no summary, cards are discarded.
  - `UiError` mapping per ARCHITECTURE.md, carrying `retryAfter`.
  - Done when: Turbine tests cover every SSE fixture, every pre-stream problem, a
    dropped connection, and cancellation cancelling the HTTP request (seen in
    `MockEngine`).
- [ ] **1.4 Postcode entry and report screen** — `feat/1.4-report-screen`
  - Depends on: 1.1, 1.2, 1.3
  - Model: **Opus 5.5** (the main user flow, integrating everything so far)
  - Search tab:
    - a postcode field (normalise, light format hint; the server decides validity);
    - "Get report" pushes `ReportKey(postcode)`.
  - Report screen:
    - streamed cards grouped by category, with "in progress" until the summary lands;
    - then ordered by `card_ids`;
    - summary counts, the precision statement, the jurisdiction banner and the
      attribution footer.
  - Error states with a Retry-After countdown. 401, or no key → `TabRouter` to Settings.
  - The ViewModel is scoped to its nav entry, so leaving cancels the stream.
  - Done when:
    - ViewModel tests pass;
    - screenshots of the streaming, complete, failed, rate-limited and no-key states pass;
    - a manual run against the live API works on both platforms (recorded in the PR,
      not automated).

## Phase 2 — Building precision

- [ ] **2.1 Address picker** — `feat/2.1-address-picker`
  - Depends on: 1.4
  - Model: **Sonnet 5.5** (one endpoint and a list, with the rules already in components)
  - `GET /v1/postcodes/{pc}/addresses`, after the postcode is entered. The list shows:
    - `address_notice` with the list;
    - the energy band;
    - `uprn_confidence` `LOWER` flagged;
    - ONSUD entries without text ("Building, UPRN 9000…");
    - sources that didn't answer, with their reason.
  - A "Use the postcode's centre" option. Choosing an address pushes
    `ReportKey(postcode, uprn)`.
  - Address lines are held in the ViewModel's memory only. Never in nav keys,
    `rememberSaveable`, `SavedStateHandle`, files or logs.
  - Done when: tests and screenshots pass, and a test asserts the nav keys'
    serialised form holds only the postcode and UPRN.
- [ ] **2.2 Building-precision report** — `feat/2.2-uprn-report`
  - Depends on: 2.1
  - Model: **Sonnet 5.5** (extends 1.4 with known fields)
  - The report runs with the UPRN.
  - The header shows the chosen building, from in-memory picker state only. After
    process death it falls back to "UPRN …".
  - `precision_note` reason and message shown verbatim. A "Change address" action.
  - Done when: screenshots cover `BUILDING_UPRN` and each `PrecisionFallback`.

## Phase 3 — Card detail

- [ ] **3.1 Card detail screen** ∥ — `feat/3.1-card-detail`
  - Depends on: 1.4 (can run alongside Phase 2)
  - Model: **Sonnet 5.5** (well-specified fields)
  - Tapping a card pushes `CardKey(cardId)`, reading the card from the report
    ViewModel's state, not the key. The screen shows:
    - caveats;
    - provenance: match type in words, distance, source, dataset (link), licence,
      retrieved at, data as of, cached, and stale (prominent);
    - the unavailable reason, explained.
  - A generic `details` renderer (nested key/value) as the fallback for every card.
  - Done when: screenshots cover each match type, stale, cached and each unavailable
    reason.
- [ ] **3.2 Details: crime and deprivation** ∥ — `feat/3.2-details-neighbourhood`
  - Depends on: 3.1
  - Model: **Sonnet 5.5** (rendering a known JSON shape)
  - Crime: 12-month total, categories, the month-by-month trend, and the "no further
    action" share.
  - Deprivation: decile within its own nation, never compared across nations.
  - Read the `details` shapes from the API's snapshots under `sdk/undercroft`, and add
    fixtures for them.
  - Done when: fixture-driven screenshots pass, and an unknown shape falls back to the
    generic renderer.
- [ ] **3.3 Details: price history and energy** ∥ — `feat/3.3-details-property`
  - Depends on: 3.1
  - Model: **Sonnet 5.5** (rendering a known JSON shape)
  - Price paid: the sales table, with tenure, new build and category B flags.
  - EPC: current and potential band, walls, roof, glazing, heating fuel, floor area and
    certificate age.
  - Done when: as for 3.2.
- [ ] **3.4 Details: broadband, planning, flood and ground** ∥ — `feat/3.4-details-site`
  - Depends on: 3.1
  - Model: **Sonnet 5.5** (rendering a known JSON shape)
  - Broadband tiers use Ofcom's names exactly (Basic, Superfast, Ultrafast). Planning
    matches, flood zones and bands, coal, radon, noise, landfill and coastal erosion.
  - Done when: as for 3.2.

## Phase 4 — Save, share and history

- [ ] **4.1 Save and share** ∥ — `feat/4.1-save-share`
  - Depends on: 1.4
  - Model: **Sonnet 5.5** (one POST and a platform share sheet)
  - A "Save and share" action on a complete report → `POST /v1/reports`.
  - Handles 503 `report-expiring` and 429 `saved-report-limit` with their Retry-After.
  - A share-sheet expect/actual (Android `ACTION_SEND`, iOS
    `UIActivityViewController`) sharing text: the `rpt_` id, postcode, UPRN, and
    "expires <date>; opens in Undercroft with an API key".
  - Done when: tests cover each problem, and the share sheet opens on both platforms
    (manual).
- [ ] **4.2 Saved tab and opening a saved report** ∥ — `feat/4.2-open-saved`
  - Depends on: 1.4
  - Model: **Sonnet 5.5** (reuses the report screen)
  - Adds the Saved tab (native on iOS, a `NavigationBar` item on Android).
  - "Open saved report": paste an `rpt_…` id → `GET /v1/reports/{id}`, shown as a
    complete report, with "saved <date>, expires <date>".
  - 404 `saved-report-not-found` reads "expired or never existed".
  - Done when: tests and screenshots pass, and the third tab shows on both platforms.
- [ ] **4.3 History** — `feat/4.3-history`
  - Depends on: 4.1, 4.2
  - Model: **Opus 5.5** (retention rules on the device)
  - A `HistoryEntry` DataStore, per ARCHITECTURE.md:
    - saved entries are dropped at `expires_at`;
    - unsaved entries 30 days after `lastViewedAt`;
    - at most 50;
    - purged on start and on every read.
  - The Saved tab lists saved entries, and the Search tab shows recent searches. Both
    have delete and "Clear all".
  - Opening an entry refetches.
  - Labels are the postcode + UPRN, or a name the user types, never address text.
  - Done when:
    - fake-clock tests cover every retention path and the cap;
    - a test asserts the stored bytes hold no address text and no card data.

## Phase 5 — Data and polish

- [ ] **5.1 Data sources and About** ∥ — `feat/5.1-sources-about`
  - Depends on: 1.4
  - Model: **Sonnet 5.5** (a list screen)
  - In Settings:
    - a "Data sources" screen from `GET /v1/sources`: name, coverage, licence,
      attributions, circuit state;
    - "About": app version, the API's version from `/openapi.json`, open-source notices,
      the repo link.
  - Done when: screenshots pass.
- [ ] **5.2 Accessibility, dark mode and strings** ∥ — `feat/5.2-a11y`
  - Depends on: 3.1, 4.3
  - Model: **Sonnet 5.5** (an audit against a checklist)
  - Semantics: severity read out as words, headings, and grouping of card content.
  - Font scaling up to 200%, touch targets, contrast checks for both themes.
  - No hard-coded strings left.
  - Done when: large-font and dark-mode screenshots pass, and a TalkBack and VoiceOver
    pass is recorded in the PR.

## Phase 6 — Map

- [ ] **6.1 MapLibre and report map** — `feat/6.1-map`
  - Depends on: 1.4
  - Model: **Opus 5.5** (choosing a pre-1.0 library and integrating it on both platforms)
  - Choose maplibre-compose 0.21.0 (MapLibre Native) or 0.22.x and later (an
    experimental Rust renderer), and record why in ARCHITECTURE.md.
  - OpenFreeMap style, with the map attribution always visible.
  - A map section on the report: the report's point (labelled with the precision), and
    card geometries styled by severity with pattern and icon, not colour alone.
  - Done when: the map renders on both platforms, with screenshots or a manual record
    in the PR.
- [ ] **6.2 Card geometry on the detail map** — `feat/6.2-detail-map`
  - Depends on: 6.1, 3.1
  - Model: **Sonnet 5.5** (reuses 6.1)
  - The card detail map shows the card's `geometry`. Proximity matches get a line with
    `distance_metres`.
  - Done when: screenshots or a manual record cover a polygon match and a proximity
    match.

## Phase 7 — Tester distribution

- [ ] **7.1 Android release build** ∥ 🔑 — `build/7.1-android-release`
  - Depends on: 5.2
  - Model: **Sonnet 5.5** (standard signing and R8)
  - 🔑 The maintainer creates an upload keystore and adds it, and its passwords, as
    repository secrets.
  - R8 keep rules for kotlinx.serialization and Ktor.
  - A `v*` tag workflow builds a signed APK and AAB and attaches them to a GitHub
    release.
  - Done when: the signed release build installs and runs a report.
- [ ] **7.2 iOS TestFlight (internal)** ∥ 🔑 — `build/7.2-testflight`
  - Depends on: 5.2
  - Model: **Opus 5.5** (signing and App Store Connect automation fail in subtle ways)
  - 🔑 The maintainer provides an Apple Developer Program membership, registers
    `live.undercroft.app`, and adds an App Store Connect API key to secrets.
  - A `v*` tag workflow archives, signs and uploads to TestFlight, for internal testers
    only.
  - Done when: a build reaches TestFlight and installs on a device.
- [ ] **7.3 Tester guide and privacy notes** ∥ — `docs/7.3-testers`
  - Depends on: 4.3
  - Model: **Sonnet 5.5** (documentation)
  - `docs/TESTING.md`:
    - one API key per tester (`uc run --rm cli keys create --name <tester>`), and how
      to revoke one;
    - how to install (APK or TestFlight);
    - what the app stores and for how long;
    - that EPC data is personal data;
    - how to report a rule breach.
  - Done when: the maintainer has reviewed it.

---

Not planned: a public app-store release, deep links, offline reports, and desktop or web
targets. [ARCHITECTURE.md](ARCHITECTURE.md#not-planned) says what each would need.
