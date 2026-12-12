# Kids Learning Adventure — R8 / ProGuard Release Rules

# Preserve RoomDatabase constructors and generated implementations
-keepclassmembers class * extends androidx.room.RoomDatabase {
    <init>(...);
}
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# Preserve domain & common enums deserialized via valueOf(String) from Room
-keepclassmembers enum com.kidslearningadventure.domain.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keepclassmembers enum com.kidslearningadventure.core.common.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep Kotlin reflection metadata used by Coroutines / Hilt / Compose
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keep class kotlin.Metadata { *; }

# Keep Android SurfaceView callbacks
-keepclassmembers class * extends android.view.SurfaceView {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
}
