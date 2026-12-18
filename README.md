# Undercroft mobile

**The catches that property listings leave out, on your phone.**

The Android and iOS client for [Undercroft](https://github.com/charles-niekirk/undercroft),
an open-source API that takes a UK postcode, and optionally a building (UPRN), and returns
**Catch Cards**: findings about planning restrictions, flood risk, ground hazards, noise,
crime, energy performance, broadband, price history and nearby development. Each card
says how serious it is, how it matched the property and where its data came from.

Built with Kotlin and Compose Multiplatform. It talks only to the Undercroft API
(`https://api.undercroft.live`), never to the government data sources behind it.

> **Status:** planning. Nothing builds yet. See [docs/ROADMAP.md](docs/ROADMAP.md).
> The app is for the maintainer and invited testers. Each tester uses their own API key,
> entered in the app's Settings. There is no public app-store release planned.

## Principles

These come from the API and its data licences. [CLAUDE.md](CLAUDE.md) has the full list.

- **No data is not the same as no risk.** A `CLEAR` card is shown with its caveats,
  never as a green tick.
- **"Not checked" is not "clear".** `UNAVAILABLE` cards say why the check wasn't made.
- **Every card says how it matched**, and how precise the report is (the postcode's
  centre or the building).
- **Attributions go wherever cards are shown**, including Ofcom's logo.
- **Little is kept on the device.** History keeps pointers (postcode, UPRN, saved-report
  id and expiry), never report bodies or EPC address lines. The API key is kept in the
  Android Keystore or the iOS Keychain.

## Documentation

- [CLAUDE.md](CLAUDE.md): rules, conventions, gates and the per-PR workflow.
- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md): modules, design and versions.
- [docs/ROADMAP.md](docs/ROADMAP.md): the phased plan of small PRs.
- [docs/HANDOFF.md](docs/HANDOFF.md): the brief from the API repo.
- The API itself: its [quickstart](https://github.com/charles-niekirk/undercroft/blob/main/docs/API.md),
  [data licences](https://github.com/charles-niekirk/undercroft/blob/main/docs/DATA-LICENCES.md)
  and [interactive reference](https://api.undercroft.live/docs).

## Licence

Copyright 2026 Charlie Niekirk. Licensed under either of

- Apache License, Version 2.0 ([LICENSE-APACHE](LICENSE-APACHE))
- MIT licence ([LICENSE-MIT](LICENSE-MIT))

at your option. Unless you state otherwise, any contribution you intentionally submit
for inclusion in this work, as defined in the Apache-2.0 licence, is dual-licensed as
above, without any additional terms or conditions.

The data the app shows is not covered by these licences. Each source's licence and
attribution is listed in the API's
[DATA-LICENCES.md](https://github.com/charles-niekirk/undercroft/blob/main/docs/DATA-LICENCES.md).
