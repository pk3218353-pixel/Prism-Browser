# Prism Browser ProGuard / R8 rules
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Keep model classes cleanly intact
-keep class com.prade.prismbrowser.model.** { *; }

-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep youtubedl-android, commons-compress, and Jackson JSON mapping classes
-keep class com.yausername.** { *; }
-keep class com.fasterxml.jackson.** { *; }
-dontwarn com.fasterxml.jackson.**
-keep class org.apache.commons.** { *; }
-dontwarn org.apache.commons.**
-dontwarn java.nio.file.**
-dontwarn java.beans.**

# Keep WireGuard GoBackend & Tor JNI classes
-keep class com.wireguard.** { *; }
-keep class org.torproject.** { *; }
-dontwarn org.torproject.**
-dontwarn javax.annotation.Nonnull
-dontwarn javax.annotation.meta.TypeQualifierDefault
