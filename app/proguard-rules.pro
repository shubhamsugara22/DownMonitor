# Gson uses reflection to populate these fields; R8 must not rename/remove them.
-keep class com.shubham.downmonitor.data.remote.** { *; }
-keepclassmembers,allowobfuscation class com.shubham.downmonitor.data.remote.** {
    <fields>;
}

# WorkManager instantiates its generated Room database reflectively at startup.
-keep class androidx.work.impl.WorkDatabase_Impl { *; }

# Retrofit / OkHttp / Gson runtime reflection support
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-keepattributes AnnotationDefault

-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
