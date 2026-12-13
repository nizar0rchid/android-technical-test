# Consumer rules for :data.
#
# These rules are packaged with the library AAR and applied when an app
# shrinks code/resources. They cover the parts of this module that rely on
# reflection or on stable class/member names at runtime: kotlinx.serialization
# DTOs, Room entities/row types, and the Retrofit service interface.

# --- kotlinx.serialization ---------------------------------------------------
# Generated serializers look up companions and descriptors by name, so the
# DTOs in this module and their serializers/companions must survive shrinking
# with their names intact (rules adapted from the kotlinx.serialization docs).
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keep,includedescriptorclasses class fr.leboncoin.data.network.model.**$$serializer { *; }
-keepclassmembers class fr.leboncoin.data.network.model.**$$serializer { *** Companion; }
-keepclasseswithmembers class fr.leboncoin.data.network.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class fr.leboncoin.data.network.model.** { *; }

# --- Room ----------------------------------------------------------------------
# Room discovers the generated database implementation by class-name
# convention ("<Database>_Impl", kept by room-runtime's own consumer rules).
# Entities and the joined row type are plain field holders whose names are
# referenced by the generated DAO/database code and SQL column mappings.
-keep class fr.leboncoin.data.local.entity.** { *; }
-keep class fr.leboncoin.data.local.model.** { *; }

# --- Retrofit -------------------------------------------------------------------
# The service is an interface whose annotations are read reflectively by
# Retrofit when creating the implementation. Generic signatures must survive
# for the List<AlbumDto> return type to resolve.
-keepattributes Signature, InnerClasses, EnclosingMethod
-keep class fr.leboncoin.data.network.api.** { *; }
