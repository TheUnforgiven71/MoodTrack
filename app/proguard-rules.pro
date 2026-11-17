# Add project specific ProGuard rules here.
-keepattributes *Annotation*
-keepclassmembers class com.moodtrack.app.data.MoodEntry { *; }
-keepclassmembers class com.moodtrack.app.data.CustomMoodItem { *; }
-keepclassmembers class com.moodtrack.app.data.CustomTagItem { *; }
-keepclassmembers class com.moodtrack.app.data.MoodBackupPayload { *; }
-dontwarn kotlinx.serialization.**
