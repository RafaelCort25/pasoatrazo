# Keep model types used by kotlinx.serialization when R8 is enabled.
-keepattributes *Annotation*, InnerClasses, Signature
-keepclassmembers class ** {
    @kotlinx.serialization.Serializable <fields>;
}
-keep,includedescriptorclasses class com.pasoatrazo.**$$serializer { *; }
-keepclassmembers class com.pasoatrazo.** {
    *** Companion;
}
-keepclasseswithmembers class com.pasoatrazo.** {
    kotlinx.serialization.KSerializer serializer(...);
}
