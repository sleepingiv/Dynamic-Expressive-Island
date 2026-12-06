# Expressive Dynamic Island — Release R8 & ProGuard Hardening Rules

# Preserve stack trace line numbers for Play Console diagnostics
-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep Application, Activities, and Android System Services
-keep class com.example.IslandApplication { *; }
-keep class com.example.MainActivity { *; }
-keep class com.example.service.** { *; }

# Keep Moshi models, generated JsonAdapters, and enum constants for DataStore & JSON Backup/Restore
-keep @com.squareup.moshi.JsonClass class * { *; }
-keep class com.example.model.** { *; }
-keepclassmembers enum com.example.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keep class com.example.data.IslandPaletteMigrationAdapter { *; }
-keep class com.example.data.IslandDesignStyleAdapter { *; }
-keepclassmembers class * {
    @com.squareup.moshi.FromJson <methods>;
    @com.squareup.moshi.ToJson <methods>;
}
-keep class * extends com.squareup.moshi.JsonAdapter {
    public <init>(com.squareup.moshi.Moshi);
    public <init>(com.squareup.moshi.Moshi, java.lang.reflect.Type[]);
}

# Kotlin metadata & reflection required by Moshi KotlinJsonAdapterFactory fallback
-keep class kotlin.Metadata { *; }
-dontwarn kotlin.reflect.**
-dontwarn okio.**
-dontwarn javax.annotation.**

# ViewModel constructors invoked by ViewModelProvider
-keepclassmembers class * extends androidx.lifecycle.AndroidViewModel {
    public <init>(android.app.Application);
}
