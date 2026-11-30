# ===================================================================
# ProGuard / R8 Full Mode Configuration for GlassCalc
# ===================================================================

# Preserve line numbers and source file attributes for actionable crash stacktraces
-keepattributes SourceFile,LineNumberTable
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod, Exceptions
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations, AnnotationDefault

# ===================================================================
# Math Parser (mXparser - MathParser.org-mXparser)
# ===================================================================
-keep class org.mariuszgromada.math.mxparser.** { *; }
-keep interface org.mariuszgromada.math.mxparser.** { *; }
-keepclassmembers class org.mariuszgromada.math.mxparser.** { *; }
-keepclassmembers enum org.mariuszgromada.math.mxparser.** { *; }
-dontwarn org.mariuszgromada.math.mxparser.**

-keepclassmembers class org.mariuszgromada.math.mxparser.** implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}

# ===================================================================
# Room Database (Entities, DAOs, Converters & Generated Implementations)
# ===================================================================
-keep class androidx.room.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }
-keepclassmembers class * extends androidx.room.RoomDatabase { *; }
-keep class * implements androidx.room.InvalidationTracker$Observer { *; }
-keepclassmembers class * {
    @androidx.room.Entity *;
    @androidx.room.PrimaryKey *;
    @androidx.room.ColumnInfo *;
    @androidx.room.Ignore *;
    @androidx.room.Dao *;
    @androidx.room.Query *;
    @androidx.room.Insert *;
    @androidx.room.Update *;
    @androidx.room.Delete *;
    @androidx.room.TypeConverter *;
}
-dontwarn androidx.room.**

# ===================================================================
# Moshi & Retrofit (Generated JSON Adapters & Models)
# ===================================================================
-keep class com.squareup.moshi.** { *; }
-keep interface com.squareup.moshi.JsonAdapter$Factory { *; }
-keep class * extends com.squareup.moshi.JsonAdapter {
    public <init>(com.squareup.moshi.Moshi);
    public <init>(com.squareup.moshi.Moshi, ...);
    public <init>();
}
-keepclassmembers class * {
    @com.squareup.moshi.JsonClass *;
    @com.squareup.moshi.FromJson *;
    @com.squareup.moshi.ToJson *;
    @com.squareup.moshi.Json *;
}
# Keep specifically generated Moshi codegen adapters for API responses
-keep class com.limonatalp4.glasscalcproject.data.remote.** { *; }
-keep class *JsonAdapter { *; }
-dontwarn com.squareup.moshi.**
-dontwarn retrofit2.**
-dontwarn okhttp3.**
-dontwarn okio.**

# ===================================================================
# Firebase & Google Play Services (Auth, Firestore, App Check, AI Logic)
# ===================================================================
-keep class com.google.firebase.** { *; }
-keep interface com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }
-keep interface com.google.android.gms.** { *; }
-keepclassmembers class * extends com.google.firebase.firestore.FirestoreKt { *; }
-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName *;
    @com.google.firebase.firestore.DocumentId *;
    @com.google.firebase.firestore.ServerTimestamp *;
}
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**

# ===================================================================
# Jetpack Glance, AppWidget & WorkManager SessionWorker (R8 Full Mode)
# ===================================================================
-keep class androidx.glance.** { *; }
-keep interface androidx.glance.** { *; }
-keep class * extends androidx.glance.appwidget.GlanceAppWidget {
    public <init>();
    *;
}
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver {
    public <init>();
    *;
}
-keep class * implements androidx.glance.appwidget.action.ActionCallback {
    public <init>();
    *;
}
-keep class * implements androidx.glance.state.GlanceStateDefinition { *; }
-keep class * extends androidx.glance.state.GlanceStateDefinition { *; }
-keep class com.limonatalp4.glasscalcproject.widget.** { *; }
-keepclassmembers class com.limonatalp4.glasscalcproject.widget.** { *; }

# Glance AppWidgetSession schedules SessionWorker via WorkManager & AndroidX Startup
-keep class androidx.work.** { *; }
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
    *;
}
-keep class * extends androidx.work.CoroutineWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
    *;
}
-keep class * implements androidx.startup.Initializer {
    public <init>();
    *;
}
-dontwarn androidx.glance.**
-dontwarn androidx.work.**

# ===================================================================
# Jetpack ViewModel & Lifecycle
# ===================================================================
-keep class * extends androidx.lifecycle.ViewModel { *; }
-keep class * extends androidx.lifecycle.AndroidViewModel { *; }
-keep class com.limonatalp4.glasscalcproject.ui.viewmodel.** { *; }
-keep class * implements androidx.lifecycle.LifecycleObserver { *; }
-keep class * implements androidx.lifecycle.DefaultLifecycleObserver { *; }
-dontwarn androidx.lifecycle.**

# ===================================================================
# Jetpack DataStore Preferences
# ===================================================================
-keep class androidx.datastore.** { *; }
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}
-dontwarn androidx.datastore.**

# ===================================================================
# Jetpack Compose & Material 3
# ===================================================================
-keep class androidx.compose.runtime.** { *; }
-keepclassmembers class * {
    @androidx.compose.runtime.Composable *;
}
-dontwarn androidx.compose.**

# ===================================================================
# App Entry Points, Activities, Aliases & Models
# ===================================================================
-keep public class com.limonatalp4.glasscalcproject.GlassCalcApplication { *; }
-keep public class com.limonatalp4.glasscalcproject.MainActivity { *; }
-keep class com.limonatalp4.glasscalcproject.MainActivity* { *; }
-keep public class com.limonatalp4.glasscalcproject.service.GlassCalcTileService { *; }
-keep public class com.limonatalp4.glasscalcproject.widget.GlassCalcWidgetReceiver { *; }

-keepclassmembers enum com.limonatalp4.glasscalcproject.data.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    **[] $VALUES;
    public *;
}
-keep class com.limonatalp4.glasscalcproject.data.model.** { *; }
-keep class com.limonatalp4.glasscalcproject.data.preferences.** { *; }

# ===================================================================
# Liquid Glass UI & Coroutines
# ===================================================================
-keep class io.github.nadeemiqbal.liquidglass.** { *; }
-dontwarn io.github.nadeemiqbal.liquidglass.**
-keep class kotlin.reflect.** { *; }
-keep class kotlin.Metadata { *; }
-dontwarn kotlin.reflect.**
-dontwarn kotlinx.coroutines.**
-keepclassmembers class kotlinx.coroutines.** { *; }
