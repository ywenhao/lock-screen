# 锁屏 · Lock Screen

[English](README.md) | **简体中文**

<p align="center">
  <img src="docs/icon.png" width="128" alt="锁屏应用图标" />
</p>

一个只有一个功能的安卓小工具：**点一下桌面图标，立即锁屏。**

- 🔒 点图标即锁屏，界面透明、无动画、不留后台记录
- 🌏 简体中文 / 繁體中文 / English 自动适配（跟随系统语言，也支持 Android 13+ 单独设置应用语言）
- 🎨 Material 3 Expressive 风格图标（Cookie 形状 + Material Symbols 锁），支持 Android 13+ 主题图标；设置页在 Android 12+ 跟随壁纸动态取色，支持深色模式
- 📦 仅使用 Android 框架和 Kotlin 标准库，无网络权限，不收集任何数据
- ✅ 已在 Android 15（API 35）和 Android 16（API 36）模拟器上自动化验证，并实测了「从文件管理器安装 → 解除受限设置 → 开启」的完整流程

## 截图

| 简体中文 | English | 繁體中文 | 长按图标 |
| --- | --- | --- | --- |
| <img src="docs/setup_zh.png" width="200" alt="简体中文设置页" /> | <img src="docs/setup_en.png" width="200" alt="英文设置页" /> | <img src="docs/setup_zh_hant.png" width="200" alt="繁体中文设置页" /> | <img src="docs/shortcut.png" width="200" alt="长按图标显示设置快捷方式" /> |

## 下载安装

到 [Releases](https://github.com/ywenhao/lock-screen/releases/latest) 下载 `LockScreen-vX.Y.Z-arm64-v8a.apk` 安装即可。

- 系统要求：Android 9（API 28）及以上
- 发布包面向 arm64-v8a（ARMv8）设备

## 首次使用

第一次点图标会进入引导页，**两种方式任选其一**授权：

| 方式 | 优点 | 注意 |
| --- | --- | --- |
| **无障碍服务（推荐）** | 调用系统「锁定屏幕」动作，指纹 / 人脸解锁照常可用 | 不读取屏幕内容、不监听任何事件 |
| 设备管理员 | 备用；不依赖后台服务常驻 | 锁屏后下次解锁需要输入 PIN / 图案 / 密码；卸载前需先取消激活 |

两种都开启时优先使用无障碍服务。授权后，点一下图标就会锁屏。

**长按桌面图标 →「设置」** 可以随时回到设置页（查看状态、取消设备管理员激活）。

> [!TIP]
> **提示「受限制的设置」/「应用被拒绝访问」或开关是灰色的？** Android 13 起，系统会限制通过 APK 安装的应用开启无障碍服务。
> 先尝试开启一次（被拦截后菜单项才会出现），然后打开「应用信息」→ 右上角 ⋮ →「允许受限制的设置」，再回来开启即可。设置页里有直达按钮。
> 实测在 Android 15 / 16 原生系统上，从文件管理器安装后设备管理员不受此限制，可以直接激活。

## 常见问题

- **划掉最近任务或一键清理后，为什么点图标不能锁屏了？** 长按桌面图标 →「设置」，查看「无障碍服务」的状态。
  - **未开启** — 点「去开启」，在系统无障碍设置中重新开启「锁屏」。[Android 要求用户手动开启无障碍服务](https://developer.android.com/reference/android/accessibilityservice/AccessibilityService#lifecycle)，应用无法自行恢复授权。
  - **未运行** — 授权仍在，但服务尚未连接。稍等片刻再试，仍无法锁屏时点「管理」，将服务关闭后重新开启。
  - 如果反复出现，可尝试将「锁屏」加入后台清理白名单、允许自启动，或将电池用量设为「无限制」。也可启用「设备管理员」作为备用。通过它锁屏后，下次解锁需要输入 PIN、图案或密码。

  **荣耀 X30（MagicOS 7.1，Android 13）** 用户可以先打开「锁屏」设置页，再进入最近任务，**向下拉「锁屏」卡片，直到卡片顶部出现小锁**。实测 v1.0.1 加锁后，点「一键清理」仍能保留无障碍授权并正常锁屏。

  在这台手机上，手动划掉未加锁的卡片会让系统管家强行停止应用并关闭无障碍服务。仅隐藏卡片也挡不住「一键清理」。请用返回键或主屏幕手势离开设置页，避免手动划掉卡片。

  在 Android 15 和 16 模拟器上，无需给卡片加锁，划掉卡片或点「全部清除」后仍能锁屏。点「应用信息」里的「强行停止」会关闭无障碍服务。

- **开启无障碍时系统提示「要允许完全控制设备吗？」**：这是系统对所有无障碍服务的统一提示。本应用的配置不接收任何事件、不读取窗口内容，只调用「锁定屏幕」。
- **开启了 Android 16「高级保护」模式**：系统会禁止非辅助工具类的无障碍服务，此时请改用设备管理员方式。

## 卸载

如果激活过设备管理员，先长按图标 →「设置」→「取消激活」，再正常卸载。

## 构建

构建需要 JDK 17 和 Android SDK Platform 36。

如果只想在本地试用且没有发布密钥，运行 `./gradlew assembleRelease -PallowDebugSigning` 即可使用调试密钥签名。

构建发布包时，在项目根目录创建 `keystore.properties`，填入发布密钥信息。请勿将此文件提交到仓库。缺少该文件时，发布构建默认会失败。

```properties
storeFile=keystore/lockscreen-release.jks
storePassword=******
keyAlias=lockscreen
keyPassword=******
```

```bash
./gradlew assembleRelease
# 输出：app/build/outputs/apk/release/app-release.apk
```

## 模拟器验证

启动 Android 15 / 16 模拟器后运行：

```bash
scripts/verify_emulator.sh            # 对所有已连接的模拟器执行
scripts/verify_emulator.sh app.apk emulator-5554
```

脚本会依次验证：安装 → 未授权时打开引导页（中 / 英）→ 无障碍方式锁屏 → 设备管理员方式锁屏 → 两种都开启时优先走无障碍 → 设置页内取消激活 → 无崩溃日志。

默认只在 `emulator-*` 上运行；真机需显式传入序列号。脚本只改动本应用自己的无障碍条目，退出时恢复原有设置。

## 关于 arm64-v8a

本应用是纯 Kotlin 实现，不含任何原生库（`.so`），所以同一个 APK 既能装在 ARMv8 手机上，也能直接装在电脑上的 x86_64 安卓模拟器里。构建脚本已设置 `abiFilters = arm64-v8a`，发布包按 arm64-v8a 命名。

## 隐私

不申请网络权限，不收集、不上传任何数据。无障碍服务仅用于执行系统的「锁定屏幕」动作（`GLOBAL_ACTION_LOCK_SCREEN`），配置为不接收任何事件、不读取窗口内容。

## 许可证

[MIT](LICENSE)
