# Keep kotlinx.serialization DTOs and @Serializable Navigation routes
-keepattributes *Annotation*,InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.pitchpulse.ai.**$$serializer { *; }
-keepclassmembers class com.pitchpulse.ai.** {
    *** Companion;
}
-keepclasseswithmembers class com.pitchpulse.ai.** {
    kotlinx.serialization.KSerializer serializer(...);
}
