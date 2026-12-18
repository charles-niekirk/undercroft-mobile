# Fixtures

Test data for the Undercroft API, written by hand from `sdk/undercroft/openapi.json` and the
API's [docs/API.md](../sdk/undercroft/docs/API.md). Tests never call the live API: they serve
these files through Ktor's `MockEngine` (`core`'s `commonTest`, `FixtureApi`).

**Every value is fictional.** Postcodes are `ZZ`-style (`ZZ1 1ZZ`), which do not exist. UPRNs
start with 9 (`900000000001`). Addresses are made up (`1 Example Street, Testtown`). Never add a
real person's address, a real UPRN or a real postcode. Wording (titles, caveats, banners,
attributions, the EPC notice) follows the API's own, so screens can be checked against it.

The build embeds every file here in `core`'s test sources (`generateFixtureSources`), so the
same tests read them on the Android host and the iOS simulator. A new file is picked up by the
next build, and the decode smoke test (`FixtureDecodeTest`) fails until it knows how to read it.

## Reports (`GET /v1/report`)

| File | Query | What it covers |
| --- | --- | --- |
| `reports/england-building.json` | `ZZ1 1ZZ`, UPRN `900000000001` | `BUILDING_UPRN`. One card of each severity (RED with `geometry`, AMBER, INFO, CLEAR) and five `UNAVAILABLE` reasons: `NO_PROPERTY_MATCH`, `NOT_CONFIGURED`, `TIMEOUT`, `UPSTREAM_ERROR`, `RATE_LIMITED`. The AMBER noise card is `stale` (and so `cached`). Ofcom's card, logo and disclaimer. |
| `reports/england-centroid.json` | `ZZ1 1ZZ` | `POSTCODE_CENTROID_ONLY`, with the centroid caveats, and the EPC card's "choose the address" `NO_PROPERTY_MATCH`. |
| `reports/england-precision-note.json` | `ZZ1 1ZZ`, UPRN `900000000099` | A UPRN that fell back to the centre: `precision_note` `UPRN_NOT_IN_POSTCODE`. |
| `reports/wales.json` | `ZZ2 1ZZ` | Wales banner, `OUT_OF_JURISDICTION` cards, NRW flood. |
| `reports/scotland.json` | `ZZ3 1ZZ` | Scotland banner, `OUT_OF_JURISDICTION` cards, SEPA flood. |
| `reports/northern-ireland.json` | `ZZ4 1ZZ`, UPRN `900000000401` | Northern Ireland banner, no `bng`, `precision_note` `OUTSIDE_GREAT_BRITAIN`. |

Together they cover every severity, both precisions and all six unavailable reasons. Each
report's `summary` counts its cards, and its cards are in the API's order (`RED` first,
`UNAVAILABLE` last).

## Other responses

| File | Endpoint | What it covers |
| --- | --- | --- |
| `saved-report.json` | `POST /v1/reports`, `GET /v1/reports/{id}` | `rpt_` id, `saved_at`, `expires_at` 14 days on (it holds Ofcom data), and `england-building` as the report. |
| `addresses/zz1-1zz.json` | `GET /v1/postcodes/ZZ1 1ZZ/addresses` | EPC entries (each `uprn_confidence`, one with no UPRN) then ONSUD UPRNs (one with no OS point), the EPC source's `skipped` and `uprn_confidence_unchecked`, and the full `address_notice`. |
| `addresses/epc-unavailable.json` | `GET /v1/postcodes/ZZ1 2ZZ/addresses` | The register did not answer (`UPSTREAM_ERROR`): ONSUD entries only, no `address_notice`. |
| `sources.json` | `GET /v1/sources` | A few sources, each circuit state, and one with no circuit. |
| `problems/<slug>.json` | any | One `application/problem+json` body per slug in API.md's error table, with its status. |

## Streams (`GET /v1/report/stream`)

Plain `text/event-stream` bodies, replayed as they are.

| File | Ends with | What it covers |
| --- | --- | --- |
| `streams/complete.sse` | `summary` | `england-building`'s cards in arrival order (not the report's), then the summary. |
| `streams/keep-alives.sse` | `summary` | The same, with `:` comment lines before, between and after. |
| `streams/duplicate-id.sse` | `summary` | `england-centroid`, with `crime.street` sent twice: first `UNAVAILABLE`, then the INFO card the report keeps. |
| `streams/error-event.sse` | `error` | Three cards, then an `error` event (`internal`). A failed report. |
| `streams/cut-off.sse` | nothing | Four cards and half a fifth: the connection dropped mid-line. The SDK fails with the engine's I/O exception (`EOFException`), not `IncompleteStreamException`, which is for a stream that ends between events. A failed report either way. |
| `streams/unknown-enum.sse` | `summary` | A card from a newer API: unknown severity, category, source, match type and reason, and an unknown field; the summary has an unknown precision and count. Unknown values decode to `UNRECOGNISED`. |
| `streams/unknown-event.sse` | `summary` | `progress` events, which this client does not know, between the cards. |
