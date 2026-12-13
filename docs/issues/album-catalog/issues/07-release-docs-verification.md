# 07: Release hardening and documentation verification

**Milestone:** M4 — Polish and release

**What to build:** Make the release artifact production-shaped and bring the written records in line with the delivered code. Enable R8 code shrinking, optimization, and resource shrinking in release; add the keep rules required by Hilt, Room, kotlinx.serialization, Retrofit, Spark, and Coil; and provide the data module's missing consumer rules instead of referencing a missing file.

Run the full JVM test suite and both debug and release assembly. Update the bug ledger statuses from "Correction specified" to fixed where the implementation has landed, and verify the README, architecture document, ADRs, glossary, and spec still describe the code. Do not push.

**Blocked by:** 06 (analytics, accessibility, and UI polish)

**Status:** resolved

- [x] Release enables minification and resource shrinking with valid keep rules.
- [x] The missing consumer ProGuard file exists or is no longer referenced, without weakening the release build.
- [x] `:app:assembleDebug`, `:app:assembleRelease`, and `testDebugUnitTest` are green.
- [x] The bug ledger reflects the fixes that landed; remaining manual validation is called out explicitly.
- [x] Documentation links and decisions match the delivered implementation.

## Comments

Resolved with the release/docs slice: `:data/consumer-rules.pro` created (kotlinx.serialization, Room entities, Retrofit keeps); `:app` release enables R8 + resource shrinking with documented app-level rules in `app/proguard-rules.pro`. Keeps verified in the R8 mapping/seeds output (`AlbumDto` + serializer/companion, `AlbumDatabase_Impl`, entities, `AlbumApiService` preserved); release APK ≈2.3 MB unsigned. BUG ledger B-09/B-12/B-16 closed (all 16 entries fixed); ARCHITECTURE/README/ROADMAP updated. Remaining manual validation: runtime smoke test of the shrunk release artifact. Not pushed.
