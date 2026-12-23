# Keep JNI entrypoints exposed by the Rust native library
-keep class com.horizon.study.core.HorizonCore {
    native <methods>;
    *;
}
-keepclasseswithmembernames class * {
    native <methods>;
}
-keep class com.horizon.study.widget.** { *; }
-keep class com.horizon.study.service.** { *; }
