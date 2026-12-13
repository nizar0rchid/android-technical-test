# App-level R8/ProGuard rules for the release build.
#
# Library modules ship their own consumer rules, which are applied on top of
# this file. Verified against the published AARs for this project:
#   - Hilt (hilt-android): ships keeps for @EntryPoint types, whose reflective
#     cast in EntryPoints.get() must survive. The generated components and
#     Hilt_MainActivity superclass are referenced directly by generated code
#     and by the Application/Activity entry points declared here.
#   - Room (room-runtime): ships `-keep class * extends RoomDatabase`, which
#     preserves the generated AlbumDatabase_Impl discovered by name
#     convention. Entity/row keeps live in :data's consumer-rules.pro.
#   - Spark: ships a consumer rules file documenting that no keeps are
#     required; Spark components are Compose APIs referenced from call sites,
#     so R8 keeps the reachable ones. A blanket keep would defeat shrinking.
#   - Coil: requires no ProGuard rules (per Coil docs); image loaders are
#     built through Coil's own builder/singleton code paths, not reflection
#     from app code.
#
# This file therefore adds no blanket keeps of its own: the reflection-bound
# types owned by this project (serialization DTOs, Room entities, the Retrofit
# service and its generic signatures) are kept by :data's consumer-rules.pro,
# which R8 applies to every consumer build. The rules below only silence
# library notes. Spark/Coil entry points are reached from call sites, so R8
# keeps the reachable components without any -keep (verified in the mapping
# output; see docs/BUGS.md B-12).
-dontnote kotlinx.serialization.**
-dontnote coil3.**
