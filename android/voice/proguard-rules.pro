# Lekhani Voice ProGuard / R8 Rules

# Sherpa-ONNX JNI looks up Kotlin/Java config fields (e.g. decodingMethod) by name via GetFieldID.
-dontwarn com.k2fsa.sherpa.onnx.**
-keep class com.k2fsa.sherpa.onnx.** { *; }
-keepclassmembers class com.k2fsa.sherpa.onnx.** { *; }

-keepclasseswithmembernames class * {
    native <methods>;
}

-keep class com.lekhani.voice.** { *; }
-keepclassmembers class com.lekhani.voice.** { *; }

-dontwarn kotlinx.coroutines.**
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
