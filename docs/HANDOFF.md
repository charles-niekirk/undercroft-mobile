# Handoff: Undercroft mobile client (Compose Multiplatform)

Written 2026-12-17 from the Undercroft API repo, for the session that plans and builds the
mobile client in its own repository. Read it fully before planning. Copy it into the new
repo as `docs/HANDOFF.md`.

## 1. What exists

Undercroft is an open-source (`MIT OR Apache-2.0`), API-first UK property intelligence
service. You give it a postcode, and optionally a UPRN (a building's id). It returns
**Catch Cards**: findings about planning restrictions, flood risk, ground hazards,
noise, crime and deprivation, energy performance, broadband, price history and nearby
development. Each card states its severity, how it matched and its source.

- **API repo:** `github.com/charles-niekirk/undercroft`, checked out at
  `/Users/cniekirk/Projects/undercroft`. Rust, axum, PostGIS. Every roadmap phase
  (0–5) is merged.
- **Production:** `https://api.undercroft.live`, release `v0.1.0`, on a single VPS
  behind nginx. Bulk datasets are loaded, and the EPC and Ofcom sources are configured.
- **The contract:** `openapi.json` at the API repo root. It is generated from the
  server's code, and CI fails if it drifts. The live copy is at `/openapi.json`, and
  an interactive reference at `/docs`.
- **The guide:** `docs/API.md` in the API repo. **Read it end to end.** It documents
  the behaviour the schema can't express: stream semantics, expiry, retention and
  caveats.
- **Licences and privacy:** `docs/DATA-LICENCES.md` in the API repo. It covers
  per-source attribution, retention, privacy, and 8 owner decisions still open before
  launch.
- **Existing Kotlin SDK:** `sdks/kotlin` in the API repo. See section 4.

The API repo's `CLAUDE.md` says clients are out of its roadmap. Clients only ever call
this API, never the upstream government APIs.

## 2. API surface

| Endpoint | Key needed | Use in the app |
| --- | --- | --- |
| `GET /v1/postcodes/{postcode}/addresses` | yes | Address picker: the buildings in a postcode, each with a UPRN |
| `GET /v1/report?postcode=&uprn=` | yes | The full report in one response |
| `GET /v1/report/stream?postcode=&uprn=` | yes | The same report as Server-Sent Events: cards as each source answers, then a summary. **The main path for mobile.** |
| `POST /v1/reports` | yes | Save a report snapshot to share. Returns a `rpt_…` id and `expires_at` |
| `GET /v1/reports/{id}` | yes | Open a saved report exactly as it was saved |
| `GET /v1/sources` | yes | Every source, its coverage, licence and attributions (for an About/Data screen) |
| `/healthz`, `/readyz`, `/openapi.json`, `/docs` | no | Probes and docs |

**Authentication.** Every `/v1` call needs `Authorization: Bearer uc_live_<12 hex>_<64 hex>`.
Keys are created on the server with `uc run --rm cli keys create --name <name>`.

**Rate limits.**
- **Per key:** 60 requests a minute by default; one key can be given a different rate.
- **Per IP at the edge:** 10 requests a second, burst 20, and 20 open connections.
- **When refused:** `429 rate-limited` with `Retry-After`, and `503 overloaded` with
  `Retry-After: 1`.

**Errors.** Errors are RFC 9457 `application/problem+json` with `type`
`urn:undercroft:problem:<slug>`. `docs/API.md` § Errors has the full table. Branch on
the slug, never on the title.

### Stream semantics (from `docs/API.md`)

- **`card` events:** one card each. **Cards replace by `id`**: keep the last one sent for
  each id.
- **`summary` comes last** and carries everything except the cards: query, precision,
  coordinates, jurisdiction, counts, attributions, and `card_ids` in display order (RED
  first).
- **No `summary` means the report failed.** This applies whether the stream gets an
  `error` event or the connection drops. Discard the cards and ask again.
- **Comment lines (`:`) are keep-alives.** Ignore them.
- **Cancelling the request** cancels the server's work for that report. Use this when
  the user navigates away.
- **Errors before the stream starts** (invalid postcode, 401, 429) are normal
  problem+json responses.

## 3. Rules the client must follow

These come from the API's hard rules and the data licences. They belong in the client's
`CLAUDE.md`.

1. **Call only Undercroft.** Never call postcodes.io, EA, police.uk or other upstreams
   directly.
2. **CLEAR is never an all-clear.** A `CLEAR` card always carries the caveat "None
   recorded in national open data; verify with the local council." **Show `caveats` with
   every card, not just the colour.** No green tick or "no risk" wording.
3. **UNAVAILABLE is not CLEAR.** Show it as "not checked", with its
   `unavailable_reason`:
   - `OUT_OF_JURISDICTION` reads differently from `UPSTREAM_ERROR`.
   - `NO_PROPERTY_MATCH` (e.g. no EPC for this building) is not a clear result.
   - Never count it as clear; the summary counts it separately.
4. **State the precision.**
   - `POSTCODE_CENTROID_ONLY` vs `BUILDING_UPRN`, plus `precision_note.reason` and its
     sentence when a UPRN didn't apply.
   - Card text names the match ("this postcode's centre"). Keep that wording and never
     rewrite it as "your home".
5. **Show how each card matched.** Show `provenance.match_type`, `distance_metres`,
   source and dataset, `data_as_of`, and the `cached`/`stale` flags in a card's detail
   view. Show `stale` visibly.
6. **Jurisdiction banners.** Scotland, Wales and Northern Ireland reports carry a
   `jurisdiction` banner saying which checks don't apply there. Show it.
7. **Attributions wherever cards are shown.**
   - Show the report's `attributions[]` (each has text and URL) on the report screen,
     not only in Settings.
   - **Ofcom** (broadband): show the "Powered by Ofcom API" **logo** (the attribution
     carries its URL) and the disclaimer text.
   - Don't modify or abridge Ofcom text. Use its tier names Basic, Superfast and
     Ultrafast exactly.
8. **EPC address notice.** The address picker response has an `address_notice`; show it
   with the list.
   - EPC address lines are licensed only for purposes related to the energy performance
     of buildings.
   - Don't persist them on the device; the response is `Cache-Control: no-store`.
9. **Retention on the device.**
   - Reports contain data with retention limits: Ofcom data at most 14 days after
     fetch, EPC data (personal data under UK GDPR) 30 days.
   - Never keep a report on the device past its server-side expiry. Saved reports carry
     `expires_at`; an unsaved report should not be persisted beyond the shortest of
     those limits.
   - Simplest compliant design: history stores only `{postcode, uprn, label,
     saved-report id, expires_at}` and refetches. Drop entries at `expires_at`.
10. **UPRNs are strings**, never `Long`. Fields and enum values may be added later.
    Decode unknown enum values to an `UNRECOGNISED` case and show them generically.
11. **Never log the API key or headers.** Never compile a production key into the app
    (see decision 1).

## 4. The existing Kotlin SDK (`sdks/kotlin`)

- **What it is:** Kotlin Multiplatform, Ktor 3.6.2, kotlinx.serialization 1.13.0,
  coroutines 1.11.0, kotlinx-datetime 0.8.0, Kotlin 2.5.0.
- **How it's generated:** OpenAPI Generator 7.14.0 (`kotlin` generator, `multiplatform`
  library) generates the models and APIs at build time from `../../openapi.json`. The
  generated code is not committed.
- **Hand-written parts:**
  - `UndercroftClient(baseUrl, apiKey, engine, configure)`, with `reports` (report,
    save, fetch, addresses, sources) and `ops`.
  - `bodyOrThrow()`, which throws `UndercroftException(slug, retryAfterSeconds)`.
  - `streamReport(postcode, uprn): Flow<ReportStreamEvent>` (`Card` / `Summary`), with a
    strict SSE parser and 1 MiB caps. It throws `IncompleteStreamException` when no
    summary arrives.
  - **Do not use the generated `reports.reportStream`.**
  - Enums decode unknown values to `UNRECOGNISED` through a custom template.
- **Limitation: it targets only `jvm()` today**, which covers Android. There is no iOS
  target yet.
  - `commonMain` uses no JVM-only API and picks the platform's default Ktor engine.
  - Adding iOS means adding `iosArm64()` and `iosSimulatorArm64()`, with `iosX64()` only
    if Intel Macs matter, plus `ktor-client-darwin` in `iosMain`. It should be a small
    PR **in the API repo**.
- **Not published anywhere yet.**

## 5. Decisions for the planning session (ask the owner)

1. **Who is the app for, and therefore how does it authenticate?** This shapes
   everything else.
   - **A. Owner and testers only.** The user pastes a key into Settings once. It's
     stored in the Android Keystore (encrypted DataStore) and the iOS Keychain, and
     never compiled in. No server change needed.
   - **B. Public release (App Store / Play).** A key shipped in an app is public, and
     one shared key's 60-requests-a-minute limit is shared by every user. It needs a
     server-side change in the API repo, for example:
     - per-install keys, issued by a new endpoint gated by Play Integrity and App
       Attest, with per-install rate limits; or
     - a small backend-for-frontend that holds the key.

   Recommendation: build on A, and plan B as an API-repo roadmap item before any
   public beta.
2. **How the app gets the client.** Recommendation:
   - Add iOS targets to `sdks/kotlin` in the API repo.
   - Consume it with a Gradle composite build (`includeBuild`) of a pinned checkout,
     such as a git submodule.
   - Publish to Maven Central or GitHub Packages later.

   The alternative is to generate a client inside the mobile repo from a pinned copy of
   `openapi.json`. That duplicates the stream, error and enum work already done.
3. **Platforms:** Android and iOS. Desktop or web later or never?
4. **Map:** cards with a `geometry` (GeoJSON, WGS84) and report coordinates can be drawn
   on a map. Options:
   - MapLibre, which is open and needs a tile source and attribution;
   - platform maps (Google, Apple);
   - no map in v1.
5. **Sharing.**
   - Saved-report ids need an API key to open, so only app users can open one.
   - Deep links (Android App Links, iOS Universal Links) need
     `/.well-known/assetlinks.json` and `apple-app-site-association` served from a
     domain. Today nginx serves only the API, so that's a deploy change in the API repo.
   - A v1 fallback: share the postcode and UPRN, or the `rpt_` id as text.
6. **History and offline:** within rule 9's retention limits.
7. **Owner licence decisions** (`DATA-LICENCES.md` "Before launch", 8 items) affect what
   a public app may show. Examples:
   - EPC addresses used to match price-paid sales;
   - PlanIt and the London Datahub having no published licence (off by default);
   - whether Ofcom data in saved reports counts as storage.

   Not needed for A, but needed before B.
8. **Repo name and identity:**
   - Suggested repo: `charles-niekirk/undercroft-mobile`, public, `MIT OR Apache-2.0`
     like the API.
   - **Never push under the `charlie-niekirk` account.**
   - App id, e.g. `live.undercroft.app`.

## 6. Suggested approach and conventions

Mirror the API repo's working method:

- **Planning files:** `CLAUDE.md` (rules from section 3, gates, per-PR session prompt),
  `docs/ARCHITECTURE.md`, and `docs/ROADMAP.md` with numbered PRs, branch names
  `<type>/<id>-<slug>`, and ∥ marking PRs that can run in parallel.
- **Sessions:** one Claude Code session per PR. An orchestrator reviews and
  squash-merges once CI is green.
- **Commits:** Conventional Commits. Every commit builds and passes tests.
- **Gates:**
  - `./gradlew build`, plus a lint (ktlint or detekt, decided in the foundation PR).
  - Android unit tests, and iOS simulator tests on a macOS CI runner.
- **Tests never call the live API.**
  - Use Ktor `MockEngine` with JSON fixtures, including recorded SSE streams.
  - Fixtures use fictional postcodes (`ZZ1 1ZZ`) and 9-prefixed UPRNs
    (`900000000001`), as the API repo does.
  - Add screenshot tests for card states (each severity, UNAVAILABLE reasons, stale,
    precision notes, banners) if the toolchain allows.
- **Secrets:** no API keys in git. A dev key goes in a gitignored `local.properties`,
  or is entered at runtime.
- **Versions:** verify current stable versions of Compose Multiplatform, AGP,
  navigation, lifecycle/ViewModel and DI when planning; don't assume them. Keep Kotlin
  and Ktor aligned with the SDK's pins, or bump both together.

A rough phase outline to refine, not a decision:

- **0 Foundation:**
  - Repo and planning docs.
  - Compose Multiplatform skeleton for Android and iOS.
  - CI on Linux and macOS.
  - The SDK wired in (after the API-repo iOS-targets PR).
- **1 Core flow:**
  - Settings with secure key storage and the base URL.
  - Postcode entry with validation.
  - Streamed report screen: cards appear as they arrive, are grouped by category and
    ordered by `card_ids` once the summary lands.
  - Error and retry handling with `Retry-After`.
- **2 Precision:** address picker with its notice, a UPRN report, precision notes and
  jurisdiction banners.
- **3 Card detail:** caveats, provenance and match, `details` per card id, and a map of
  the geometry (if decided).
- **4 Save, share and history:** within retention limits.
- **5 Polish:**
  - Attributions, the Data/About screen from `/v1/sources`, and the Ofcom logo.
  - Accessibility (never colour alone for severity), dark mode, localisation-ready
    strings.
- **6 Release prep:**
  - Decision 1B (auth for a public app).
  - Privacy notice (EPC personal data).
  - Store listings.
