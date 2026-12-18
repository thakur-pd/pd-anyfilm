# ProGuard / R8 Rules for Pd AnyFilm

# Preserve line numbers and source files for clean crash logs
-keepattributes SourceFile,LineNumberTable
-keepattributes Signature,InnerClasses,EnclosingMethod
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,AnnotationDefault

# 1. Core App & Crash Diagnostic Entrypoints
-keep class com.example.PdAnyFilmApplication { *; }
-keep class com.example.CrashReportActivity { *; }
-keep class com.example.util.SecurityGuard { *; }

# 2. Moshi & Data Models
-keep class com.example.data.model.** { *; }
-keep class com.squareup.moshi.** { *; }
-keepclassmembers class * {
    @com.squareup.moshi.Json *;
    @com.squareup.moshi.JsonClass *;
}
-keep class * extends com.squareup.moshi.JsonAdapter { *; }
-keep class com.example.data.model.*JsonAdapter { *; }

# 3. Room Database & Local Cache
-keep class com.example.data.local.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }

# 4. Google Cast OptionsProvider (reflection-instantiated via AndroidManifest)
-keep class com.example.cast.** { *; }
-keep class * extends com.google.android.gms.cast.framework.OptionsProvider {
    public <init>();
    public *;
}

# 5. Local Proxy Server (LocalMovieBoxServer)
-keep class com.example.data.network.LocalMovieBoxServer** { *; }
-keep class fi.iki.elonen.** { *; }

# 6. Retrofit & OkHttp (Keep StreamResetException/ErrorCode un-unboxed for Android 5.x ART)
-dontwarn okhttp3.**
-dontwarn retrofit2.**
-keepclasseswithmembers class * {
    @retrofit2.http.* <methods>;
}
-keep class okhttp3.internal.http2.StreamResetException { *; }
-keep class okhttp3.internal.http2.ErrorCode { *; }

# 7. Coil & Media3 Reflection Constructors
-dontwarn coil.**
-dontwarn com.caverock.androidsvg.**
-dontwarn androidx.media3.**
-keepclassmembers class * implements androidx.media3.exoplayer.source.MediaSource$Factory {
    public <init>(...);
}

# 8. Kotlin & Coroutines
-dontwarn kotlin.reflect.**
-dontwarn kotlinx.coroutines.**
