Roadmap: <ID> <title>

## Summary
<what changed and why, 2–5 bullets>

## Commits
- <type(scope): subject>
- …

## Test plan
- [ ] ./gradlew build
- [ ] ./gradlew iosSimulatorArm64Test (run locally: the macOS CI job is not a PR gate)
- [ ] xcodebuild simulator build (if iosApp changed; command in CLAUDE.md)
- [ ] ./gradlew verifyRoborazziAndroidHostTest (if UI changed)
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
