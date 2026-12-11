# Room entities and database metadata are accessed through generated code and annotations.
-keep class com.mashal.daybook.database.** { *; }

# Preserve generic signatures and runtime annotations used by Kotlin/Android libraries.
-keepattributes Signature,*Annotation*,InnerClasses,EnclosingMethod

# Keep Kotlin metadata for libraries that inspect Kotlin declarations at runtime.
-keep class kotlin.Metadata { *; }
