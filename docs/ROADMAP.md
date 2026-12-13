# Roadmap

Complexity is added when a trigger is met, not because a pattern exists. Ordered by expected value and dependency.

## Near term

- **CI pipeline** — GitHub Actions running the JVM suite, `assembleDebug`, `assembleRelease`, and lint on every push/PR, with Gradle caching. Done when a red test or broken release build blocks a PR.
- **Static analysis and formatting** — ktlint (or Spotless) plus Android lint in CI; Detekt only if the rule set stays small. Done when formatting is automatic and warnings are fixed or suppressed.
- **Favorites screen or filter** — browse only favorites, backed by the existing favorites table and `ObserveAlbums` query (toggles already exist in list/detail). Done when empty-state copy exists and removing the last favorite updates the view.
- **Compose UI and navigation tests** — list states, favorite toggle, album → detail navigation, process-death restoration where practical. Done when CI runs them on an emulator (or Robolectric) and they are stable.
- **Catalog contract test** — fixture of the **Catalog Source** response plus a schema/shape test; optionally a scheduled live check. Done when a renamed/removed field fails with a useful diff.
- **Localization and RTL** — extract remaining strings, add `values-fr`, verify RTL. The assignment is French-facing; English-only was a scope decision, not a product decision. Done when the full flow works in French and RTL without truncation.
- **Crash reporting and real analytics** — bind the existing `AnalyticsTracker` contract (core) and debug implementation (app) to a real provider, with crash reporting behind the same seam. Done when events appear in the provider with no PII and release crashes are grouped.
- **Room migration policy** — version the database, add a migration test harness, document the schema-change workflow before the first version bump.

## Mid term (triggered)

- **Paging 3** — when the **Catalog** exceeds ~10k rows, the ~1 MB snapshot grows materially, or first paint is visibly slow on a low-end device. `RemoteMediator` writes to Room; Room stays the source of truth.
- **Search and sort** — local search over cached albums (title/grouping) and sort by title/grouping; server-side only if the backend gains it.
- **Deep links** — `detail/{albumId}` links with a cold-start fetch-and-wait fallback when the album is not cached yet.
- **Endpoint override / remote config** — build-config or remote-configurable **Catalog Source** URL (the obsolete-endpoint incident is the argument for making it a parameter), plus a debug override.
- **Conditional refresh** — ETag/Last-Modified if the server provides it; optionally WorkManager periodic refresh with constraints, only with a user-visible reason.
- **Baseline profiles / Macrobenchmark** — cold start, refresh, and list scroll, measured on a representative low-end device.
- **Screenshot tests** — list content/empty/error/stale, detail, favorite states, once the UI surface stabilizes.
- **Accessibility audit** — TalkBack pass, touch targets, contrast, content descriptions, font-scale verification (Spark components still need verification in composition).

## Long term (triggered)

- **Module growth with convention plugins** — split `:core` only if it becomes a mix of unrelated utilities or build config drifts.
- **Tablet/foldable layouts** — two-pane list/detail with window size classes, same ViewModels and routes.
- **Release/distribution pipeline** — signing, versioning, changelog, artifact publishing (this is a technical test, not a store release; the release APK is built and smoke-tested manually).
- **Dependency automation** — Renovate/Dependabot with grouped updates and CI gating, once CI exists.
- **Backend pagination/filtering** — only if the **Catalog Source** contract evolves; pairs with Paging 3.

## Deliberately not planned

- **Background write synchronization** — the source is read-only; nothing to push.
- **Accounts or multi-user favorites** — no identity requirement, no PII.
- **Database encryption** — favorites are album IDs, not sensitive data; no threat model.
- **Custom image pipeline** — Coil with sized requests and caching is sufficient.
- **Kotlin Multiplatform** — no shared-client requirement; `:domain` is already platform-independent.
- **Feature flags** — no staged-rollout consumer; remote config is reserved for the endpoint.

## Trigger summary

| Change | Add it when |
| --- | --- |
| Paging 3 | >10k rows, larger payload, or slow first paint |
| WorkManager / conditional refresh | Measured request cost or a freshness requirement |
| More modules | A boundary is violated or build configuration drifts |
| Compose UI tests | Before the next UI-heavy feature, not after |
| Baseline profiles | Startup or scroll performance becomes a stated goal |
| Backend pagination | The contract gains it and the snapshot exceeds the paging trigger |
