# Architecture

## Purpose

This Android app displays a remotely published **Catalog** of **Albums**, lets people mark **Favorites**, and opens a detail screen. It is **offline-first**: the **Catalog Cache** is the source of truth for the UI, **Refresh** happens in the background, and a local copy remains usable after a restart or when the **Catalog Source** is unreachable.

The implementation is deliberately small but shaped like a production app: explicit module boundaries, inversion of dependencies, a single UI state per screen, a testable data layer, and documented trade-offs.

> **Delivery status (M2).** The module graph, domain contract, Hilt graph, single-activity navigation, cache-first list, Room catalog/favorites tables, **Stale** content, pull-to-refresh, and JVM tests are implemented. Detail is still a placeholder, favorite controls are not wired, and analytics/R8 are scheduled for M3-M4. The sections below describe the target architecture; the milestone table records the current deviations.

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
| `:core` | Reserved boundary for shared UI and cross-cutting contracts | No production sources at M2; Spark is consumed directly by the feature and app modules until shared wrappers are extracted |
| `:feature:albums` | List presentation | List screen, `AlbumsViewModel`, list UI state, list item composable, stale/refresh states, pull-to-refresh |
| `:feature:detail` | Detail presentation | Detail screen, `DetailViewModel`, detail UI state (M3; currently a manifest-only module and a placeholder route in `:app`) |
| `:app` | Composition root | `Application`, single `MainActivity`, `NavHost`, Hilt aggregation, analytics implementation (M4), Coil image loader |

Package layout at M2:

```text
data/src/main/java/fr/leboncoin/data/
  di/          DataModule
  local/       AlbumDatabase, dao/, entity/, model/
  mapper/      DTO/entity/domain mappings
  network/     api/, model/
  repository/  AlbumRepositoryImpl

feature/albums/src/main/java/fr/leboncoin/feature/albums/
  AlbumsUiState, AlbumsViewModel, ui/

feature/detail/  manifest only; placeholder route lives in :app
core/            Android library with no production sources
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

### Delivery milestones

| Milestone | Scope | Status |
| --- | --- | --- |
| M1 | Six modules, domain contract, Hilt, single-activity navigation, list states, bug fixes, JVM tests | Complete (`00eadcb`) |
| M2 | Room catalog cache, offline-first refresh, stale state, pull-to-refresh | Complete (`b7e9831`, review fixes `07596fd`) |
| M3 | Cache-backed detail, favorites in the list and detail | Next |
| M4 | Analytics, accessibility polish, R8/release hardening, final docs | Planned |

Current M2 deviation: detail is a placeholder route in `:app`, favorite controls are only persisted through the repository and not exposed in the list/detail UI, and analytics/R8 are not implemented. These are milestone boundaries, not the final design.

## Patterns

### Clean architecture with ports and adapters

`AlbumRepository` is defined in `:domain` and implemented by the data adapter in `:data` (network-backed at M1, Room-backed from M2). Features observe and call the port; they never see the JSON DTO, the Room entity, or the Retrofit service. The domain model is the only type crossing the boundary.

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

### Favorite toggle (M3 target)

`SetFavorite(albumId, favorited)` writes to the `favorites` table. Once wired in M3, the list and detail screens both observe Room, so the heart state and any favorite-dependent UI update without manual synchronization between screens.

### Detail (M3 target)

`DetailViewModel` observes `GetAlbum(albumId)` from Room:

- A cached row produces `Content`.
- A missing row produces `NotFound`.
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
- `Content(albums, isRefreshing, isStale)`
- `Error`

`Loading` is only the first load with no content. An empty successful snapshot stays `Empty` while a pull-to-refresh runs, showing the refresh indicator instead of falling back to `Loading`. Cached `Content` keeps `isStale = true` during a retry after a failed refresh; the flag clears only when a refresh succeeds.

The detail contract:

- `Loading`
- `Content(album, isFavorited)`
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
| Release | R8 + resource shrinking | No shrinking; baseline profiles now | Smaller artifact and obfuscation; baseline profiles need device measurement and are deferred |

## Testing strategy

| Layer | Test style | Seam |
| --- | --- | --- |
| Use cases | JVM unit tests with a hand-written fake repository | `AlbumRepository` port |
| ViewModels | JVM unit tests with a fake repository, coroutines-test, Turbine | `AlbumRepository` port |
| Repository/data | JVM tests with a fake `AlbumApiService` and real in-memory Room | Existing service interface + Room |
| DAO | Exercised through repository tests | Real Room, no DAO-only mocks |
| Compose UI | Not automated in this iteration | Manual smoke + roadmap |

The two seams are intentional. The fake repository proves screen behavior without Android; the fake API plus real Room proves mapping, reconciliation, favorite survival, and stale/error branches. MockK is not used because hand-written fakes make the contract explicit and the tests easier to defend.

## Performance

- 5000 lightweight rows are handled by `LazyColumn` with stable keys; only visible items compose.
- Room queries run off the main thread; network and mapping run on `Dispatchers.IO`.
- Coil requests the thumbnail size rather than the full image for list rows, with memory and disk caching.
- The payload is about 1 MB; a full snapshot refresh is acceptable. Paging is deferred with an explicit trigger (roughly >10k rows or a visibly slow first load).
- Release builds enable R8 and resource shrinking. The release variant is assembled and manually smoke-tested because shrinking rules are a common source of production-only failures.
- HTTP logging is enabled only in debug builds.

## Security and privacy

- The app reads public, read-only data over HTTPS; there are no credentials or tokens.
- No personal data is stored; the **Favorites** table contains only **Album IDs** and timestamps.
- Analytics emits event names and **Album IDs** only; it has no user identifier and no Activity reference.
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
| R8 without baseline profiles | No shrinking, baseline profiles now | Meaningful size/obfuscation win without device lab setup |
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

**Why R8 without baseline profiles?** R8 and shrinking give immediate size and obfuscation benefits. Baseline profiles require device measurement and startup benchmarking; they are a roadmap item, not a correctness prerequisite.

**Why an analytics interface if it only logs?** The seam keeps analytics out of screens and ViewModels, makes it fakeable, and prevents the starting code's Activity leak and preference misuse. Swapping in a real SDK becomes a binding change.

**Why use cases if they are thin?** They keep the presentation layer on a domain-only API and give a stable test seam. If a use case grows orchestration, it already has a home; if the app stays this small, the indirection cost is a few lines.

## Known limitations and risks

- No Compose UI or navigation automation; manual smoke testing covers the end-to-end path.
- No Favorites screen/filter yet; favorites are toggled and persisted but not browsed separately.
- English-only resources; French localization and RTL are planned.
- No baseline profiles, Macrobenchmark, or CI pipeline yet.
- R8 keep rules for Hilt, Room, Retrofit, kotlinx.serialization, Spark, and Coil must be verified in a release build; this is the most likely production-only failure.
- The **Catalog Source** is a full 1 MB snapshot; if it grows substantially or gains server-side filtering, the refresh and paging design must be revisited.
- Robolectric may download Android runtime artifacts on the first test run; subsequent runs are offline-capable.
- The release artifact still needs a signing/release pipeline before distribution.

## Documentation map

- [Specification](issues/album-catalog/spec.md): problem, user stories, decisions, testing seams, out-of-scope.
- [Implementation tickets](issues/album-catalog/issues/): task graph and current milestone status.
- [Bug and trap ledger](BUGS.md): starting-state defects, root causes, corrections.
- [Roadmap](ROADMAP.md): deferred work with triggers.
- [Glossary](../GLOSSARY.md): product vocabulary.
- [ADR 0001](adr/0001-offline-first-room-cache.md): offline-first Room cache.
- [ADR 0002](adr/0002-six-module-clean-architecture.md): module boundaries.
