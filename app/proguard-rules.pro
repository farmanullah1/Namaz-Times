# Namaz Times ProGuard / R8 keep rules

# Preserve domain models & Firestore/Room data classes
-keep class com.example.domain.model.** { *; }
-keep class com.example.data.local.entity.** { *; }
-keep class com.example.data.cloud.** { *; }

# Keep BroadcastReceivers, JobServices, and AppWidgetProviders declared in AndroidManifest
-keep class * extends android.content.BroadcastReceiver
-keep class * extends android.app.job.JobService
-keep class * extends android.appwidget.AppWidgetProvider
-keep class * extends android.service.quicksettings.TileService

# Adhan2 / Kotlinx Datetime compatibility under R8
-dontwarn kotlinx.datetime.**
-dontwarn org.slf4j.**

# AndroidX Biometric & Credential Manager
-keepclassmembers class androidx.biometric.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
