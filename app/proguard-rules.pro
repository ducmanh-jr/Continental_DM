# Keep Room Entities & DAOs (including FTS4 virtual entities)
-keep class com.dayspace.app.data.database.** { *; }

# Keep Baseline ProfileInstaller
-keep class androidx.profileinstaller.** { *; }

# Keep Domain Models & Enums
-keep class com.dayspace.app.domain.model.** { *; }

# Keep Kotlin Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.SerializationKt
-keep,includedescriptorclasses class com.dayspace.app.**$$serializer { *; }
-keepclassmembers class com.dayspace.app.** {
    *** Companion;
}

# Keep Lottie / Konfetti / Haze
-keep class com.airbnb.lottie.** { *; }
-keep class nl.dionsegijn.konfetti.** { *; }

# Keep WebView JS interfaces
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
