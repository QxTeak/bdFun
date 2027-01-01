# 原生迁移保留 ProGuard 默认规则

-keep class top.yukonga.miuix.** { *; }
-keep class com.kyant.** { *; }
-keep class com.aritxonly.deadliner.** { *; }
# 保留 HEVC 配置解析栈帧，release 中才能只对 HevcConfig 越界切换到同档 AVC。
-keep class androidx.media3.extractor.HevcConfig { *; }
-dontwarn org.json.**
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn coil.**
-dontwarn androidx.media3.**
