# Prism Browser ProGuard / R8 rules
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Keep model classes cleanly intact
-keep class com.prade.prismbrowser.model.** { *; }

# Keep youtubedl-android and Jackson JSON mapping classes
-keep class com.yausername.youtubedl_android.** { *; }
-keep class com.yausername.ffmpeg.** { *; }
-keep class com.fasterxml.jackson.** { *; }
-dontwarn com.fasterxml.jackson.**

# Keep WireGuard GoBackend & Tor JNI classes
-keep class com.wireguard.** { *; }
-keep class org.torproject.** { *; }
-dontwarn org.torproject.**
-dontwarn javax.annotation.Nonnull
-dontwarn javax.annotation.meta.TypeQualifierDefault
