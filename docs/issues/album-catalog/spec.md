# Spec: Album catalog — offline cache, favorites, and detail screen

Status: ready-for-agent

## Problem Statement

A user opens the app to browse a catalog of album items served as a remote JSON list. Today the app only works when the network succeeds: there is no local persistence, so restarting the app loses everything and offline use is impossible. There are no favorites, no detail screen, and selecting a list item goes nowhere useful. When the remote endpoint changed, the app displayed a black screen with no explanation because network errors were swallowed. The list is also rendered with no loading, empty, error, or stale states, so a user cannot tell whether the app is working, loading, offline, or broken.

The experience matches this complaint: "I can only see a bare list while I am online, I cannot open an item, I cannot save favorites, and after restarting or losing connection the app is useless."

The codebase also has quality gaps that affect the deliverable: manual dependency wiring, two Activity entries competing as launcher icons, a unit test that cannot compile, a ViewModel using a global coroutine scope with a replay-less stream, analytics retaining an Activity, an inverted network-logging condition, and no architecture or decision documentation.

## Solution

Turn the catalog into an offline-first Android app that users can rely on:

- On first launch, show a clear loading state while the catalog is fetched, then persist and display it.
- On later launches, display the cached catalog immediately, refresh in the background, and keep the content visible if the refresh fails, with an unobtrusive "stale" indicator.
- Let the user pull to refresh at any time and retry after failures.
- Show a full-screen error with retry only when there is no cached content and the refresh fails.
- Let the user favorite and unfavorite items from both the list and a new detail screen; favorites persist locally across restarts and work offline.
- Preserve favorites across catalog refreshes while pruning stale non-favorite items.
- Show full-size image, title, album grouping, and item identifier on the detail screen; load detail content from the local cache.
- Handle configuration changes and process death without losing the user's place, favorites, or data.
- Use a documented, testable, multi-module Clean architecture with a real DI framework, meaningful unit tests, a shrink-optimized release build, and decision documentation that can be defended in a live interview.

## User Stories

1. As a first-time user, I want a clear loading state while the catalog is fetched, so that I know the app is working.
2. As a first-time user, I want to see album items with titles and thumbnails, so that I can browse the catalog.
3. As a user, I want each item to show its album grouping and item identifier, so that I can distinguish similar-looking entries.
4. As a user, I want to tap an item and open a detail screen, so that I can inspect it more closely.
5. As a user, I want the detail screen to show the full-size image and title, so that I can see the item clearly.
6. As a user, I want the detail screen to show the album identifier and item identifier, so that the data is unambiguous.
7. As a user, I want a back affordance on the detail screen, so that I can return to the list without losing my place.
8. As a user, I want to favorite an item directly from the list, so that I can mark items quickly.
9. As a user, I want to favorite an item from the detail screen, so that I can mark it while inspecting it.
10. As a user, I want favorite state to be consistent between the list and the detail screen, so that I am not confused by contradictory UI.
11. As a returning user, I want favorites to persist after restarting the app, so that my choices are not lost.
12. As a returning user, I want favorites to work offline, so that I can keep using the app without a connection.
13. As a returning offline user, I want to see previously loaded albums after restarting, so that the app remains useful without network access.
14. As an online user, I want the app to refresh the catalog automatically on launch, so that the data stays current.
15. As a user, I want to pull down to refresh, so that I can request fresh data on demand.
16. As a user with cached content, I want the list to remain visible when a refresh fails, so that a bad connection does not blank the screen.
17. As a user with cached content, I want a non-blocking stale/offline indicator when a refresh fails, so that I know the data may be old.
18. As a user with no cached content and no network, I want a clear full-screen error with retry, so that I understand what happened and can recover.
19. As a user, I want an empty state when the server legitimately returns no items, so that I do not mistake it for a crash or a bug.
20. As a user, I want retry to work without restarting the app, so that transient failures are recoverable.
21. As a user, I want my favorites preserved when the catalog refreshes, so that a refresh never erases my marks.
22. As a user, I want non-favorited items that disappeared from the server to be pruned, so that the list reflects the current catalog.
23. As a user, I want favorited items that disappeared from the server to remain available locally, so that my saved items do not vanish.
24. As a user, I want the app to handle a large catalog of roughly five thousand items smoothly, so that scrolling is not janky.
25. As a user, I want thumbnails and full-size images to be cached, so that repeated browsing does not re-download the same images unnecessarily.
26. As a user, I want the app to survive rotation without reloading the catalog or losing scroll and favorite state, so that my session is stable.
27. As a user, I want the app to recover after process death from local data, so that I can continue where I left off.
28. As a user, I want only one app icon, so that I do not see duplicate launcher entries.
29. As a user, I want the app not to crash because of network failures or malformed data, so that the app feels reliable.
30. As a user, I want meaningful error messages instead of silent blank screens, so that I can understand when something goes wrong.
31. As an accessibility user, I want images to have meaningful content descriptions, so that screen readers can describe them.
32. As an accessibility user, I want favorite controls to have clear labels and adequate touch targets, so that I can operate them reliably.
33. As a user, I want a favorite change to appear immediately, so that the interface feels responsive.
34. As a user, I want repeatedly toggling a favorite to be safe, so that the persisted state stays consistent.
35. As a user, I want to open a cached item's detail while offline, so that saved and previously loaded content remains useful.
36. As a user, I want a clear not-found state if a detail item is no longer available, so that I never see a blank detail screen.
37. As a user, I want refresh progress not to block cached content, so that I can keep browsing while data updates.
38. As a user, I want consistent English copy and formatting, so that the app feels polished.
39. As a user, I want configuration changes not to trigger duplicate network requests, so that my data and battery are not wasted.
40. As a developer, I want a domain model and repository boundary independent of Android, networking, and database details, so that I can test and replace parts easily.
41. As a developer, I want one compile-time-validated dependency injection graph, so that wiring mistakes are caught at build time.
42. As a developer, I want the network API to be fakeable while the database stays real in tests, so that behavior is verified without an emulator.
43. As a developer, I want the broken skeleton unit test replaced with meaningful behavior tests, so that the unit test task is green.
44. As a developer, I want network logging to be enabled only in debug builds, so that release builds do not log sensitive or noisy traffic.
45. As a developer, I want analytics to be interface-backed and not retain Activities, so that tests can fake it and memory leaks are prevented.
46. As a reviewer, I want a six-module Clean architecture with documented boundaries, so that the multi-module and architecture criteria are demonstrated.
47. As a reviewer, I want an architecture document that explains libraries, patterns, alternatives, and trade-offs, so that every choice is defendable in a live interview.
48. As a reviewer, I want a bug-and-trap ledger with symptoms, root causes, fixes, and proof, so that the debugging work is visible.
49. As a reviewer, I want a roadmap of planned evolutions, so that the bonus criterion is covered.
50. As a reviewer, I want release builds to be shrunk and optimized, so that performance is taken seriously.
51. As a maintainer, I want the corrected JSON endpoint and the current compile SDK preserved, so that the app targets the current data source and toolchain.
52. As a product owner, I want favorite toggles and screen views tracked as non-persisted analytics events, so that behavior is observable without storing analytics as user data.
53. As a user, I want the list to remain usable when an image fails to load, so that broken image URLs do not break the screen.
54. As a user, I want the detail screen to open from the local cache instead of refetching, so that it opens instantly and works offline.
55. As a user, I want pull-to-refresh to preserve favorites, so that refreshing never causes data loss.
56. As a user, I want the app to tolerate unknown JSON fields, so that API evolution does not crash the app.
57. As a developer, I want deterministic tests with virtual time instead of sleeps, so that the test suite is stable.

## Implementation Decisions

### Modules and dependency rule

Six Gradle modules implement a pragmatic Clean/onion architecture:

- **:app** — Android application, Hilt root, single-activity navigation host, composition root, release configuration, analytics implementation.
- **:core** — shared design-system/theme wrappers and cross-cutting contracts (including the analytics interface). It must not depend on data or feature modules.
- **:domain** — pure Kotlin/JVM. Contains the Album domain model, the repository port, the analytics port, and the use cases. It must not depend on Android, Retrofit, Room, or Compose.
- **:data** — implements the repository port using Retrofit and Room. Contains DTOs, entities, mappers, and data-source implementations. It depends on domain only.
- **:feature:albums** — list screen and its ViewModel. Depends on domain and core, never on data.
- **:feature:detail** — detail screen and its ViewModel. Depends on domain and core, never on data.

Dependencies point inward: features do not know how data is fetched or stored; they talk to domain use cases. The app module wires implementations through Hilt. This layout is chosen over a two-module setup to enforce boundaries at compile time and to demonstrate multi-modularity, and over a nine-module setup to avoid ceremony that does not add value at this scale.

### Domain vocabulary and model

- **Album** — the catalog item shown by the app; it has an item id, an album grouping id, a title, a full-size URL, and a thumbnail URL. It also carries a locally derived favorite flag for display. The remote payload calls these items by their shape (photo-like), but the assignment and product language call them albums; the term Album is kept and documented in the glossary.
- **Favorite** — a locally persisted user mark keyed by album item id. It is not part of the remote payload.
- **Catalog cache** — the locally persisted snapshot of albums.
- **Stale** — cached content shown after the most recent refresh failed.
- **Refresh** — fetching the full remote snapshot and reconciling it with the local cache.

### Repository port and use cases

The domain repository port exposes observable album streams, a suspend refresh operation, an observable album lookup by id, and an idempotent favorite setter. Refresh returns a success/failure result rather than throwing across layers. The use cases are deliberately thin: observe albums, get one album, refresh albums, and set favorite. There is no interactor-per-getter explosion; use cases exist to keep the dependency rule demonstrable and to orchestrate refresh/state behavior.

The analytics port exposes selection, screen-view, and favorite-toggle events. It is not a domain concern but a cross-cutting contract placed in core; the app provides the implementation. It does not persist events and does not hold Activity contexts.

### Networking and API contract

- Base URL: `https://leboncoin.github.io/`.
- Endpoint: `android-technical-test/technical-test.json`.
- Response: a JSON array of objects with `albumId`, `id`, `title`, `url`, and `thumbnailUrl`. The API is public, unauthenticated, and returns a full snapshot.
- Deserialization tolerates unknown keys and coerces input values; a malformed or failed response is mapped to a refresh failure, never a crash.
- HTTP logging is enabled only in debug builds.
- Images are loaded with Coil caching defaults; the fake User-Agent header from the skeleton is removed.

### Persistence and schema

Room is the single source of truth for both the catalog cache and favorites, in one database:

- **albums** — item id primary key; album grouping id; title; full-size URL; thumbnail URL.
- **favorites** — item id primary key; creation timestamp. Deliberately no cascade delete from albums, because favorites must survive pruning and must be able to retain their album rows locally.

Reads join albums with favorites to produce the domain Album with its favorite flag and are exposed as reactive streams. Favorites are separate user data, not a column overwritten by remote refreshes. DataStore was rejected because the data is relational, queryable, and needs transactional reconciliation.

### Refresh and offline behavior

- On subscription, the UI receives cached albums immediately (if any), then a refresh starts.
- Refresh is a single transaction: upsert the full remote snapshot, then delete cached albums that are absent from the snapshot and are not favorited. If refresh fails, the existing cache is left untouched.
- Favorites are never cleared by refresh; a favorited album absent from the remote snapshot remains cached so it stays available and can still be opened and unfavorited.
- There is no TTL. Data is refreshed on launch and on explicit pull-to-refresh; a successful refresh replaces the snapshot.
- Detail is served from the local cache by item id; it does not refetch from the network.
- Cache with failed refresh shows content plus a stale indicator. No cache with failed refresh shows a full-screen error with retry. A successful empty response shows an empty state.
- Refresh is idempotent and safe to retry.

### UI state and presentation

- Each ViewModel exposes one immutable `StateFlow<UiState>`; no replay-less shared flows and no global scopes.
- The list UI state is a sealed state with Loading, Content (albums, refreshing flag, stale flag), Empty, and Error. Loading is only used when there is no content yet; cached content is never replaced by a loading screen.
- The detail UI state is Loading, Content (album including favorite state), or NotFound.
- Retry is a ViewModel function, not a one-shot event channel.
- Favorite changes write to Room and are reflected through the reactive stream; the UI updates once persisted, avoiding contradictory local copies.
- Favorite writes that fail are surfaced as a non-blocking error and leave the persisted state unchanged.
- All user-facing strings live in resources, in English.
- Accessibility: meaningful image descriptions, labeled favorite controls, and adequate touch targets.

### Navigation and screen structure

- Single-activity Compose app with Navigation Compose.
- Detail is a navigation destination carrying the album item id; the id also survives process death via saved state.
- The legacy second Activity and its duplicate launcher entry are removed; the app has exactly one launcher icon.
- The list is a stable-key lazy list with cards, thumbnails, titles, album grouping, and favorite controls; pull-to-refresh is supported.
- The detail screen shows the full-size image, title, album identifier, item identifier, favorite control, and back navigation.
- Rotation and process death must not lose list scroll position, detail destination, favorites, or cached data; refresh must not run twice on rotation.

### Dependency injection and configuration changes

- Hilt with KSP is the only DI mechanism; the manual dependency containers and the Logger-passing constructor are removed.
- ViewModels are Hilt-provided and receive use cases through constructor injection.
- Time-consuming work runs on viewModelScope; no GlobalScope.
- SavedStateHandle is used where navigation arguments must survive process death.
- Compose state that must survive configuration changes uses saved-state mechanisms; ViewModels handle the rest.

### Bug and trap fixes

- Replace GlobalScope and a replay-less SharedFlow with viewModelScope and StateFlow.
- Stop swallowing exceptions; map failures to explicit UI states.
- Fix the inverted debug/release network-logging condition.
- Remove the analytics Activity leak, nullable-context no-op behavior, and SharedPreferences misuse.
- Remove the duplicate launcher Activity.
- Fix the image modifier reuse in the list item.
- Remove the incorrect "Track" label; show album grouping and item identity correctly.
- Fix or remove the missing consumer ProGuard rules reference.
- Replace the non-compiling skeleton unit test with compiling behavior tests.
- Preserve the corrected endpoint and compile SDK from the existing commit.

### Release and performance

- Release builds enable R8 code shrinking, optimization, and resource shrinking, with keep rules for Hilt, Room, kotlinx.serialization, Retrofit, Spark, and Coil. Debug builds remain unminified for iteration speed.
- Baseline profiles, macrobenchmarks, and paging are not part of this iteration; they are recorded in the roadmap.
- The 5000-item catalog is rendered with a stable-key lazy list and cached images; no full-payload recomposition on favorite toggles.

### Documentation, git, and verification

- Deliverable documents: an architecture document covering choices, patterns, libraries, alternatives, and trade-offs; a bug/trap ledger with symptom, root cause, fix, and proof; a roadmap of evolutions; a glossary; two ADRs (offline-first Room strategy and module boundaries); and a README quick start.
- Every implemented decision must be explainable and defensible in a live interview; the documentation records the alternatives rejected and why.
- Work is committed to `main` with small, conventional commits. No push without explicit approval.
- Verification split: the agent runs the JVM unit-test task and debug/release build tasks and keeps them green; the candidate performs installation, release validation, and end-to-end manual smoke testing.

## Testing Decisions

A good test exercises external behavior through a seam and asserts observable outcomes, not implementation details. Concretely: assertions on emitted UI-state sequences, repository results, and database-visible data; no reflection on private members, no verifying internal call counts, no mocking the database, and no reliance on wall-clock sleeps.

Two seams are used, one new and one existing:

1. **New highest seam — the domain repository port.** Feature ViewModel tests construct the real thin use cases with a hand-written fake repository backed by state flows and refresh outcomes. This tests the highest behavior (user-visible state) without Compose, Android, the database, or the network.
2. **Existing seam — the network API service.** Data-layer tests run the real repository implementation with a fake API service and a real in-memory Room database under Robolectric. This covers cache-first emission, full-snapshot refresh, pruning, favorite retention, favorite persistence, and failure fallback against real SQL and schema.

The DAO is not mocked and there are no separate DAO-only tests; it is exercised through the repository seam. There are no Compose UI or navigation instrumentation tests; UI rendering and navigation are covered by build/launch and manual smoke testing.

Modules covered:

- **feature:albums** — initial loading, cached content emission, refresh success/failure, stale-with-cache, empty, error-without-cache, retry, favorite toggle reflected in state, no duplicate refresh on re-subscription.
- **feature:detail** — content from cache, missing item not-found, favorite toggle consistency.
- **data** — cache-first emission, refresh upsert, pruning of absent non-favorites, retention of absent favorites, failed refresh leaves cache intact, favorite set/clear persistence, joined favorite state, DTO/entity mappings.
- **domain** — use-case behavior is exercised through the feature tests; no Android dependencies.

Frameworks: JUnit 4, kotlinx-coroutines-test (virtual time), Turbine for flow assertions, Robolectric for Room on the JVM, and hand-written fakes. MockK is intentionally not used for the reasons above.

Prior art: the only existing tests are an example unit test and a skeleton `AlbumsViewModelTest` that cannot compile (wrong constructor and a `value` access on a `SharedFlow`). The skeleton test will be replaced, not patched. There are no data-layer tests today.

## Out of Scope

- A favorites-only screen, favorites filter, or favorites tab (roadmap).
- Search, sorting, and pagination.
- French localization (`values-fr`).
- Baseline profiles, macrobenchmarks, and startup tracing.
- Crash reporting, a real analytics backend, or persistent analytics.
- Deep links, remote configuration, feature flags, and an endpoint override mechanism beyond the fixed public URL.
- Offline write synchronization; the remote catalog is read-only.
- Compose UI instrumentation tests, screenshot tests, and navigation tests.
- CI/CD setup, release signing, and pushing the repository.
- Installation and release validation, owned by the candidate.
- Backend/API changes.
- Custom dark-theme design, tablet-specific layouts, and additional screens.
- Multi-context domain documentation; this repo is single-context.

## Further Notes

- The remote dataset is a full snapshot of 5000 items across 100 album groupings, roughly 1 MB, with non-null titles and URLs pointing at `placehold.co`. No pagination or authentication is available; the full snapshot is fetched and persisted.
- The black screen reported during development was caused by the stale endpoint combined with swallowed network errors; the endpoint and compile SDK fix is already committed. The remaining silent-failure behavior is fixed by this spec's explicit UI states.
- Environment caveat: the machine's default `JAVA_HOME` points at JDK 8 while the Android Gradle Plugin requires JDK 17+. Command-line builds must use Android Studio's bundled JBR; the candidate manages the toolchain.
- The app's minimum API remains 24 and compile SDK is 36.
- Assumptions: item ids are stable identifiers; the API returns the complete catalog on every call; favorites are keyed by item id; the app is single-user and local-only.
- Risks: R8 keep rules around Spark/Coil/Hilt/Room need verification; Robolectric and in-memory Room add first-run download time; rendering 5000 items requires stable keys and image caching; Spark design-system APIs may need explicit opt-ins.
- The candidate requires every decision to survive a live interview; the architecture document and ADRs will record the alternatives rejected, not just the chosen option.
- Setup files (`AGENTS.md`, issue-tracker config, domain-doc rules, triage labels) have been added but are not yet committed. The endpoint/compile-SDK commit is local and not pushed.
