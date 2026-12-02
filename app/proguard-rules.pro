# Keep Room database & entities
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Keep AppConfig white-label constants
-keep class com.kasirwarung.pos.AppConfig { *; }

# CameraX & ML Kit Barcode Scanning
-keep class com.google.mlkit.vision.barcode.** { *; }
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**

# Preserve stack trace line numbers for crash debugging
-keepattributes SourceFile,LineNumberTable
