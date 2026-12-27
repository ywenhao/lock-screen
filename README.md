# 锁屏 · Lock Screen

[中文](#中文) | [English](#english)

<p align="center">
  <img src="docs/icon.png" width="128" alt="icon" />
</p>

---

## 中文

一个只有一个功能的安卓小工具：**点一下桌面图标，立即锁屏。**

- 🔒 点图标即锁屏，界面透明、无动画、不留后台记录
- 🌏 中英文自动适配（跟随系统语言，也支持 Android 13+ 单独设置应用语言）
- 🎨 Material 3 Expressive 风格图标（Cookie 形状 + Material Symbols 锁），支持 Android 13+ 主题图标；设置页在 Android 12+ 跟随壁纸动态取色，支持深色模式
- 📦 极小：约 50 KB，无任何第三方依赖、无网络权限、不收集任何数据
- ✅ 已在 Android 15（API 35）和 Android 16（API 36）模拟器上自动化验证

### 截图

| 中文 | English | 已授权 | 长按图标 |
| --- | --- | --- | --- |
| <img src="docs/setup_zh.png" width="200" /> | <img src="docs/setup_en.png" width="200" /> | <img src="docs/setup_admin_on.png" width="200" /> | <img src="docs/shortcut.png" width="200" /> |

### 下载安装

到 [Releases](https://github.com/ywenhao/lock-screen/releases/latest) 下载 `LockScreen-vX.Y.Z-arm64-v8a.apk` 安装即可。

- 系统要求：Android 9（API 28）及以上
- 发布包面向 arm64-v8a（ARMv8）设备

### 首次使用

第一次点图标会进入引导页，**两种方式任选其一**授权：

| 方式 | 优点 | 注意 |
| --- | --- | --- |
| **无障碍服务（推荐）** | 调用系统「锁定屏幕」动作，指纹 / 人脸解锁照常可用 | 不读取屏幕内容、不监听任何事件 |
| 设备管理员 | 兼容性最好 | 锁屏后下次解锁需要输入 PIN / 图案 / 密码；卸载前需先取消激活 |

两种都开启时优先使用无障碍服务。授权后，点一下图标就会锁屏。

**长按桌面图标 →「设置」** 可以随时回到设置页（查看状态、取消设备管理员激活）。

> [!TIP]
> **无障碍开关是灰色的？** Android 13 起，系统会限制通过 APK 安装的应用开启无障碍服务。
> 打开「应用信息」→ 右上角 ⋮ →「允许受限制的设置」，再回来开启即可。设置页里有直达按钮。

### 卸载

如果激活过设备管理员，先长按图标 →「设置」→「取消激活」，再正常卸载。

### 构建

环境：JDK 17、Android SDK（platform 36）。

```bash
# 可选：发布签名（不存在时自动使用 debug 签名）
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

脚本会依次验证：安装 → 未授权时打开引导页（中 / 英）→ 无障碍方式锁屏 → 设备管理员方式锁屏 → 设置页内取消激活 → 无崩溃日志。

### 关于 arm64-v8a

本应用是纯 Java 实现，不含任何原生库（`.so`），所以同一个 APK 既能装在 ARMv8 手机上，也能直接装在电脑上的 x86_64 安卓模拟器里。构建脚本已设置 `abiFilters = arm64-v8a`，发布包按 arm64-v8a 命名。

### 隐私

不申请网络权限，不收集、不上传任何数据。无障碍服务仅用于执行系统的「锁定屏幕」动作（`GLOBAL_ACTION_LOCK_SCREEN`），配置为不接收任何事件、不读取窗口内容。

---

## English

A tiny Android app that does exactly one thing: **tap the icon, and the screen locks.**

- 🔒 Tap to lock — transparent, no animation, no recents entry
- 🌏 Chinese / English, follows the system language (and Android 13+ per-app language)
- 🎨 Material 3 Expressive icon (Cookie shape + Material Symbols lock) with Android 13+ themed icon support; the setup screen uses Material You dynamic color on Android 12+ and supports dark mode
- 📦 ~50 KB, no third-party dependencies, no network permission, no data collection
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
| Device admin | Works everywhere | Next unlock requires PIN / pattern / password; deactivate before uninstalling |

If both are on, accessibility is used first. After that, one tap locks the screen.

**Long-press the icon → Settings** to come back to the setup screen at any time.

> [!TIP]
> **Accessibility switch greyed out?** Since Android 13, apps installed from an APK are restricted.
> Open App info → ⋮ (top right) → "Allow restricted settings", then try again. The setup screen has a shortcut button.

### Uninstall

If you activated device admin, long-press the icon → Settings → Deactivate first, then uninstall normally.

### Build

Requires JDK 17 and Android SDK platform 36.

```bash
./gradlew assembleRelease
```

Release signing is read from `keystore.properties` (not committed). Without it, the debug key is used.

### Emulator verification

```bash
scripts/verify_emulator.sh
```

### About arm64-v8a

The app is pure Java with no native libraries, so the same APK runs on ARMv8 phones and on x86_64 emulators on a PC. `abiFilters` is set to `arm64-v8a` and the release asset is named accordingly.

### Privacy

No network permission. Nothing is collected or uploaded. The accessibility service only performs `GLOBAL_ACTION_LOCK_SCREEN` and is configured to receive no events and read no window content.

## License

[MIT](LICENSE)
