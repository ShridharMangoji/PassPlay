# PassPlay ProGuard / R8 Rules

# Keep Room entities, DAOs and generated database implementations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Keep Google Play Billing classes
-keep class com.android.vending.billing.** { *; }
-keep class com.android.billingclient.api.** { *; }

# Keep Google Mobile Ads and UMP classes
-keep public class com.google.android.gms.ads.** { *; }
-keep public class com.google.ads.** { *; }
-keep class com.google.android.ump.** { *; }

# Keep Google Play Review classes
-keep class com.google.android.play.core.** { *; }
-dontwarn com.google.android.gms.common.annotation.NoNullnessRewrite

# Keep Kotlin coroutines and data models
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}
-keepattributes Signature, InnerClasses, EnclosingMethod, SourceFile, LineNumberTable
