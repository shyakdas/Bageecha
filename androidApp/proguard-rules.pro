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
