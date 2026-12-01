-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod

# Lumina application, DI, ViewModels, and Room models
-keep class com.example.lumina.** { *; }

# Mozilla GeckoView (JNI callbacks and reflection)
-keep class org.mozilla.geckoview.** { *; }
-keep class org.mozilla.gecko.** { *; }
-keep class org.mozilla.thirdparty.** { *; }
-dontwarn org.mozilla.**

# SQLCipher (JNI callbacks from libsqlcipher.so)
-keep class net.sqlcipher.** { *; }
-keep class net.sqlcipher.database.** { *; }
-dontwarn net.sqlcipher.**

# ONNX Runtime (JNI callbacks from libonnxruntime4j_jni.so)
-keep class ai.onnxruntime.** { *; }
-dontwarn ai.onnxruntime.**

# Room & SQLite Support
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }

# Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** { *; }

# Native methods
-keepclasseswithmembernames,includedescriptorclasses class * {
    native <methods>;
}
