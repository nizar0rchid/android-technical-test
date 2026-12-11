# 04: Detail screen from the local cache

**Milestone:** M3 — Detail and favorites

**What to build:** Turn the navigation placeholder into a real detail destination backed entirely by the local cache. The screen observes the album id from saved navigation state, shows Loading, Content, or NotFound, and renders the full-size image, title, album grouping, and item id with back navigation. It must never refetch the album from the network.

The destination survives process death via saved state. A missing album id or an album no longer available produces a clear NotFound state, never a blank screen. Image descriptions are meaningful and image failures do not break the layout.

**Blocked by:** 02 (navigation shell) and 03 (local cache)

**Status:** ready-for-agent

- [ ] Detail is a single-activity navigation destination carrying only the album id.
- [ ] Detail reads from the cache, not the network; opening is instant and works offline.
- [ ] Loading, Content, and NotFound are covered; a missing album never renders a blank screen.
- [ ] The screen shows full-size image, title, album grouping, item id, and back navigation.
- [ ] Detail survives process death with the correct album id.
- [ ] Detail ViewModel tests cover Content and NotFound through the fake repository seam.
