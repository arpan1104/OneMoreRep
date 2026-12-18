-keep class io.github.jan.supabase.** { *; }
-keep class io.ktor.** { *; }
-keep class androidx.room.** { *; }
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-keep class com.jimmyjim.ironsync.data.config.** { *; }
-keep class com.jimmyjim.ironsync.data.local.** { *; }
-keep class com.jimmyjim.ironsync.data.remote.** { *; }
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <methods>;
}
-keepclassmembers class * {
    @kotlinx.serialization.SerialName <fields>;
}
-dontwarn io.ktor.**
-dontwarn io.github.jan.supabase.**
-dontwarn org.slf4j.**
