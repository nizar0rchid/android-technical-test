# 02: List screen through Clean layers with Hilt

**Milestone:** M1 — Foundation and list

**What to build:** Replace the legacy list path with a complete vertical slice: the albums feature renders a list from the domain repository port, data supplies the network-backed adapter, Hilt wires the graph, and the app hosts a single-activity navigation shell. The app remains network-backed at the end of this ticket; offline cache arrives in ticket 03.

Move the list presentation into `:feature:albums` with one immutable `StateFlow` UI state covering Loading, Content, Empty, and Error. The ViewModel is Hilt-provided and uses the domain use cases. The data adapter maps DTOs to domain `Album` and implements the domain port. The list shows title, thumbnail, album grouping, and item identity; favorite controls are deferred. Pull-to-refresh and stale behavior are deferred to ticket 03.

Replace `PhotoApp`/manual dependency containers/`Logger`/factory with Hilt. Remove `DetailsActivity`, its duplicate launcher entry, and the old analytics initialization. Use one `MainActivity` with Navigation Compose and a `detail/{albumId}` route; the detail destination may be a minimal placeholder until ticket 04. Carry only the album id in navigation. Remove the fake User-Agent header, fix caller modifier reuse, remove the incorrect "Track" label, move user-facing copy to resources, and make HTTP logging debug-only. Item click analytics are deferred to ticket 06.

**Blocked by:** 01 (six-module foundation and domain contract)

**Status:** resolved

- [x] The list is rendered by `:feature:albums` using domain use cases, not DTOs or data classes.
- [x] Hilt is the only DI mechanism; manual containers, global logger, and unchecked factory are removed.
- [x] Loading, Content, Empty, and Error are observable; a failed request never produces a silent blank screen.
- [x] The app has exactly one launcher Activity and a working list-to-detail navigation shell carrying the album id.
- [x] The list item shows album grouping and item identity without a "Track" label; caller modifiers are consumed once.
- [x] Network logging is enabled only in debug; the fake image User-Agent is gone.
- [x] ViewModel behavior tests use a fake repository and cover success, empty, and failure; `testDebugUnitTest` is green.

## Comments

Resolved in `dc18f57`, merged into `album-catalog` at `00eadcb`.
