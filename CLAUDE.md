# CLAUDE.md

Guidance for Claude Code sessions and human contributors working in this repository.
Before writing code, read this file, [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md), and
your PR's entry in [docs/ROADMAP.md](docs/ROADMAP.md). For API behaviour, read the API's
[docs/API.md](https://github.com/charles-niekirk/undercroft/blob/main/docs/API.md) (also
at `sdk/undercroft/docs/API.md` once the submodule lands in 0.4).

## Project overview

Undercroft mobile is the Android and iOS client for the
[Undercroft API](https://github.com/charles-niekirk/undercroft). The API takes a UK
postcode, and optionally a UPRN, and returns **Catch Cards**: findings with a severity,
how they matched, and their source. The app shows them.

- **Stack:** Kotlin 2.5, Compose Multiplatform, Navigation 3, Metro DI, Ktor (through
  the API repo's Kotlin SDK), DataStore. A SwiftUI shell on iOS hosts the Compose tabs in
  a native `TabView`.
- **The API client** is the API repo's `sdks/kotlin`, built from a pinned git submodule
  with a Gradle composite build. This repo does not generate its own client.
- **Audience:** the maintainer and invited testers. Each pastes their own API key into
  Settings. No key is ever compiled in, and no public release is planned (see
  ARCHITECTURE.md, "Not planned").
- **Licence:** `MIT OR Apache-2.0`.

The work is split into phases of small PRs, tracked in [docs/ROADMAP.md](docs/ROADMAP.md).

## Module map

| Path | Kind | Role |
| --- | --- | --- |
| `sdk/undercroft` | git submodule | The API repo at a pinned commit. Only `sdks/kotlin` is built, through `includeBuild`. Never edit it here. (From 0.4.) |
| `core` | KMP library, no Compose | SDK facade, report stream state, problem → `UiError` mapping, `SecretStore`, settings, history and retention, `Clock`. |
| `designsystem` | KMP + Compose | Theme, severity visuals, card components, banners, attribution block. Screenshot-tested. |
| `composeApp` | KMP + Compose | Screens, ViewModels, Navigation 3 back stacks (one per tab), the Metro `AppGraph`. Builds the iOS framework `ComposeApp`. |
| `androidApp` | Android application | `live.undercroft.app`: Activity, tab scaffold, manifest, backup and network-security config. |
| `iosApp` | Xcode project | SwiftUI shell: native `TabView`, each tab hosting a `ComposeUIViewController`. |
| `fixtures` | test data | JSON and recorded SSE fixtures with fictional values. |

Dependency direction: `core` ← `designsystem` ← `composeApp` ← `androidApp` / `iosApp`.
`core` depends on the SDK (`undercroft:undercroft-client`). Nothing depends on
`composeApp` except the two app shells. The modules are created in PR 0.2.

## Hard rules

These come from the API's rules and its data licences (see
[HANDOFF.md](docs/HANDOFF.md) §3). Every PR keeps them, and the PR template checks them.

1. **Call only Undercroft.** All data comes from the configured API base URL, never from
   postcodes.io, the EA, police.uk or any other upstream. The one exception is loading
   the Ofcom logo image from the URL the API's attribution gives.
2. **CLEAR is never an all-clear.** Show `caveats` with every card, not just its colour.
   No green tick and no "no risk" wording. A `CLEAR` card reads "nothing recorded" and
   carries the open-data caveat.
3. **UNAVAILABLE is "not checked", never clear.** Show its `unavailable_reason`
   (`OUT_OF_JURISDICTION` reads differently from `UPSTREAM_ERROR`; `NO_PROPERTY_MATCH`
   is not a clear result). Count it apart from clear. An `UNRECOGNISED` enum value is
   shown generically, and never treated as `CLEAR`.
4. **State the precision.** Show `POSTCODE_CENTROID_ONLY` or `BUILDING_UPRN`, and
   `precision_note` (reason and message) when a UPRN didn't apply. Keep the API's wording
   ("this postcode's centre"). Never rewrite it as "your home".
5. **Show how each card matched.** In the detail view: `match_type`, `distance_metres`,
   source and dataset, `data_as_of`, `retrieved_at`, `cached`, and `stale` (visibly).
6. **Show jurisdiction banners** for Scotland, Wales and Northern Ireland.
7. **Attributions wherever cards are shown.** Show the report's `attributions[]` on the
   report screen. For Ofcom, show the "Powered by Ofcom API" logo and the disclaimer
   unmodified, and use the tier names Basic, Superfast and Ultrafast exactly.
8. **EPC addresses.** Show `address_notice` with the address list. Never persist address
   lines: not in history, nav keys, `rememberSaveable`, `SavedStateHandle`, files or logs.
9. **Retention on the device.** Never store report bodies (no HTTP cache, no files, no
   DataStore). History stores only `{postcode, uprn, label, saved-report id, expires_at}`.
   Entries are dropped at `expires_at`, unsaved ones after 30 days, and there are at most
   50.
10. **UPRNs are strings,** never `Long`. Unknown enum values decode to `UNRECOGNISED`.
11. **Secrets.** Never log the API key or request headers, never compile a key into the
    app, and never commit one. A dev key goes in the gitignored `local.properties` or is
    typed in at runtime.
12. **Never colour alone.** Severity is always icon, text and colour together.
13. **Streams.** Use the SDK's `streamReport`, never the generated `reports.reportStream`.
    No `summary` means the report failed: discard its cards. Leaving the screen cancels the
    request.

## Commands

```bash
git submodule update --init                 # the SDK (from PR 0.4)
./gradlew build                             # everything: compile, lint, Android host and (on macOS) iOS simulator tests
./gradlew ktlintCheck                       # lint: ktlint 2 with compose-rules
./gradlew ktlintFormat                      # fix what lint can fix
./gradlew :androidApp:installDebug          # run on an emulator or device
./gradlew allTests                          # common, Android host and iOS simulator tests
./gradlew testAndroidHostTest               # Android host tests only
./gradlew iosSimulatorArm64Test             # iOS tests (macOS only)
./gradlew verifyRoborazziAndroidHostTest    # screenshot tests against the goldens (recordRoborazziAndroidHostTest to update)
open iosApp/iosApp.xcodeproj                # run the iOS app from Xcode (scheme iosApp)
xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -sdk iphonesimulator -configuration Debug CODE_SIGNING_ALLOWED=NO build
```

The Xcode build runs `./gradlew :composeApp:embedAndSignAppleFrameworkForXcode` as its
first phase, so it builds the Kotlin framework itself.

## Conventions

### Branches

Branches are named `<type>/<pr-id>-<slug>`, for example `feat/1.3-report-state` or
`ci/0.3-ci`. Each PR gets one branch, cut from an up-to-date `origin/main`
(`git fetch && git switch -c <branch> origin/main`). Each roadmap entry lists its branch.

### Commits

- Use [Conventional Commits](https://www.conventionalcommits.org/), for example
  `feat(core): report stream state`, `fix(designsystem): …`, `test(composeApp): …`,
  `build: …`, `ci: …`, `docs: …`, `chore: …`. The scope is the module name.
- Keep commits small and focused. **Every commit must build and pass its tests.** A PR is
  typically 3–8 commits.
- Do nothing beyond the roadmap entry. Note follow-ups in the PR body instead.

### Gates (run before every push)

```bash
./gradlew build                 # compiles, lints, runs Android host and common tests
./gradlew iosSimulatorArm64Test # on macOS: required locally, CI doesn't gate on it
./gradlew verifyRoborazziAndroidHostTest  # when UI changed
```

Run `iosSimulatorArm64Test` locally before every push, and the `xcodebuild` simulator
build too when `iosApp` changed. Record both in the PR's test plan.

**CI has one gate: Linux** (`ci.yml`: build, lint, Android host and common tests, and
the screenshot verify). The macOS job (`ios.yml`: `iosSimulatorArm64Test` and the
unsigned `xcodebuild`, on the pinned `xcode-27` runner) is **not a PR gate**. GitHub's
macOS arm64 hosted runners are not being assigned to this owner's repositories, so a
required macOS job would block every PR. It runs on pushes to main, nightly and on demand,
and a red run is a reason to fix main, not to block a PR. Never make it a required check.
Warnings in our own modules are errors (`allWarningsAsErrors`); the SDK's generated code
is exempt.

### Dependencies and versions

- Declare every version once in `gradle/libs.versions.toml`. Add a dependency in the PR
  that first needs it.
- **Kotlin, Ktor, kotlinx.serialization, coroutines and kotlinx-datetime stay on the
  SDK's pins** (`sdk/undercroft/sdks/kotlin/gradle/libs.versions.toml`). Bump them only
  together with the SDK, in an API-repo PR first, then a submodule bump here.
- Metro is a compiler plugin: a Kotlin bump needs a Metro release that supports it.
- The SDK submodule moves only in a PR that says why, and to a commit on the API repo's
  `main`.

### Tests

- **Tests never call the live API.** Use Ktor `MockEngine` with the fixtures under
  `fixtures/`, including recorded SSE streams.
- Fixtures use fictional values: postcode `ZZ1 1ZZ` (and similar `ZZ` postcodes) and
  9-prefixed UPRNs (`900000000001`), as the API repo does. Never commit a real person's
  address.
- iOS simulator tests (`iosSimulatorArm64Test`) run on your Mac before you push, because
  CI doesn't gate PRs on them (see Gates). Say in the test plan that you ran them.
- Flows are tested with Turbine and `kotlinx-coroutines-test`. Time-based rules
  (retention, Retry-After) take an injected `Clock`.
- Screenshot tests (Roborazzi, Android host) cover card states: each severity, each
  unavailable reason, stale, both precisions, the precision note, jurisdiction banners
  and attributions, in light and dark. The goldens are committed in each module's
  `screenshots/` folder and use fixture data only; re-record them with
  `./gradlew recordRoborazziAndroidHostTest` and check the new images before committing.
- A manual check against the live API, with your own key, is fine, and goes in the PR's
  test plan. Never automate it.

### Secrets

- No API keys, signing keys or tokens in git. Release signing material lives in GitHub
  Actions secrets (Phase 7).
- A dev key can go in `local.properties` (gitignored) for debug builds to prefill
  Settings, and only debug builds may read it.
- No Ktor `Logging` of headers, and no logging of postcodes, UPRNs or saved-report ids
  beyond debug builds.

### Pull requests

1. Tick your PR's checkbox in `docs/ROADMAP.md`, as its own commit
   (`docs(roadmap): tick <ID>`).
2. Push and open the PR with `gh pr create`. The title is the Conventional Commit form of
   the roadmap title, e.g. `feat(core): report stream state (1.3)`.
3. Use this PR body format:

   ```markdown
   Roadmap: <ID> <title>

   ## Summary
   <what changed and why, 2–5 bullets>

   ## Commits
   - <type(scope): subject>
   - …

   ## Test plan
   - [x] ./gradlew build
   - [x] ./gradlew iosSimulatorArm64Test (run locally; the macOS CI job is not a PR gate)
   - [x] xcodebuild simulator build (if iosApp changed)
   - [x] ./gradlew verifyRoborazziAndroidHostTest (if UI changed)
   - [ ] <manual checks, if any>

   ## Rules
   - [ ] Caveats shown with every card; CLEAR is never an all-clear
   - [ ] UNAVAILABLE / UNRECOGNISED never shown or counted as clear
   - [ ] Precision, provenance, jurisdiction and attributions shown where cards are
   - [ ] No address lines or report bodies persisted; no key or headers logged
   - [ ] (or "Not applicable: <why>")

   ## API notes
   <anything learned about the API that differs from its docs, or "None">

   ## Follow-ups
   <anything deliberately left out, or "None">
   ```

4. Get the Linux CI job green, then stop. Do not start the next PR.

## Per-PR session prompt

Every PR runs in its own Claude Code session or subagent, in its own worktree of the repo,
on the model its roadmap entry names, with this prompt (only the ID and title change):

```
Implement PR <ID> "<title>" for Undercroft mobile (github.com/charles-niekirk/undercroft-mobile).

1. Read CLAUDE.md, docs/ARCHITECTURE.md and the "<ID>" entry in docs/ROADMAP.md
   (plus the merged PRs it depends on) before writing code. For API behaviour read
   sdk/undercroft/docs/API.md.
2. git fetch && branch from origin/main as the entry's branch name.
   git submodule update --init.
3. Build it in small, concise Conventional Commits; every commit must build and
   pass tests. No scope creep beyond the roadmap entry. Note follow-ups in the PR.
4. Keep every hard rule in CLAUDE.md. Never call the live API in tests; use
   MockEngine and fixtures/. Never commit a key.
5. Before pushing: ./gradlew build, ./gradlew iosSimulatorArm64Test (locally: CI doesn't run it on PRs), and
   ./gradlew verifyRoborazziAndroidHostTest if UI changed.
6. Tick the PR's checkbox in docs/ROADMAP.md (as its own commit).
7. Push and open the PR with `gh pr create` (summary, commits, test plan, rules,
   API notes, follow-ups). Get the Linux CI job green, then stop. Do not start the next PR.
```

Example: `Implement PR 1.3 "Report stream state" for Undercroft mobile …`.

## Orchestration

One orchestrator session runs the roadmap. It never implements a PR itself.

- **Start** every unticked entry whose Depends-on PRs are all merged. Each gets its own
  worktree, the model in its entry, and the per-PR session prompt above. Entries marked ∥
  that share dependencies start together. [ROADMAP.md](docs/ROADMAP.md#waves) lists the
  waves.
- **🔑 entries** wait until the maintainer confirms the prerequisite.
- **Review** each PR against its entry's scope and "Done when", the PR body's Rules
  checklist, and the hard rules above. Ask for fixes in the same session.
- **Merge** with a squash once the Linux CI job is green and the PR's test plan records the local iOS test run. Merge a PR before starting any
  session that depends on it.
- **Expected conflicts:** `gradle/libs.versions.toml`, the Metro `AppGraph`, each tab's
  Nav3 key registry, and string resources. Parallel PRs each add lines there; resolve by
  keeping both. Any other overlap means two entries were scoped badly: merge one, rebase
  the other, and note it.
- **Work in the API repo** (marked API‑ in the roadmap) runs there, under that repo's
  own CLAUDE.md. This repo only pins its result.
