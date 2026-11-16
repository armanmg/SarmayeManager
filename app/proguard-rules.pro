# Keep serialization models for backup/restore
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class ir.sarmaye.manager.data.backup.**$$serializer { *; }
-keepclassmembers class ir.sarmaye.manager.data.backup.** {
    *** Companion;
}
