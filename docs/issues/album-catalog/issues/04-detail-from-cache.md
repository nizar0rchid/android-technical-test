# 04: Detail screen from the local cache

**Milestone:** M3 — Detail and favorites

**What to build:** Turn the navigation placeholder into a real detail destination backed entirely by the local cache. The screen observes the album id from saved navigation state, shows Loading, Content, or NotFound, and renders the full-size image, title, album grouping, and item id with back navigation. It must never refetch the album from the network.

The destination survives process death via saved state. A missing album id or an album no longer available produces a clear NotFound state, never a blank screen. Image descriptions are meaningful and image failures do not break the layout.

**Blocked by:** 02 (navigation shell) and 03 (local cache)

**Status:** resolved

- [x] Detail is a single-activity navigation destination carrying only the album id.
- [x] Detail reads from the cache, not the network; opening is instant and works offline.
- [x] Loading, Content, and NotFound are covered; a missing album never renders a blank screen.
- [x] The screen shows full-size image, title, album grouping, item id, and back navigation.
- [x] Detail survives process death with the correct album id.
- [x] Detail ViewModel tests cover Content and NotFound through the fake repository seam.

## Comments

Resolved with the detail/favorites slice: `DetailViewModel` observes `GetAlbum` from Room by the `SavedStateHandle` album id (`DetailViewModel.ALBUM_ID_ARGUMENT`), shows Loading/Content/NotFound, and renders the full-size image with an "Image unavailable" fallback. Result: 41 JVM tests green, `:app:assembleDebug` green.
