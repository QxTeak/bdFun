# ART Profiles 接入与验证

`app/src/main/baselineProfiles/` 下的规则由 AGP 合并：Baseline Profile 随 release APK 打包，Startup Profile 供 R8 在构建时安排启动 DEX 布局。`androidx.profileinstaller:profileinstaller:1.4.1` 支持直接安装 APK 后写入设备的 profile；自动初始化由 AndroidX Startup 完成，无需修改 Application。普通构建不依赖连接设备。R8 会映射规则以匹配混淆后的代码。

当前应用规则是根据源码入口编写的**保守种子**，覆盖启动、主壳、滚动、底栏、设置和视频浮层入口；并非设备实际热点采样，不能据此宣称主题、滚动、切页及浮层的调用链已覆盖，也不能声称有性能收益。依赖库自带的 profile 也会参与合并。通配符可能包含非热点，应在取得采样后收窄；启动规则只放启动路径，避免将交互代码挤进启动 DEX。

## 更新为设备采样

在隔离测试包和设备上按照 [Android 官方手动采集方法](https://developer.android.com/topic/performance/baselineprofiles/manually-create-measure) 获取人类可读规则，使用与待验证 APK 匹配的构建、DEX 和 mapping；不要直接将混淆名称写入源码。分别采集冷启动、主题切换、首页滚动、切页、设置与视频浮层，包含目标设备、版本、登录状态和采样过程。启动规则单独采集冷启动，交互规则合并进 Baseline Profile。不要提交含账号或个人数据的 trace。实际热点应以采样和性能测量为依据，复核生成文件的大小及每个场景是否真的命中。

## APK 和设备验证

1. 使用正常流程构建 release，确认构建成功后检查 APK：`unzip -l app/build/outputs/apk/release/app-release.apk | rg 'assets/dexopt/baseline\.prof(m)?$'`。同时检查 `app/build/intermediates/merged_startup_profile/` 是否包含启动规则。路径因变体而异；仅看文件存在不足以证明规则生效，需检查合并内容及 R8 输出。
2. 使用独立包名的 release 等价 APK 和专用测试设备，记录 APK 的 SHA-256、系统版本与安装方式；直接安装后启动一次，等待 ProfileInstaller 工作完成。可查 `adb logcat -d -s ProfileInstaller` 与 `adb shell dumpsys package dexopt` 的目标包输出。首次启动时 profile 可能尚未安装或编译；安装 profile 不等于已经 AOT 编译。
3. 在测试设备执行 `adb shell cmd package compile -m speed-profile -f <测试包名>`，记录返回值及 dexopt 状态；然后按 `MATERIAL_PERFORMANCE.md` 的协议与同设备、同编译状态的对照构建交错测试。此命令会改变该包的编译状态，不能据此推断首次启动已经受益。不同系统的日志与编译策略可能不同。

依赖选择：ProfileInstaller 是 AndroidX 官方直接安装 APK 的 profile 安装机制；仅依赖应用商店分发不能覆盖侧载，手动触发 API 则需要侵入应用启动代码。当前版本与平台支持见 [ProfileInstaller 发布说明](https://developer.android.com/jetpack/androidx/releases/profileinstaller)。实际设备安装、AOT 状态与性能收益仍需单独验证。
