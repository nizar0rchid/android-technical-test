# 03: Offline catalog cache and resilient refresh

**Milestone:** M2 — Offline

**What to build:** Make the list offline-first. The catalog cache and favorites become real Room tables; the repository emits cached albums first, refreshes the full snapshot transactionally, prunes absent non-favorites, retains favorited rows, and leaves the cache untouched on failure. The list gains stale, refreshing, pull-to-refresh, retry, and empty behavior.

Add the cache-only, stale-cache, and favorite-retention scenarios: after a successful refresh, the app can restart with no network and still show the catalog. A failed refresh with cache shows content plus a stale indicator; with no cache it shows a retryable full-screen error. A successful empty snapshot shows Empty. Favorites survive refresh and remote disappearance at the repository level; the favorite UI is ticket 05.

The Room read model joins albums with favorites so `Album` carries its favorite flag. `SetFavorite` is idempotent and persists only the favorite mark. No TTL and no background sync.

Write data tests through the repository seam using a fake `AlbumApiService` and a real in-memory Room database under Robolectric. Write ViewModel tests through the fake repository seam. The tests must prove cache-first emission, refresh success/failure, pruning, favorite retention, favorite persistence, and no duplicate refresh on re-subscription.

**Blocked by:** 02 (list screen through Clean layers with Hilt)

**Status:** resolved

- [x] Room has albums and favorites tables; reads join them and expose a reactive domain stream.
- [x] Launch shows cached albums immediately and starts exactly one refresh; rotation does not duplicate it.
- [x] Pull-to-refresh and retry use the same idempotent refresh path.
- [x] Refresh upserts the snapshot, prunes absent non-favorites, and retains favorited rows.
- [x] Failed refresh leaves the cache intact; cache + failure shows stale content, no cache + failure shows retryable error, empty success shows Empty.
- [x] `SetFavorite` persists idempotently and survives refresh.
- [x] Repository tests use a fake API and real in-memory Room; ViewModel tests cover stale/error/retry; `testDebugUnitTest` is green.

## Comments

Resolved in `b7e9831`; code-review fixes add stale-during-retry coverage and keep mapping off Main. Result: 28 JVM tests green, `:app:assembleDebug` green.
