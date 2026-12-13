# Roadmap

This delivery is intentionally scoped. Complexity is added when a trigger is met, not because a pattern exists. Items below are ordered by expected value and dependency, not by enthusiasm.

## Near term

### 1. CI pipeline

**What**: GitHub Actions workflow running `testDebugUnitTest`, `assembleDebug`, lint, and a release assembly on every push/PR, with Gradle caching.

**Why now**: The JVM suite is the safety net for the architecture; without CI it depends on someone remembering to run it. A release assembly also catches missing R8 rules early.

**Done when**: A red test or a broken release build blocks a pull request.

### 2. Static analysis and formatting

**What**: ktlint (or Spotless) plus Android lint in CI; Detekt if the rule set stays small.

**Why now**: Six modules multiply style drift. Formatting should not consume review attention.

**Done when**: Formatting is automatic and lint warnings are either fixed or explicitly suppressed.

### 3. Favorites screen or filter

**What**: A favorites destination or a filter on the album list, backed by the existing favorites table and `ObserveAlbums` query.

**Why now**: The data model already supports it; favorites are persisted but no UI toggle exists yet. The next UI slice wires the toggle into list/detail; a favorites-only destination remains the most visible deferred browse feature.

**Done when**: A user can browse only favorites, empty-state copy exists, and removing the last favorite updates the view.

### 4. Compose UI and navigation tests

**What**: Compose UI tests for list content/error/empty, favorite toggle, and album → detail navigation, including process-death-style state restoration where practical.

**Why now**: Presentation rendering is the largest remaining untested seam. JVM tests prove state, not pixels or navigation wiring.

**Done when**: CI runs the tests on an emulator (or Robolectric where appropriate) and the suite is stable.

### 5. Catalog contract test

**What**: A fixture of the **Catalog Source** response plus a schema/shape test asserting required fields and nullability. Optionally a scheduled live-contract check.

**Why now**: The starting code broke because the URL moved and the failure was silent. A contract test turns remote shape changes into a clear failure.

**Done when**: A renamed or removed field fails a test with a useful diff.

### 6. Localization and RTL

**What**: Extract strings to resources where missing, add `values-fr`, and verify layouts in RTL.

**Why now**: The assignment is French-facing; English-only was a scope decision, not a product decision.

**Done when**: The full flow works in French and with `android:layoutDirection="rtl"` without truncation.

### 7. Crash reporting and real analytics

**What**: Bind the analytics contract to a real provider and add crash reporting behind the same app-level seam.

**Why now**: Analytics is not implemented yet. The analytics slice will define the core contract, event names, and fake implementation, after which swapping in a real binding is small.

**Done when**: Events appear in the provider with no PII, and release crashes are grouped.

### 8. Room migration policy

**What**: Version the database, add a migration test harness, and document the schema-change workflow.

**Why now**: The schema is simple today; a migration added later without a test is a data-loss risk.

**Done when**: A version bump has a tested migration and a rollback/forward plan.

## Mid term

### 9. Paging 3

**Trigger**: The **Catalog** grows beyond roughly 10k rows, the 1 MB snapshot becomes materially larger, or first paint is visibly slow on a low-end device.

**What**: Paging with a `RemoteMediator` writing to Room, keeping Room as the source of truth. The UI switches to `LazyPagingItems` and explicit append/refresh errors.

**Why not now**: 5000 lightweight rows are cheap and the full-snapshot reconciliation is simpler to reason about.

### 10. Search and sort

**What**: Local search over cached albums (title/grouping) and sort by title or grouping. Server-side search only if the backend gains it.

**Why**: Search is the natural next browse feature after favorites; local search requires no new contract.

### 11. Deep links and app links

**What**: `detail/{albumId}` deep links, with a cold-start fallback when the album is not cached yet.

**Why**: The route already carries only an ID, which is the right shape for links. The fallback needs a fetch-and-wait state, so it is intentionally separate from the current detail flow.

### 12. Endpoint override and remote configuration

**What**: A build-config or remote-configurable **Catalog Source** URL, plus a developer override in debug builds.

**Why**: The obsolete-endpoint incident is the strongest argument for making the URL a parameter rather than a hard-coded annotation. Do not add feature flags without a real consumer.

### 13. Conditional refresh

**What**: ETag/Last-Modified support if the server provides it; optionally WorkManager periodic refresh with constraints.

**Why**: The current always-refresh strategy is fine for a 1 MB read. If payload size or request cost grows, conditional refresh preserves freshness without re-downloading the snapshot. Background sync is not added until there is a user-visible reason.

### 14. Starter profiles and Macrobenchmark

**What**: Baseline/startup profiles and Macrobenchmark for cold start, refresh, and list scroll.

**Why**: R8 already shrinks the app; profiles are the next performance lever. Measure on a representative low-end device, not just the emulator.

### 15. Screenshot tests

**What**: Screenshot coverage for list content, empty, error, stale, detail, and favorite states.

**Why**: Catches visual regressions that state tests cannot, once the UI surface stabilizes.

### 16. Accessibility audit

**What**: TalkBack pass, touch-target and contrast checks, content descriptions for favorite toggles and images, font-scale verification.

**Why**: Spark supplies accessible components, but custom composition still needs verification.

## Long term

### 17. Module growth with convention plugins

**Trigger**: `:core` becomes a mix of unrelated utilities, a feature needs a second feature's UI, or build configuration drifts between modules.

**What**: Split `:core` into `:core:designsystem` and `:core:common`; add build-logic convention plugins; consider per-feature data modules only if a feature owns its own backend.

**Why not now**: Six modules are the right amount of boundary for this app; more modules would add ceremony without new guarantees.

### 18. Tablet and foldable layouts

**What**: Two-pane list/detail using window size classes, with the same ViewModels and routes.

**Why later**: The current single-pane UI is correct for phones; two-pane needs design decisions and state restoration rules.

### 19. Release and distribution pipeline

**What**: Signing, versioning, changelog, and artifact publishing; optionally Play internal track.

**Why later**: This is a technical test, not a store release. The release build will be assembled and smoke-tested during release hardening.

### 20. Dependency automation

**What**: Renovate/Dependabot with grouped AndroidX/Compose updates and CI gating.

**Why later**: Useful once the version catalog and CI are stable; otherwise it creates noise during architecture work.

### 21. Backend-side pagination and filtering

**What**: Replace the full snapshot with paginated/filterable endpoints if the **Catalog Source** evolves.

**Why later**: This is a contract change, not an app-only change; it pairs with item 9.

## Deliberately not planned

- **Background write synchronization**: the source is read-only; there is nothing to push.
- **Accounts or multi-user favorites**: no identity requirement and no PII.
- **Database encryption**: favorites are album IDs, not sensitive user data; adding encryption would create key-management work without a threat model.
- **Custom image pipeline**: Coil with sized requests and caching is sufficient; a custom pipeline needs measured problems.
- **Kotlin Multiplatform**: no shared-client requirement; the domain module is already platform-independent if that changes.
- **Feature flags**: no feature currently needs staged rollout; remote config for the endpoint is the only planned configuration.

## Trigger summary

| Change | Add it when |
| --- | --- |
| Paging 3 | >10k rows, larger payload, or slow first paint |
| WorkManager/conditional refresh | Measured request cost or a freshness requirement |
| More modules | A boundary is violated or build configuration drifts |
| Compose UI tests | Before the next UI-heavy feature, not after |
| Baseline profiles | Startup or scroll performance becomes a stated goal |
| Backend pagination | The contract gains it and the snapshot exceeds the paging trigger |
