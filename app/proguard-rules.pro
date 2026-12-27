# VeilShield R8 Full Optimization & Keep Rules
-optimizationpasses 5
-allowaccessmodification

# Keep Android entry points and VPN service intact
-keep public class com.example.MainActivity { *; }
-keep public class com.example.vpn.VeilVpnService { *; }

# Keep ViewModel constructors used by ViewModelProvider reflection
-keepclassmembers class * extends androidx.lifecycle.AndroidViewModel {
    public <init>(android.app.Application);
}
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    public <init>();
}

# Strip verbose/debug logging calls in optimized builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}

# OkHttp optional platform provider classes (not bundled on Android)
-dontwarn org.bouncycastle.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.**
