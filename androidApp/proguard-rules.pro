# Bageecha release R8 rules.
#
# Koin, Compose, Compose Multiplatform resources and kotlinx.serialization (navigation routes) ship
# their own consumer rules, so the app needs very few of its own.

# Keep file names and line numbers so release stack traces stay readable with the mapping file.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# kotlinx-datetime names java.time.zone.ZoneRulesProvider, which Android's java.time does not ship.
# The code path that uses it is never reached on Android (kotlinx-datetime's own R8 advice).
-dontwarn java.time.zone.ZoneRulesProvider

# AGP 9 runs R8 with strict keep rules: "-keep class X" no longer keeps X's no-argument constructor.
# Room makes its databases (WorkManager's WorkDatabase_Impl too) and WorkManager makes its input
# mergers through that constructor by reflection, so without these rules the release build crashed
# at start with NoSuchMethodException: WorkDatabase_Impl.<init> [] (1.0.0).
-keep class * extends androidx.room.RoomDatabase { void <init>(); }
-keep class * extends androidx.work.InputMerger { public <init>(); }
