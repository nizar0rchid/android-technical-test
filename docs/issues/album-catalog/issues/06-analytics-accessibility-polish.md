# 06: Analytics, accessibility, and UI polish

**Milestone:** M4 — Polish and release

**What to build:** Add the interface-backed analytics contract and finish the user-facing quality pass. Selection, screen-view, and favorite-toggle events are tracked without persisting analytics and without holding an Activity. The app implementation may log in debug; a fake implementation is usable in tests.

Complete the accessibility and copy pass: meaningful image descriptions, clear favorite control labels, adequate touch targets, stable loading/empty/error/not-found copy, and content that remains usable when an image fails. All user-facing strings live in resources and are in English. Remove any remaining skeleton behavior that contradicts the spec.

**Blocked by:** 05 (favorites in the list and detail)

**Status:** resolved

- [x] Analytics is a core contract with an app implementation; it holds no Activity, writes no preferences, and is fakeable.
- [x] Album selection, screen views, and favorite toggles emit events through the contract.
- [x] Image descriptions, favorite labels, touch targets, and state copy meet the accessibility acceptance criteria.
- [x] Image failures leave the screen usable; all user-facing copy is an English string resource.
- [x] No leftover skeleton analytics, debug logging, or placeholder copy remains.
- [x] Tests prove events are emitted through a fake; `testDebugUnitTest` is green.

## Comments

Resolved with the polish slice: `AnalyticsTracker` + typed `AnalyticsEvent`s in `:core`, debug-only `DebugAnalyticsTracker` bound in `:app`, emitted from the list/detail ViewModels (screen views on creation, selection on tap, favorite toggles only after a persisted success). Accessibility pass: loading-state descriptions, empty-state retry affordance, thumbnail failure placeholder keeping list rows usable, explicit 48dp minimum targets on favorite/back controls; all copy audited to English string resources. Result: JVM tests green, `:app:assembleDebug` green.
