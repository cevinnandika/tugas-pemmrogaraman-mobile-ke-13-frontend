# Pertahankan DTO @Serializable saat R8 aktif di Release Build
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.example.tugaspertemuan13_122.data.**$$serializer { *; }
-keepclassmembers class com.example.tugaspertemuan13_122.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.example.tugaspertemuan13_122.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}
