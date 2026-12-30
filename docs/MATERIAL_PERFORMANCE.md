# AdaptiveTeakUI 材质性能计划

基线为 bdFun 22dec0a1，AdaptiveTeakUI acc79d3 加宿主共享采样补丁。目标是缩短长帧，保留点击范围、动效、刷新率、动态配色与主题选择。当前目标均待实测。

## P0 基线与 P8 验收

同机、同刷新率、同亮度、同编译模式、同图源，使用独立包名的 release 等价构建。先预热，再交错测量原版及三个档位，每场景至少十轮。冷启动和首次交互单列。记录设备、系统、版本、分辨率、温度、编译状态和原始 trace。分开统计 CPU 帧耗时、FrameOverrun P50/P95/P99、超时比例和最长连续掉帧。Perfetto 检查主线程、RenderThread、GPU、GC、离屏层与采样尺寸，另测持续功耗和温升。无法归因的 GPU 时间留空。不要把像素量或模拟器数字换算成真机收益。

|相对原全效果的下降目标|材质 GPU 时间|材质 CPU 时间|整页超时帧占比（相对）|
|---|---|---|---|
|精美|10–20%|10–20%|10–20%|
|均衡|30–50%|20–35%|25–40%|
|流畅|≥80%|≥40%|≥40%|

中端机、高刷旗舰、平板分别测。固定数据组件场景包括长列表、三控件重叠、渐进顶栏、底栏拖动、菜单、对话框、底部面板、凝光、液态指示器、唱片。业务场景包括冷启动、首页、动态、媒体库、搜索、主题切换、后台播放返回和评论。视频验收覆盖进入、清晰度、分 P、全屏旋转、画中画、后台、退出及恢复进度。按场景报告回退，禁止用平均值掩盖。浅深色、动静态、贴边和旋转分别对照截图及录屏。精美与旧版对比，均衡检查文字清晰、色彩、轮廓、拖动跟手和无接缝。出现错位、自采样、残影或长帧回退时停用对应优化后复测。

## 实施顺序

1. P1 引导及设置三选一。新装均衡，原关为流畅，原开关折射关闭为均衡，原完整效果为精美。流畅跳过材质背景与滤镜，保留交互。保留旧键用于回滚。
2. P2 Hyper 均衡去掉常驻折射和二次模糊，接入共享来源。半尺寸背景起测，渐进清晰端和轮廓保持原分辨率。
3. P3 Origin 均衡去除常驻透镜，保留局部交互与形变，尝试共享底片和仅录制标签，验证坐标、颜色与缩放。
4. P4 Color 保留 COUI 自适应降采样、调色和边光，减少重复读取和凝光开销。避免二次降采样。
5. P5 ART Baseline 与 Startup Profiles 覆盖冷启、主题、滚动、切页及浮层，验证直接安装 APK 后编译状态。
6. P6 下沉动画读、缓存静态几何、检查 Compose 稳定性与分配。只迁移有依据的热点。
7. P7 精美保留全部光学参数，减少重复录制和分配。共享预模糊仅限同窗口、同源、同参数、兼容变换与边缘条件。Shader 合并必须证明像素一致和耗时下降。禁止跨帧冻结动态内容或复用自采样图层。

## 已接入的实现

- 档位存入 `material_quality`，值为 0、1、2。引导与设置共享选择器，处理云控隐藏和选项裁剪。旧 `blur`、`refraction` 键继续写入。灰度是否允许切换设计风格仍由原策略决定。测试包单独注入可选主题，避免三套用例都落到 Hyper。
- 跨主题契约在组件库 adapter 层。宿主用 `LocalTeakMaterialQuality` 配合原主题参数选择策略，组件库默认兼容未接入分档的宿主。改动经 `gradle/adaptive-teakui/material-quality.patch` 与 `glass/` 复现，未直接发布上游库。
- Hyper 均衡使用 MIUIX 自适应模糊，去除原光学分支。普通模糊也可参与区域复用。仅均衡且请求至少二倍降采样时读取半宽半高的共享底片，奇数向上取整。渐进模糊清晰端、越界及变换不兼容时回退原来源。孤立控件走 MIUIX 自身的倍率。
- Origin 均衡底栏仅录制第二份标签，移除轨道和工具的常驻透镜，指示器通过标签层做局部交互。流畅直接绘制平面和选中颜色。Color 均衡保留凝光和 COUI 原生自适应模糊，前景直接读取正文，省去凝光再录制。两者未引入额外的全局降采样。
- 精美沿用原参数。Hyper 记忆不可变模糊滤镜，位移为零时色散通道共享同一采样。Color 在透明时跳过边缘着色，Origin 指示器在交互进度为零时省略零幅透镜。区域合并仅为最终候选分配矩形。底栏和渐隐遮罩逐帧读取透明度，组合阶段仅关心是否越过 0.01 阈值。
- ART 的启动和交互规则见 [Profile 验证](MATERIAL_PROFILES.md)。对照时应区分首次安装、预热与强制编译。

## 可复现的 Debug 诊断

只在临时设备以独立包名运行。基线工作区使用同一探针和测试入口，删去引导专用测试，并将档位写入改为开启旧模糊和折射。保留测试专用的设计风格曝光及实际主题断言。不要在构建、系统弹窗或后台负载干扰时比较帧耗。

```sh
bash gradlew :app:assembleDebug :app:assembleDebugAndroidTest -Ppkg=com.aritxonly.materialbench
adb -s "$SERIAL" install -r -t app/build/outputs/apk/debug/app-debug.apk
adb -s "$SERIAL" install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
runner=com.aritxonly.materialbench.test/com.aritxonly.bdfun.PrivateChatLaunchRegression
adb -s "$SERIAL" shell am instrument -w -e suite material-quality "$runner"
adb -s "$SERIAL" shell am instrument -w -e suite material-frames -e material 1-2 "$runner" > hyper-premium-01.txt
python3 tools/material-frame-summary.py hyper-premium-*.txt
```

`主题-档位` 的主题编号 1、2、3 分别表示 Hyper、Color、Origin。探针在移动条纹上绘制真实 AdaptiveDock，预热 1.8 秒，按窗口 FrameMetrics 采集 4 秒。每行依次为总时长、截止预算、绘制、GPU 耗时，原始单位为纳秒。统计脚本按轮汇总，显示漏报数、总时长分位数、超过截止时间的 P95、超时比例、最长连续超时帧和绘制 P95。绘制耗时仅覆盖窗口绘制阶段，无法单独代表材质 CPU 用时。这些诊断不代替 Release Macrobenchmark、FrameTimeline 和功耗实测。

## 待实测才启用的策略

当前复用背景及不可变滤镜，未跨控件复用最终模糊结果。折射前的颜色变换、不同半径、边缘 Clamp 和窗口坐标都可能改变结果。只有同源、相同核与采样相位、等价裁剪且可以即时回退的组合才适合实验。合并 shader、Origin 额外降采样和不同状态下动态调质均未默认启用。正式目标仍需真机按 P0/P8 验收。
