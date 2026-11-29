# ===================================================================
# ProGuard / R8 Configuration for GlassCalc
# ===================================================================

# Preserve line numbers and source file attributes for actionable crash stacktraces
-keepattributes SourceFile,LineNumberTable
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations, AnnotationDefault

# ===================================================================
# Math Parser (mXparser - MathParser.org-mXparser)
#
# mXparser relies on internal reflection, token recognition, expression
# trees, syntax checking tables, and license confirmation.
# Keep all classes, interfaces, members, and serialization routines.
# ===================================================================
-keep class org.mariuszgromada.math.mxparser.** { *; }
-keep interface org.mariuszgromada.math.mxparser.** { *; }
-keepclassmembers class org.mariuszgromada.math.mxparser.** { *; }
-keepclassmembers enum org.mariuszgromada.math.mxparser.** { *; }
-dontwarn org.mariuszgromada.math.mxparser.**

# Preserve Java Serialization for mXparser expression trees and syntax elements
-keepclassmembers class org.mariuszgromada.math.mxparser.** implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}

# ===================================================================
# Jetpack Glance & AppWidget (androidx.glance)
#
# Glance AppWidgets execute actions across processes via RemoteViews,
# BroadcastReceivers, and reflective ActionCallback invocation.
# ===================================================================
-keep class androidx.glance.appwidget.** { *; }
-keep class * extends androidx.glance.appwidget.GlanceAppWidget { *; }
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver { *; }
-keep class * implements androidx.glance.appwidget.action.ActionCallback {
    public <init>();
    public *** onAction(android.content.Context, androidx.glance.GlanceId, androidx.glance.action.ActionParameters);
}
-keep class com.limonatalp4.glasscalcproject.widget.** { *; }
-keepclassmembers class * extends androidx.glance.appwidget.protobuf.GeneratedMessageLite {
    <fields>;
}
-dontwarn androidx.glance.**

# ===================================================================
# Jetpack ViewModel & Lifecycle (androidx.lifecycle)
#
# Prevent R8 full-mode from stripping or devirtualizing constructors
# used reflectively by ViewModelProvider.Factory (e.g. AndroidViewModel(Application)).
# ===================================================================
-keep class * extends androidx.lifecycle.ViewModel {
    public <init>();
    public <init>(android.app.Application);
    public <init>(androidx.lifecycle.SavedStateHandle);
    public <init>(android.app.Application, androidx.lifecycle.SavedStateHandle);
}
-keep class * extends androidx.lifecycle.AndroidViewModel {
    public <init>(android.app.Application);
    public <init>(android.app.Application, androidx.lifecycle.SavedStateHandle);
}
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    public <init>(...);
}
-keepclassmembers class * extends androidx.lifecycle.AndroidViewModel {
    public <init>(...);
}
-keep class * implements androidx.lifecycle.LifecycleObserver { *; }
-keep class * implements androidx.lifecycle.DefaultLifecycleObserver { *; }
-keep class com.limonatalp4.glasscalcproject.lifecycle.** { *; }
-dontwarn androidx.lifecycle.**

# ===================================================================
# Jetpack DataStore Preferences (androidx.datastore)
#
# Preferences DataStore uses lightweight protobuf internally.
# ===================================================================
-keep class androidx.datastore.preferences.** { *; }
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}
-dontwarn androidx.datastore.**

# ===================================================================
# Jetpack Compose & Material 3 (androidx.compose)
# ===================================================================
-dontwarn androidx.compose.**

# ===================================================================
# Android Core & Jetpack AppCompat / Activity Entry Points
# ===================================================================
-keep public class com.limonatalp4.glasscalcproject.GlassCalcApplication { public <init>(); }
-keep public class com.limonatalp4.glasscalcproject.MainActivity { public <init>(); }
-keep public class com.limonatalp4.glasscalcproject.service.GlassCalcTileService { public <init>(); }
-keep public class com.limonatalp4.glasscalcproject.widget.GlassCalcWidgetReceiver { public <init>(); }
-dontwarn androidx.appcompat.**

# ===================================================================
# App Data Models, Enums & Preferences Persistence
#
# Ensure enum values(), valueOf(), and serialization models are preserved.
# ===================================================================
-keepclassmembers enum com.limonatalp4.glasscalcproject.data.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    **[] $VALUES;
    public *;
}
-keep class com.limonatalp4.glasscalcproject.data.model.** { *; }
-keep class com.limonatalp4.glasscalcproject.data.preferences.CachedCurrencyRates { *; }
-keep class com.limonatalp4.glasscalcproject.data.model.CalculationHistoryItem { *; }

# ===================================================================
# Retrofit, Moshi & OkHttp (Currency Conversion & Networking)
# ===================================================================
-keep class com.limonatalp4.glasscalcproject.data.remote.** { *; }
-keep interface com.limonatalp4.glasscalcproject.data.remote.FrankfurterApiService { *; }
-keep class * extends com.squareup.moshi.JsonAdapter {
    public <init>(com.squareup.moshi.Moshi);
    public <init>(com.squareup.moshi.Moshi, ...);
    public <init>();
}
-keepclassmembers class * {
    @com.squareup.moshi.FromJson *;
    @com.squareup.moshi.ToJson *;
    @com.squareup.moshi.Json *;
}
-keep class com.squareup.moshi.** { *; }
-dontwarn com.squareup.moshi.**
-dontwarn retrofit2.**
-dontwarn okhttp3.**
-dontwarn okio.**

# ===================================================================
# Google Play Services OSS Licenses
# ===================================================================
-keep class com.google.android.gms.oss.licenses.** { *; }
-dontwarn com.google.android.gms.oss.licenses.**

# ===================================================================
# Liquid Glass UI & Hardware RenderEffect / AGSL Shaders
# ===================================================================
-keep class io.github.nadeemiqbal.liquidglass.** { *; }
-dontwarn io.github.nadeemiqbal.liquidglass.**
-dontwarn android.graphics.RenderEffect
-dontwarn android.graphics.RuntimeShader

# ===================================================================
# Kotlin Reflection & Coroutines
# ===================================================================
-keep class kotlin.reflect.** { *; }
-keep class kotlin.Metadata { *; }
-dontwarn kotlin.reflect.**
-dontwarn kotlinx.coroutines.**
