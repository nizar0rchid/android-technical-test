# Bug and trap ledger

This ledger records the defects and architectural traps found in the starting code, not just the visible crashes. The first two were fixed in commit `0cc3e4e`; M1 (merge `00eadcb`) fixed or partially fixed the foundation group; M2 added the offline cache, stale states, and persisted favorites. The remaining corrections are specified by [the specification](issues/album-catalog/spec.md) and [the architecture](ARCHITECTURE.md).

Each entry states the symptom, the root cause, the correction, and the check that prevents the bug from returning.

| ID | Area | Severity | Status |
| --- | --- | --- | --- |
| B-01 | Network endpoint | Critical | Fixed in `0cc3e4e` |
| B-02 | Build configuration | High | Fixed in `0cc3e4e` |
| B-03 | Error handling and states | Critical | Fixed in M2 |
| B-04 | ViewModel lifecycle and streams | High | Fixed in M1 |
| B-05 | Navigation and manifest | Medium | Partially fixed (M1); real detail in M3 |
| B-06 | Detail handoff | Medium | Partially fixed (M1); real detail in M3 |
| B-07 | Unit test compilation | High | Fixed in M1 |
| B-08 | HTTP logging | Medium | Fixed in M1 |
| B-09 | Analytics lifecycle | High | Partially fixed (M1); new analytics in M4 |
| B-10 | Compose modifier reuse | Medium | Fixed in M1 |
| B-11 | Domain labeling | Low | Fixed in M1 |
| B-12 | Release consumer rules | Medium | Pending (M4) |
| B-13 | Dependency wiring | High | Fixed in M1 |
| B-14 | Image request headers | Low | Fixed in M1 |
| B-15 | Missing product requirements | Critical | Partially fixed (M1-M2); detail/favorites UI in M3 |
| B-16 | Test coverage | High | Partially fixed (M1-M2); detail/analytics coverage in M3-M4 |

M1 resolution summary (`00eadcb`): fixed B-04, B-07, B-08, B-10, B-11, B-13, and B-14; partially fixed B-03, B-05, B-06, B-09, B-15, and B-16; B-12 is still pending.

M2 resolution summary (`b7e9831`; review fixes `07596fd`): B-03 is fixed by the cache-first repository and stale/refreshing/empty/error list states; B-15 now includes offline cache and persisted favorites; B-16 now includes Room repository and ViewModel coverage. Detail UI, favorite controls, analytics, and release shrinking remain for M3-M4. The per-entry Verification sections describe the final acceptance check, so partial entries still have pending checks.

## B-01 — The app called an obsolete catalog endpoint

**Symptom**: The list never populated; the screen stayed blank/black. No error was shown and no retry was offered.

**Root cause**: The network layer targeted the old `static.leboncoin.fr` URL. The assignment had moved to `https://leboncoin.github.io/android-technical-test/technical-test.json`, and the resulting failure was discarded by the empty catch path described in B-03.

**Correction**: `BASE_URL` is `https://leboncoin.github.io/` and the service requests `android-technical-test/technical-test.json`.

**Verification**: The list renders the 5000-item catalog on a clean install; a failed request now produces an explicit error state instead of a blank screen.

## B-02 — The declared compile SDK was behind the dependency set

**Symptom**: The project could not compile against the current AndroidX artifacts.

**Root cause**: The declared `compileSdk` was lower than what the resolved dependencies required.

**Correction**: `compileSdk = 36`; this is compatible with `minSdk = 24` and `targetSdk = 35`.

**Verification**: `assembleDebug` succeeds with the toolchain documented in the README.

## B-03 — Network failures were swallowed and the screen had no states

**Symptom**: A failed request produced an empty screen. There was no loading indicator, empty state, error message, retry, or stale indicator, so the failure was indistinguishable from "no data".

**Root cause**: The loading coroutine caught exceptions and did nothing. The UI had a single list stream and no state model, so it could only render "whatever arrived".

**Correction**: The data layer returns an explicit refresh result; the ViewModel exposes `Loading`, `Empty`, `Content(albums, isRefreshing, isStale)`, or `Error`. Cache + failure becomes **Stale** content; no cache + failure becomes a retryable error; a successful empty snapshot becomes `Empty`.

**Verification**: ViewModel tests cover success, failure with cache, failure without cache, and empty success. Manual airplane-mode testing covers the end-to-end behavior.

## B-04 — `GlobalScope` plus a replay-less `SharedFlow`

**Symptom**: A rotation could leave the list blank until another emission, and repeated rotations could start duplicate loads. Work continued after the ViewModel was cleared.

**Root cause**: The load was launched in `GlobalScope`, outside the ViewModel lifecycle, and results were pushed into a `MutableSharedFlow` with no replay. A new collector after configuration change received nothing; there was no single state to restore.

**Correction**: Loading runs in `viewModelScope`, the screen exposes one `StateFlow`, and the initial load is triggered once from the ViewModel rather than from a recomposing `LaunchedEffect`.

**Verification**: Rotation keeps content and does not duplicate requests; the ViewModel's coroutine is cancelled when cleared.

## B-05 — Duplicate launcher and a placeholder detail Activity

**Symptom**: Two launcher entry points appeared, and one of them opened a "WIP" screen with no real detail experience.

**Root cause**: `DetailsActivity` declared its own `MAIN`/`LAUNCHER` intent filter, copied from `MainActivity`. It was a placeholder rather than a destination in the main flow.

**Correction**: `DetailsActivity` is deleted. A single `MainActivity` hosts Navigation Compose, and detail is the `detail/{albumId}` route.

**Verification**: The manifest has exactly one exported launcher Activity; the launcher opens the album list.

## B-06 — The detail handoff carried no album identifier

**Symptom**: Even when detail was opened, it had no album to display.

**Root cause**: The list started `DetailsActivity` without extras, and the placeholder did not read an ID.

**Correction**: Navigation carries the **Album ID** as a route argument. `DetailViewModel` observes that ID from Room and renders `Content` or `NotFound`.

**Verification**: Detail tests cover found and missing IDs; manual navigation opens the selected album.

## B-07 — The unit test did not compile

**Symptom**: `testDebugUnitTest` failed before running any assertion.

**Root cause**: The test constructed `AlbumsViewModel` with the old `Logger`-based signature and read `.value` from a `SharedFlow`, neither of which matches the production API.

**Correction**: The skeleton test is replaced by behavior tests against the domain repository port, using a fake, `runTest`, and Turbine.

**Verification**: `testDebugUnitTest` compiles and passes; the test suite includes a failure path, not only a happy path.

## B-08 — HTTP logging was inverted

**Symptom**: Release builds could log network traffic while debug builds did not.

**Root cause**: The interceptor was added under `if (!BuildConfig.DEBUG)`.

**Correction**: Logging is installed only when `BuildConfig.DEBUG` is true.

**Verification**: Debug shows request logs; the release build does not.

## B-09 — Analytics held an Activity and misused preferences

**Symptom**: A long-lived app-scoped helper could retain an Activity, and analytics events were being written to `SharedPreferences` as if they were user data.

**Root cause**: `AnalyticsHelper` accepted an Activity `Context`, used a nullable context, printed events, and persisted events in preferences. It was wired through the manual dependency container and `Logger`.

**Correction**: A small analytics contract lives in `:core`; the implementation lives in `:app`, holds no Activity, uses debug-only logging, and does not persist events. ViewModels depend on the contract and tests can use a fake.

**Verification**: LeakCanary shows no retained Activity after rotation; code review confirms no `Context` in the contract and no preferences.

## B-10 — The same Compose modifier was applied twice

**Symptom**: The list item could receive duplicated padding/size constraints, making layout behavior depend on the caller.

**Root cause**: The caller-provided `modifier` was passed to both the root container and an inner image.

**Correction**: The caller's modifier is consumed once at the item root; internal sizing and clipping use separate modifiers.

**Verification**: List items render correctly with and without caller padding; the item composable has a preview.

## B-11 — "Track #id" used the wrong identifier and vocabulary

**Symptom**: The UI presented a per-item `id` as a track number, which does not exist in the data model.

**Root cause**: The label was invented during the skeleton; the source has an **Album Grouping ID** (`albumId`) and an **Album ID** (`id`), not a track number.

**Correction**: The term "track" is removed. The grouping is presented as "Album #N" using the **Album Grouping ID**, and the **Album ID** is identified as such where shown.

**Verification**: The glossary and UI use the same vocabulary; list items no longer claim a track number.

## B-12 — `consumer-rules.pro` was referenced but absent

**Symptom**: A release build could fail or ship without the shrinking rules the data library depends on.

**Root cause**: The module build file declared a consumer ProGuard file that did not exist in the module.

**Correction**: The file is added with the Retrofit/kotlinx.serialization rules needed by the data layer; app-level rules cover Hilt, Room, Spark, and Coil.

**Verification**: `assembleRelease` succeeds and a release smoke test loads the list and opens detail.

## B-13 — Manual dependency wiring and an unchecked ViewModel factory cast

**Symptom**: Wiring was global and static (`AppDependenciesProvider`, a global `Logger`), and the ViewModel factory used an unchecked cast. There was no framework-enforced graph.

**Root cause**: The starting app predated any DI setup and grew through manual providers.

**Correction**: Hilt with KSP constructs the graph. Constructor injection replaces the global logger, manual factories, and the unchecked cast; ViewModels are `@HiltViewModel`.

**Verification**: The app compiles without unchecked factory casts; swapping the repository implementation is a binding change.

## B-14 — An unnecessary custom image User-Agent

**Symptom**: Image requests carried a hand-written header that served no product purpose and could interact badly with a CDN.

**Root cause**: A custom `User-Agent` was attached to Coil requests.

**Correction**: The header is removed; Coil's defaults and OkHttp configuration are used.

**Verification**: Thumbnails and full images load from `placehold.co`.

## B-15 — Required product behavior was missing

**Symptom**: There was no persistence, no offline behavior, no favorites, and no real detail screen.

**Root cause**: The starting app only fetched a list into memory; the remaining requirements were unimplemented.

**Correction**: Room-backed **Catalog Cache**, persisted **Favorites**, offline-first startup, pull-to-refresh, stale/error handling, and a cache-backed detail screen are implemented per the specification.

**Verification**: Manual checks: load, kill, relaunch offline, refresh while offline, favorite/unfavorite, rotate, open detail, and survive process death.

## B-16 — Only an example test existed

**Symptom**: The test source set proved nothing about the app.

**Root cause**: The template's `ExampleUnitTest` remained, and the only ViewModel test did not compile.

**Correction**: Tests cover use cases, ViewModel state transitions, repository refresh reconciliation, favorite survival, stale/error paths, and mapping errors.

**Verification**: `testDebugUnitTest` passes; the suite fails if the key behaviors regress.
