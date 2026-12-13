# 01: Six-module foundation and domain contract

**Milestone:** M1 — Foundation and list

**What to build:** A buildable six-module Clean architecture foundation and the pure domain contract that the rest of the implementation will use. The existing app keeps its current user-visible behavior; this ticket removes architectural blockers rather than adding features.

Create `:core`, `:domain`, `:data`, `:feature:albums`, and `:feature:detail` alongside `:app`, with the dependency rule from the spec. `:domain` is pure Kotlin/JVM and contains the `Album` model, the `AlbumRepository` port, the four use cases, and the refresh outcome. `:data` depends only on `:domain`; features depend on `:domain` and `:core`; `:app` is the composition root. Add the shared dependency/tooling setup needed by later tickets: Hilt/KSP, Room/KSP, Compose, Navigation, Retrofit/serialization, Coil, and the JVM test stack.

Delete the non-compiling skeleton ViewModel test and replace it with domain use-case tests built through a hand-written fake repository. The legacy list may remain wired to the old network path in this ticket.

**Blocked by:** None (can start immediately)

**Status:** resolved

- [x] All six modules resolve from Gradle settings and have the intended compile dependencies.
- [x] `:domain` has no Android, Retrofit, Room, or Compose dependency.
- [x] `Album`, `AlbumRepository`, `ObserveAlbums`, `GetAlbum`, `RefreshAlbums`, `SetFavorite`, and the refresh result are defined in domain vocabulary.
- [x] Domain use-case tests use a hand-written fake repository and pass with virtual time where needed.
- [x] The previous non-compiling skeleton test is gone.
- [x] `:app:assembleDebug` and `testDebugUnitTest` are green; no user-visible behavior changes.

## Comments

Resolved in `3294bc8`, merged into `album-catalog` at `61639d0`.
