# 混淆强度：默认逐类混淆 + 方法名打乱，关闭优化可能造成的反射误伤
-repackageclasses
-allowaccessmodification

# 保留 Compose 运行时需要的元信息
-keep class androidx.compose.runtime.** { *; }
-keepclassmembers class ** {
    @androidx.compose.runtime.Composable <methods>;
}
-dontwarn androidx.compose.**

# 保留 DataStore / Proto 反射入口
-keep class androidx.datastore.** { *; }
-keep class com.chengji.rootsuite.core.prefs.** { *; }

# 应用入口
-keep class com.chengji.rootsuite.RootSuiteApp { *; }
-keep class com.chengji.rootsuite.MainActivity { *; }

# JNI 桥接：方法名必须与 C++ 侧一致，不能混淆
-keepclasseswithmembernames class * {
    native <methods>;
}
-keep class com.chengji.rootsuite.core.shell.PtyNative { *; }

# Kotlin 协程与反射
-dontwarn kotlinx.coroutines.**
-keepclassmembers class kotlin.Metadata { *; }

# 去掉日志调用中的字符串，减少信息泄漏
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
    public static *** i(...);
}

# 保留行号用于崩溃定位，但不保留源文件名
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
