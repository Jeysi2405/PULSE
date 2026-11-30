# Room entity and DAO keep rules
-keep class com.jeysi.pulse.data.local.entity.** { *; }
-keep class com.jeysi.pulse.data.local.** { *; }
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# UpdateChecker & UpdateInfo data models
-keep class com.jeysi.pulse.data.update.** { *; }

# Keep BuildConfig fields
-keep class com.jeysi.pulse.BuildConfig { *; }
