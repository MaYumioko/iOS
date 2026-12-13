# Keep kotlinx.serialization generated serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.radiationsafety.quiz.model.**$$serializer { *; }
-keepclassmembers class com.radiationsafety.quiz.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.radiationsafety.quiz.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
