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
# This file therefore adds only the keeps for mechanisms app/library code in
# this project controls directly:
#
# --- kotlinx.serialization (defense in depth alongside :data consumer rules)
-dontnote kotlinx.serialization.**

# --- Retrofit -------------------------------------------------------------------
# Generic signatures are needed to resolve suspend return types such as
# List<AlbumDto> when Retrofit creates the service implementation.
-keepattributes Signature, InnerClasses, EnclosingMethod

# --- Spark icons ------------------------------------------------------------------
# Icon accessors are the design system's entry points used by :core and the
# feature screens; keep the holder so icon references survive shrinking.
-keep class com.adevinta.spark.icons.SparkIcons { *; }

# --- Coil ---------------------------------------------------------------------------
# Coil's singleton image loader is the Compose components' default loader.
-keep class coil3.SingletonImageLoader { *; }
-dontnote coil3.**
