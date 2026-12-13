# Architecture

## Purpose

This Android app displays a remotely published **Catalog** of **Albums**. Users can mark **Favorites** from the list and the detail screen and open a cache-backed detail screen for any album. The app is **offline-first**: the **Catalog Cache** is the source of truth for the UI, **Refresh** happens in the background, and a local copy remains usable after a restart or when the **Catalog Source** is unreachable.

The implementation is deliberately small but shaped like a production app: explicit module boundaries, inversion of dependencies, a single UI state per screen, a testable data layer, and documented trade-offs.

> **Implementation coverage.** The module graph, domain contract, Hilt graph, single-activity navigation, cache-first list, real cache-backed detail screen, favorite controls in list and detail, Room catalog/favorites tables, **Stale** content, pull-to-refresh, interface-backed analytics (debug-only implementation), R8/release shrinking, and JVM tests are implemented. Pending behavior is called out where it matters rather than implied to be complete.

## Module structure

```
:app -> :core, :domain, :data, :feature:albums, :feature:detail
:feature:albums -> :core, :domain
:feature:detail -> :core, :domain
:data -> :domain
:core -> no project modules
:domain -> no project modules
```

| Module | Responsibility | Key contents |
| --- | --- | --- |
| `:domain` | Pure business vocabulary and contracts | `Album`, `AlbumRepository` port, use cases, refresh result |
| `:data` | Adapters to the outside world | Retrofit `AlbumApiService`, DTOs, mappers, Room albums/favorites tables and DAOs, cache-first repository, Hilt data bindings |
| `:core` | Shared UI primitives and cross-cutting contracts | `FavoriteToggleButton`, `FavoriteErrorEffect`, shared favorite strings/resources, and the `AnalyticsTracker` port with typed events; depends on the Spark design system for the toggle |
| `:feature:albums` | List presentation | List screen, `AlbumsViewModel`, list UI state, list item composable with favorite toggle, stale/refresh states, pull-to-refresh, favorite-error snackbar |
| `:feature:detail` | Detail presentation | Detail screen, `DetailViewModel`, detail UI state; cache-only observation by Album ID, Loading/Content/NotFound, favorite toggle with error state, full-size image with failure fallback |
| `:app` | Composition root | `Application`, single `MainActivity`, `NavHost`, Hilt aggregation, debug-only analytics implementation binding, Coil image loader, release shrinking configuration |

Package layout:

```text
data/src/main/java/fr/leboncoin/data/
  di/          DataModule
  local/       AlbumDatabase, dao/, entity/, model/
  mapper/      DTO/entity/domain mappings
  network/     api/, model/
  repository/  AlbumRepositoryImpl

feature/albums/src/main/java/fr/leboncoin/feature/albums/
  AlbumsUiState, AlbumsViewModel, ui/

feature/detail/src/main/java/fr/leboncoin/feature/detail/
  DetailUiState, DetailViewModel, ui/

core/src/main/java/fr/leboncoin/core/
  analytics/     AnalyticsTracker port, AnalyticsEvent, NoOpAnalyticsTracker
  ui/            FavoriteToggleButton, FavoriteErrorEffect
domain/src/main/kotlin/fr/leboncoin/domain/
  model/, repository/, usecase/
```

### Dependency rule

- `:domain` depends on no project module and on no Android framework type.
- `:data` depends on `:domain`; it implements ports and owns all persistence and network types.
- `:feature:*` modules depend on `:domain` and `:core`; they never depend on `:data`, `:app`, or each other.
- `:app` may depend on every module because it is the composition root.
- `:core` does not depend on features or data.

This is enforced by Gradle dependencies, not by convention alone. See [ADR 0002](adr/0002-six-module-clean-architecture.md).

## Patterns

### Clean architecture with ports and adapters

`AlbumRepository` is defined in `:domain` and implemented by the data adapter in `:data` (Room-backed adapter). Features observe and call the port; they never see the JSON DTO, the Room entity, or the Retrofit service. The domain model is the only type crossing the boundary.

### MVVM with unidirectional data flow

Each screen has one ViewModel and exactly one immutable `StateFlow` UI state. The ViewModel exposes state and accepts user intents; the composable renders state and sends callbacks. There is no second event stream for loading or errors, so rotation and re-subscription cannot lose state.

```text
UI event -> ViewModel -> use case -> repository -> Room/network
                     <- Flow <- Flow <- Flow
```

### Repository with a local source of truth

Room is the source of truth. The network adapter writes to Room; the UI reads only from Room. This makes **Offline-first** a property of the data layer rather than a set of screen-level flags. See [ADR 0001](adr/0001-offline-first-room-cache.md).

### Use cases

`ObserveAlbums`, `GetAlbum`, `RefreshAlbums`, and `SetFavorite` are deliberately thin. They give the presentation layer a domain-only API and a natural place for orchestration. Their value is the boundary and test seam, not speculative business logic.

### Dependency injection

Hilt (with KSP) constructs the graph. ViewModels are `@HiltViewModel`, the repository and use cases are injected, and `:app` binds the analytics implementation and the data-layer implementations. Constructor injection replaces the global `Logger`, manual factories, and the unchecked factory cast.

### Single-activity navigation

`MainActivity` hosts a Navigation Compose graph:

- `albums` is the start destination.
- `detail/{albumId}` carries only the **Album ID**; the detail screen reads the **Album** from the local cache.

The second `DetailsActivity` and its duplicate `LAUNCHER` entry are removed. A single back stack, one ViewModel store, and a single set of window/theme settings avoid duplicated navigation state.

### Error modeling

The data layer returns an explicit refresh result instead of swallowing exceptions. The ViewModel maps that result into UI state:

- **Cache empty + Refresh failure** → full-screen `Error` with retry.
- **Cache present + Refresh failure** → `Content` marked **Stale**, with retry available.
- **Successful Refresh with no rows** → `Empty`.
- **Successful Refresh with rows** → `Content`.

## Data flows

### Launch

1. `AlbumsViewModel` starts observing `ObserveAlbums` and invokes `RefreshAlbums`; the cache read and the refresh run concurrently.
2. Room emits the cached list. If it is empty, the UI stays `Loading` while the refresh runs; otherwise it is `Content` with `isRefreshing = true`.
3. The repository calls the **Catalog Source**, maps the snapshot, and writes it transactionally.
4. Room emits the updated list; the UI becomes `Content` with `isRefreshing = false`.
5. If the refresh fails and cache exists, the UI remains `Content` with `isStale = true`; if no cache exists, it becomes `Error`.

The network is never on the critical path for display, so a slow or failed refresh does not block the cached experience.

### Pull to refresh and retry

Both pull-to-refresh and the error retry call the same `RefreshAlbums` use case. The ViewModel ignores duplicate calls while a refresh job is active, and `isRefreshing` reflects that state. A retry from `Error` transitions to `Loading` until it succeeds or fails again.

### Favorite toggle (list and detail)

Both screens render the shared `:core` `FavoriteToggleButton` and call `SetFavorite(albumId, isFavorite)`, which writes to the `favorites` table. The UI is not optimistic: the heart state changes only when Room re-emits the joined `Album`, so the list and detail screens converge on the same persisted state without manual synchronization. A failed write sets `favoriteError` on the current `Content` state; the shared `FavoriteErrorEffect` consumes it immediately and shows a non-blocking snackbar, leaving the persisted state unchanged. A successful write clears the error flag.

### Detail

`DetailViewModel` observes `GetAlbum(albumId)` from Room:

- A cached row produces `Content` with the full-size image (with an "Image unavailable" fallback that does not break the layout), title, album grouping, and item ID.
- A missing row — or a missing Album ID argument — produces `NotFound`, never a blank screen.
- The initial read produces `Loading` until Room answers.

Only the **Album ID** travels through navigation; the screen never depends on an in-memory object that can be lost on process death.

## Persistence

Two tables in one Room database:

| Table | Purpose | Key columns |
| --- | --- | --- |
| `albums` | Replaceable snapshot of the **Catalog** | `id` (PK), `album_grouping_id`, `title`, `url`, `thumbnail_url` |
| `favorites` | User-owned marks | `album_id` (PK), `favorited_at` |

Reads join `albums` to `favorites`. There is no cascading foreign key from `favorites` to `albums`: a **Favorited Album** must remain readable even when the latest remote snapshot no longer contains it.

### Refresh reconciliation

A refresh runs in a Room transaction:

1. Upsert every **Album** in the remote snapshot.
2. Delete cached albums that are absent from the snapshot **and** are not **Favorited**.
3. Leave the `favorites` table untouched.

This is the key asymmetry: remote data is disposable, user data is not. It also means a **Favorite** can outlive the remote row and still open on the detail screen.

There is no TTL and no scheduled background sync. Refresh runs on launch and on explicit pull/retry. With a cache-first UI, the cost of always asking is low, and a TTL would add clock/state complexity while hiding updates.

## UI state

The list contract:

- `Loading`
- `Empty(isRefreshing)`
- `Content(albums, isRefreshing, isStale, favoriteError)`
- `Error`

`Loading` is only the first load with no content. An empty successful snapshot stays `Empty` while a pull-to-refresh runs, showing the refresh indicator instead of falling back to `Loading`. Cached `Content` keeps `isStale = true` during a retry after a failed refresh; the flag clears only when a refresh succeeds. `favoriteError` is set only on a failed favorite write and cleared on success (or when consumed by the snackbar effect); it never fakes a successful toggle.

The detail contract:

- `Loading`
- `Content(album, favoriteError)` — the favorite flag itself lives on `Album.isFavorite`; `favoriteError` is the transient, non-blocking favorite-write failure for this screen.
- `NotFound`

UI models contain only display-ready fields. DTOs and Room entities never reach Compose. `LazyColumn` items use stable **Album IDs** as keys.

## Configuration changes and process death

- ViewModels survive configuration changes through the ViewModel store; `StateFlow` replays the latest state to a new collector.
- Room survives process death. On recreation the cache is re-read before any refresh completes.
- The selected **Album ID** is in the navigation back stack and therefore in `SavedStateHandle`; no album object is passed through an Intent.
- No `GlobalScope`, no application-held Activity, and no static mutable state are used for screen loading.

## Libraries and rationale

| Concern | Choice | Alternatives considered | Why |
| --- | --- | --- | --- |
| Language/async | Kotlin 2.2, coroutines, Flow | Java, RxJava | Structured concurrency, cancellation that follows the ViewModel lifecycle, first-class Compose support |
| UI | Jetpack Compose + Compose BOM + Spark 1.4 | XML views, Material 3 only | Spark is the existing leboncoin design system; Compose keeps state and UI close and avoids duplicate view binding |
| Navigation | Navigation Compose | Fragments, multiple Activities | Single back stack, argument handling, and process-death support without a second Activity |
| DI | Hilt + KSP | Koin, manual factories | Compile-time graph validation, Android lifecycle scopes, ViewModel integration; Koin defers errors to runtime and manual wiring does not scale |
| Persistence | Room + KSP | DataStore, file cache, SQLDelight | Relational joins, reactive queries, transactions, migrations; see ADR 0001 |
| Network | Retrofit 3 + OkHttp + kotlinx.serialization | Ktor, Moshi, Gson | Already present, small surface, explicit DTO mapping, type-safe serialization without reflection |
| Images | Coil 3 | Glide, Picasso | Compose-first API, memory/disk caching, existing dependency |
| Tests | JUnit4, coroutines-test, Turbine, Robolectric | MockK, instrumentation-first | Fast JVM feedback; fakes keep tests readable; Robolectric exercises real Room without an emulator |
| Debug tooling | LeakCanary | Manual leak checks | Already present and useful while replacing Activity-held analytics |
| Release hardening | R8 + resource shrinking | No shrinking; baseline profiles now | Smaller artifact and obfuscation with verified keeps (see `app/proguard-rules.pro` and `:data` consumer rules); baseline profiles need device measurement and are deferred |

## Testing strategy

| Layer | Test style | Seam |
| --- | --- | --- |
| Use cases | JVM unit tests with a hand-written fake repository | `AlbumRepository` port |
| ViewModels | JVM unit tests with a fake repository, coroutines-test, Turbine | `AlbumRepository` port |
| Repository/data | JVM tests with a fake `AlbumApiService` and real in-memory Room | Existing service interface + Room |
| DAO | Exercised through repository tests | Real Room, no DAO-only mocks |
| Cross-screen consistency | JVM test driving list and detail ViewModels over one shared fake repository | `AlbumRepository` port |
| Analytics | JVM tests with a fake tracker at the ViewModel seam; impl tests for debug-only logging | `AnalyticsTracker` port |
| Compose UI | Not automated in this iteration | Manual smoke + roadmap |

The two seams are intentional. The fake repository proves screen behavior without Android; the fake API plus real Room proves mapping, reconciliation, favorite survival, and stale/error branches. MockK is not used because hand-written fakes make the contract explicit and the tests easier to defend.

## Performance

- 5000 lightweight rows are handled by `LazyColumn` with stable keys; only visible items compose.
- Room queries run off the main thread; network and mapping run on `Dispatchers.IO`.
- Coil requests the thumbnail size rather than the full image for list rows, with memory and disk caching.
- The payload is about 1 MB; a full snapshot refresh is acceptable. Paging is deferred with an explicit trigger (roughly >10k rows or a visibly slow first load).
- Release builds enable R8 minification and resource shrinking. Reflection-dependent types (kotlinx.serialization DTOs/serializers, Room entities and the generated database, the Retrofit service) are kept via `:data` consumer rules and app rules, verified in the R8 mapping/seeds output; Hilt/Room/Spark/Coil ship their own consumer rules or need none beyond reachable call sites (see `app/proguard-rules.pro`).
- HTTP logging is enabled only in debug builds.

## Security and privacy

- The app reads public, read-only data over HTTPS; there are no credentials or tokens.
- No personal data is stored; the **Favorites** table contains only **Album IDs** and timestamps.
- Analytics events (screen views, album selection, successful favorite toggles) go through the `:core` `AnalyticsTracker` port. The `:app` implementation only logs in debug builds: it holds no Activity/Context and persists nothing. No real analytics backend is bound in this iteration (roadmap), and failed favorite writes are not tracked as successful toggles.
- Only the launcher Activity is exported. The removed `DetailsActivity` had a second exported launcher entry.
- Release logs are quiet; debug logs are not shipped.

## Decision log

| Decision | Alternatives | Why |
| --- | --- | --- |
| Room cache as the UI source of truth | Network-only, DataStore, file cache | Offline requirement, relational reconciliation, reactive reads; ADR 0001 |
| Six modules with inward dependencies | Two modules, one module, nine modules | Compile-time boundaries with proportionate ceremony; ADR 0002 |
| Single Activity + Navigation Compose | Second Activity for detail | One back stack and one ViewModel store; removes duplicate launcher and Intent plumbing |
| Cache-first, always refresh, no TTL | TTL, refresh only on manual action | Fresh data without blocking cached UI; avoids TTL state and hidden staleness |
| Separate favorites table, no cascade | Boolean column on the album row, cascading delete | Favorites are user data and must survive snapshot replacement |
| One `StateFlow` per screen | `SharedFlow` for events, multiple state streams | Replay after rotation, atomic UI state, no lost errors |
| Hilt over manual DI | Koin, manual factories | Compile-time validation, scoped ViewModels, standard Android integration |
| JVM-only automated tests | Instrumentation/Compose tests | Fast, deterministic feedback within the timebox; gaps are explicit in the roadmap |
| R8 before release, baseline profiles later | No shrinking, baseline profiles now | Meaningful size/obfuscation win without device lab setup; keeps verified against each library's shipped consumer rules plus this project's reflection-dependent types |
| No paging this iteration | Paging 3 immediately | 5000 simple rows do not justify the added complexity; explicit growth trigger recorded |
| Keep "Album" vocabulary | Rename to Photo/Track | Product language and assignment use Album; the misleading "Track" chip is removed |

## Interview defense

**Why six modules?** They demonstrate and enforce the architectural boundaries the assignment evaluates: features cannot reach into DTOs or Room, the domain stays pure, and tests can target each layer. A two-module app would pass the build but not prove the boundary.

**Why not one module?** A single module makes every dependency legal; package rules are only social conventions. The cost of six modules here is Gradle boilerplate, not distributed-system complexity.

**Why Room instead of DataStore?** DataStore stores values, not a relational snapshot with joins and transactional replacement. The catalog/favorites model is naturally relational, and Room gives reactive reads and migrations.

**Why a separate favorites table instead of a boolean column?** A boolean would be wiped or overwritten by the next remote snapshot. Favorites are user-owned and must survive refresh, remote disappearance, and pruning. The absence of a cascade is deliberate.

**Why always refresh instead of a TTL?** Cache-first makes refresh non-blocking, so there is little UX cost to asking on launch. A TTL adds clock state and still cannot guarantee freshness; if the request fails, the UI already has a **Stale** state.

**Why no Paging 3?** 5000 small rows are cheap for `LazyColumn`, and a full snapshot simplifies reconciliation. Paging would add a remote mediator and change the source-of-truth model. The roadmap defines the trigger for revisiting it.

**Why single Activity?** It gives one back stack, one ViewModel store, and one window/theme configuration. The starting code's second `DetailsActivity` had a duplicate launcher entry and no data handoff, which is a symptom of Activity-per-screen drift.

**Why Hilt rather than Koin or manual DI?** Hilt validates the graph at compile time and integrates with Android and ViewModels. Koin is pleasant but defers missing bindings to runtime; manual factories already caused an unchecked cast in the starting code.

**Why only JVM tests?** The domain/repository/view-model seams cover the risky logic without emulator flakiness. Compose UI and navigation tests are valuable but were explicitly deferred; the gap is documented rather than hidden.

**Why keep the name Album if the JSON is photos?** Album is the product and assignment vocabulary, and renaming would ripple through the API contract for no user benefit. The incorrect "Track #id" label is removed; "Album Grouping" and "Album ID" are kept distinct in the glossary.

**Why use cases if they are thin?** They keep the presentation layer on a domain-only API and give a stable test seam. If a use case grows orchestration, it already has a home; if the app stays this small, the indirection cost is a few lines.

## Known limitations and risks

- Favorite write failures are surfaced as a transient snackbar from each screen's `Content` state; if the album disappears (`NotFound`) while a favorite error is pending, the error is dropped rather than replayed.
- No Compose UI or navigation automation; manual smoke testing covers the end-to-end path, and process-death restoration is covered by the navigation argument + Room design rather than an explicit automated test.
- No favorites-only screen/filter; toggles exist in list and detail, and a favorites-only browse view remains a roadmap item.
- English-only resources; French localization and RTL are planned.
- No baseline profiles, Macrobenchmark, or CI pipeline yet.
- Analytics is debug-logging only; binding a real provider (and crash reporting) remains a roadmap item behind the same seam.
- The shrunk release artifact's runtime behavior is covered by manual smoke testing rather than an automated shrunk-build test.
- The **Catalog Source** is a full 1 MB snapshot; if it grows substantially or gains server-side filtering, the refresh and paging design must be revisited.
- Robolectric may download Android runtime artifacts on the first test run; subsequent runs are offline-capable.
- The release artifact still needs a signing/release pipeline before distribution.

## Documentation map

- [Bug and trap ledger](BUGS.md): starting-state defects, root causes, corrections, verification.
- [Roadmap](ROADMAP.md): deferred work with triggers.
- [Glossary](../GLOSSARY.md): product vocabulary.
- [ADR 0001](adr/0001-offline-first-room-cache.md): Room as the local source of truth.
- [ADR 0002](adr/0002-six-module-clean-architecture.md): module boundaries.
