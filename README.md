# 锁屏 · Lock Screen

[中文](#中文) | [English](#english)

<p align="center">
  <img src="docs/icon.png" width="128" alt="icon" />
</p>

---

## 中文

一个只有一个功能的安卓小工具：**点一下桌面图标，立即锁屏。**

- 🔒 点图标即锁屏，界面透明、无动画、不留后台记录
- 🌏 简体中文 / 繁體中文 / English 自动适配（跟随系统语言，也支持 Android 13+ 单独设置应用语言）
- 🎨 Material 3 Expressive 风格图标（Cookie 形状 + Material Symbols 锁），支持 Android 13+ 主题图标；设置页在 Android 12+ 跟随壁纸动态取色，支持深色模式
- 📦 极小：约 40 KB，纯 Java、无任何第三方依赖、无网络权限、不收集任何数据
- ✅ 已在 Android 15（API 35）和 Android 16（API 36）模拟器上自动化验证，并实测了「从文件管理器安装 → 解除受限设置 → 开启」的完整流程

### 截图

| 简体中文 | English | 繁體中文 | 长按图标 |
| --- | --- | --- | --- |
| <img src="docs/setup_zh.png" width="200" /> | <img src="docs/setup_en.png" width="200" /> | <img src="docs/setup_zh_hant.png" width="200" /> | <img src="docs/shortcut.png" width="200" /> |

### 下载安装

到 [Releases](https://github.com/ywenhao/lock-screen/releases/latest) 下载 `LockScreen-vX.Y.Z-arm64-v8a.apk` 安装即可。

- 系统要求：Android 9（API 28）及以上
- 发布包面向 arm64-v8a（ARMv8）设备

### 首次使用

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

### 常见问题

- **设置页显示「未运行」**：无障碍已开启，但服务没有在运行（常见于被系统省电策略杀掉）。点「管理」把它关掉再打开；小米 / OPPO / vivo 等系统还需要允许本应用「自启动」、电池设为「无限制」。
- **开启无障碍时系统提示「要允许完全控制设备吗？」**：这是系统对所有无障碍服务的统一提示。本应用的配置不接收任何事件、不读取窗口内容，只调用「锁定屏幕」。
- **开启了 Android 16「高级保护」模式**：系统会禁止非辅助工具类的无障碍服务，此时请改用设备管理员方式。

### 卸载

如果激活过设备管理员，先长按图标 →「设置」→「取消激活」，再正常卸载。

### 构建

环境：JDK 17、Android SDK（platform 36）。

```bash
# 发布签名（不入库）。缺少时发布构建会直接失败，
# 只想本地试用可以加 -PallowDebugSigning 使用 debug 签名。
cat > keystore.properties <<EOF
storeFile=keystore/lockscreen-release.jks
storePassword=******
keyAlias=lockscreen
keyPassword=******
EOF

./gradlew assembleRelease
# 输出：app/build/outputs/apk/release/app-release.apk
```

### 模拟器验证

启动 Android 15 / 16 模拟器后运行：

```bash
scripts/verify_emulator.sh            # 对所有已连接设备执行
scripts/verify_emulator.sh app.apk emulator-5554
```

脚本会依次验证：安装 → 未授权时打开引导页（中 / 英）→ 无障碍方式锁屏 → 设备管理员方式锁屏 → 两种都开启时优先走无障碍 → 设置页内取消激活 → 无崩溃日志。

默认只在 `emulator-*` 上运行；真机需显式传入序列号。脚本只改动本应用自己的无障碍条目，退出时恢复原有设置。

### 关于 arm64-v8a

本应用是纯 Java 实现，不含任何原生库（`.so`），所以同一个 APK 既能装在 ARMv8 手机上，也能直接装在电脑上的 x86_64 安卓模拟器里。构建脚本已设置 `abiFilters = arm64-v8a`，发布包按 arm64-v8a 命名。

### 隐私

不申请网络权限，不收集、不上传任何数据。无障碍服务仅用于执行系统的「锁定屏幕」动作（`GLOBAL_ACTION_LOCK_SCREEN`），配置为不接收任何事件、不读取窗口内容。

---

## English

A tiny Android app that does exactly one thing: **tap the icon, and the screen locks.**

- 🔒 Tap to lock — transparent, no animation, no recents entry
- 🌏 Simplified Chinese / Traditional Chinese / English, follows the system language (and Android 13+ per-app language)
- 🎨 Material 3 Expressive icon (Cookie shape + Material Symbols lock) with Android 13+ themed icon support; the setup screen uses Material You dynamic color on Android 12+ and supports dark mode
- 📦 ~40 KB, pure Java, no third-party dependencies, no network permission, no data collection
- ✅ Verified automatically on Android 15 (API 35) and Android 16 (API 36) emulators

### Download

Grab `LockScreen-vX.Y.Z-arm64-v8a.apk` from [Releases](https://github.com/ywenhao/lock-screen/releases/latest).

- Requires Android 9 (API 28) or later
- Release builds target arm64-v8a (ARMv8) devices

### First run

The first tap opens a setup screen. Turn on **either** method:

| Method | Pros | Notes |
| --- | --- | --- |
| **Accessibility service (recommended)** | Uses the system "Lock screen" action; fingerprint / face unlock keep working | Reads no screen content, listens to no events |
| Device admin | Fallback; no background service needed | Next unlock requires PIN / pattern / password; deactivate before uninstalling |

If both are on, accessibility is used first. After that, one tap locks the screen.

**Long-press the icon → Settings** to come back to the setup screen at any time.

> [!TIP]
> **"Restricted setting" / "App was denied access" dialog or a greyed-out switch?** Since Android 13, apps installed from an APK can't turn on accessibility right away.
> Try to turn it on once (the menu item only appears after a blocked attempt), then open App info → ⋮ (top right) → "Allow restricted settings" and try again. The setup screen has a shortcut button.
> Tested on stock Android 15 / 16: after installing from a file manager, device admin is not restricted and can be activated directly.

### FAQ

- **Setup shows "Not running"**: accessibility is on but the service isn't running (often killed by battery optimization). Tap "Manage", turn it off and on; on Xiaomi / OPPO / vivo also allow autostart and set battery to "Unrestricted".
- **"Allow full control of your device?" when turning on accessibility**: this is the system's generic warning for every accessibility service. This app is configured to receive no events and read no window content; it only performs "Lock screen".
- **Android 16 Advanced Protection is on**: the system blocks non-accessibility-tool services, so use device admin instead.

### Uninstall

If you activated device admin, long-press the icon → Settings → Deactivate first, then uninstall normally.

### Build

Requires JDK 17 and Android SDK platform 36.

```bash
./gradlew assembleRelease
```

Release signing is read from `keystore.properties` (not committed). Without it, release builds fail; pass `-PallowDebugSigning` for a local debug-signed build.

### Emulator verification

```bash
scripts/verify_emulator.sh
```

Runs only on `emulator-*` by default (pass serials explicitly for real devices). It only touches this app's own accessibility entry and restores the original settings on exit.

### About arm64-v8a

The app is pure Java with no native libraries, so the same APK runs on ARMv8 phones and on x86_64 emulators on a PC. `abiFilters` is set to `arm64-v8a` and the release asset is named accordingly.

### Privacy

No network permission. Nothing is collected or uploaded. The accessibility service only performs `GLOBAL_ACTION_LOCK_SCREEN` and is configured to receive no events and read no window content.

## License

[MIT](LICENSE)
