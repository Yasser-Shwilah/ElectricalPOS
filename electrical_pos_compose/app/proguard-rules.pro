# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-keep class okhttp3.** { *; }

# Keep Glasmio shaders & reflection/JNI safe
-keep class io.github.neoruaa.glasmio.** { *; }
-dontwarn io.github.neoruaa.glasmio.**

# Keep Android org.json & Kotlin coroutines
-keepclassmembers class * implements java.io.Serializable { *; }
