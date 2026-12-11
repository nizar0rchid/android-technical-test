# 05: Favorites in the list and detail

**Milestone:** M3 — Detail and favorites

**What to build:** Expose the persisted favorites behavior on both screens. The user can favorite and unfavorite from a labeled list control and from the detail screen; the two screens reflect the same persisted state, and a restart or refresh preserves the marks. The data layer's `SetFavorite` effect is already available from ticket 03; this ticket makes it user-visible and consistent.

Toggling is idempotent and safe under repeated taps. A failed write is surfaced as a non-blocking error and leaves the persisted state unchanged. Favorite controls have clear accessibility labels and adequate touch targets.

**Blocked by:** 04 (detail screen from local cache)

**Status:** ready-for-agent

- [ ] The list and detail both expose favorite controls with accessible labels and adequate targets.
- [ ] A toggle writes through the domain use case and updates both screens from the shared reactive cache.
- [ ] Favorites survive refresh, app restart, and the remote disappearance of the album.
- [ ] Repeated toggles converge to the persisted state; a failed write is non-blocking and does not fake success.
- [ ] ViewModel tests cover list and detail toggle consistency through the fake repository seam; `testDebugUnitTest` is green.
