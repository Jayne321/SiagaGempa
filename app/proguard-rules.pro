# Security: Obfuscate code to prevent reverse engineering
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-flattenpackagehierarchy
-repackageclasses ''
-overloadaggressively

# Keep data classes for Serialization
-keepclassmembers class com.example.siagagempa.** {
    @kotlinx.serialization.Serializable *;
}
-keep class com.example.siagagempa.Gempa { *; }
-keep class com.example.siagagempa.BmkgResponse { *; }
-keep class com.example.siagagempa.InfoGempa { *; }

# Prevent tampering with Retrofit/OkHttp
-keepattributes *Annotation*
-keep class retrofit2.** { *; }
-keep class okhttp3.** { *; }
