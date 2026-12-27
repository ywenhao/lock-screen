#!/usr/bin/env bash
# 在已启动的模拟器 / 设备上自动验证：
#   安装 → 引导页（中/英）→ 无障碍锁屏 → 设备管理员锁屏 → 界面内取消激活 → 无崩溃
# 用法：scripts/verify_emulator.sh [apk路径] [设备序列号...]
# 默认只在 emulator-* 上运行；无障碍设置会在退出时恢复原值，不影响已开启的其他服务。
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
APK="${1:-${ROOT_DIR}/app/build/outputs/apk/release/app-release.apk}"
shift || true

PKG="io.github.ywenhao.lockscreen"
A11Y="${PKG}/${PKG}.LockAccessibilityService"
ADMIN="${PKG}/.LockAdminReceiver"
SHOT_DIR="${ROOT_DIR}/build/verify"
mkdir -p "${SHOT_DIR}"

if [ "$#" -gt 0 ]; then
    DEVICES=("$@")
else
    mapfile -t DEVICES < <(adb devices | awk 'NR>1 && $2=="device" && $1 ~ /^emulator-/ {print $1}')
fi

if [ "${#DEVICES[@]}" -eq 0 ]; then
    echo "没有可用的模拟器（真机请显式传入序列号）"
    exit 1
fi

# 记录每台设备原本开启的无障碍服务，退出时恢复
declare -A ORIG_A11Y=()

restore_a11y() {
    for dev in "${!ORIG_A11Y[@]}"; do
        local orig="${ORIG_A11Y[$dev]}"
        if [ -z "$orig" ] || [ "$orig" = "null" ]; then
            adb -s "$dev" shell settings delete secure enabled_accessibility_services >/dev/null 2>&1 || true
        else
            adb -s "$dev" shell settings put secure enabled_accessibility_services "$orig" >/dev/null 2>&1 || true
        fi
    done
}
trap restore_a11y EXIT

# 原有服务列表去掉本应用后的值
a11y_without_self() {
    echo "${ORIG_A11Y[$1]}" | tr ':' '\n' | grep -v -x -e "$A11Y" -e "null" -e "" | paste -sd: - || true
}

set_a11y() {
    local s="$1" value="$2"
    if [ -z "$value" ]; then
        adb -s "$s" shell settings delete secure enabled_accessibility_services >/dev/null
    else
        adb -s "$s" shell settings put secure enabled_accessibility_services "$value"
    fi
}

disable_self_a11y() {
    set_a11y "$1" "$(a11y_without_self "$1")"
}

enable_self_a11y() {
    local others
    others="$(a11y_without_self "$1")"
    set_a11y "$1" "${others:+${others}:}${A11Y}"
    adb -s "$1" shell settings put secure accessibility_enabled 1
}

fail() {
    echo "  ✗ $*"
    exit 1
}

wake_and_unlock() {
    local s="$1"
    adb -s "$s" shell input keyevent KEYCODE_WAKEUP
    sleep 1
    adb -s "$s" shell wm dismiss-keyguard
    sleep 2
}

wakefulness() {
    adb -s "$1" shell dumpsys power | grep -oE 'mWakefulness=[A-Za-z]+' | head -1 | cut -d= -f2
}

top_activity() {
    adb -s "$1" shell dumpsys activity activities | grep -m1 -E 'topResumedActivity|mResumedActivity' || true
}

admin_active() {
    adb -s "$1" shell dumpsys device_policy | grep -q "LockAdminReceiver"
}

launch_icon() {
    adb -s "$1" shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
}

# 通过 uiautomator 找到控件中心点并点击
tap_view() {
    local s="$1" res_id="$2"
    # 先把页面滚到底部，避免控件被导航栏遮挡（坐标按屏幕尺寸计算）
    local size w h
    size="$(adb -s "$s" shell wm size | grep -oE '[0-9]+x[0-9]+' | tail -1)"
    w="${size%x*}"
    h="${size#*x}"
    adb -s "$s" shell input swipe $((w / 2)) $((h * 2 / 3)) $((w / 2)) $((h / 6)) 300
    sleep 1
    adb -s "$s" shell uiautomator dump /sdcard/ui.xml >/dev/null
    local bounds
    bounds="$(adb -s "$s" exec-out cat /sdcard/ui.xml \
        | grep -oE "resource-id=\"${PKG}:id/${res_id}\"[^>]*bounds=\"\[[0-9]+,[0-9]+\]\[[0-9]+,[0-9]+\]\"" \
        | grep -oE '\[[0-9]+,[0-9]+\]\[[0-9]+,[0-9]+\]' | head -1)"
    [ -n "$bounds" ] || fail "找不到控件 ${res_id}"
    read -r x1 y1 x2 y2 <<< "$(echo "$bounds" | tr -c '0-9\n' ' ')"
    adb -s "$s" shell input tap $(((x1 + x2) / 2)) $(((y1 + y2) / 2))
}

# 打开设置页（与长按图标 →「设置」快捷方式相同），点「取消激活」
deactivate_admin_via_ui() {
    local s="$1"
    wake_and_unlock "$s"
    adb -s "$s" shell am start -W -n "${PKG}/.SetupActivity" >/dev/null
    sleep 2
    tap_view "$s" btnAdmin
    sleep 2
    if admin_active "$s"; then
        fail "界面内取消激活设备管理员失败"
    fi
    echo "  ✓ 设置页内取消激活设备管理员"
}

expect_locked() {
    local s="$1" label="$2" method="$3"
    local state=""
    for _ in $(seq 1 10); do
        state="$(wakefulness "$s")"
        if [ "$state" != "Awake" ]; then
            adb -s "$s" logcat -d -s LockScreen:I | grep -q "locked via ${method}" \
                || fail "${label}: 屏幕已锁定，但不是通过 ${method} 完成的"
            echo "  ✓ ${label}: 屏幕已锁定 (mWakefulness=${state}, via ${method})"
            return 0
        fi
        sleep 0.5
    done
    fail "${label}: 屏幕未锁定 (mWakefulness=${state})"
}

for s in "${DEVICES[@]}"; do
    release="$(adb -s "$s" shell getprop ro.build.version.release | tr -d '\r')"
    sdk="$(adb -s "$s" shell getprop ro.build.version.sdk | tr -d '\r')"
    echo "== ${s}  Android ${release} (API ${sdk}) =="

    ORIG_A11Y[$s]="$(adb -s "$s" shell settings get secure enabled_accessibility_services | tr -d '\r')"
    adb -s "$s" logcat -b crash -c

    adb -s "$s" install -r "$APK" >/dev/null
    echo "  ✓ 安装成功"

    # 复位：关闭本应用的无障碍服务；若设备管理员仍激活，则在界面内取消
    disable_self_a11y "$s"
    sleep 2
    if admin_active "$s"; then
        deactivate_admin_via_ui "$s"
    fi
    adb -s "$s" shell am force-stop "$PKG"

    # 1) 未授权：点图标应打开引导页（中英文各截一张）
    for loc in zh-CN en-US; do
        adb -s "$s" shell cmd locale set-app-locales "$PKG" --locales "$loc" >/dev/null 2>&1 || true
        adb -s "$s" shell am force-stop "$PKG"
        wake_and_unlock "$s"
        launch_icon "$s"
        sleep 3
        top_activity "$s" | grep -q "SetupActivity" || fail "未授权时没有打开引导页: $(top_activity "$s")"
        adb -s "$s" exec-out screencap -p > "${SHOT_DIR}/setup_api${sdk}_${loc}.png"
        echo "  ✓ 未授权 → 打开引导页 (${loc})"
    done
    adb -s "$s" shell cmd locale set-app-locales "$PKG" --locales "" >/dev/null 2>&1 || true

    # 2) 无障碍方式
    enable_self_a11y "$s"
    sleep 3
    wake_and_unlock "$s"
    adb -s "$s" logcat -b main -c
    launch_icon "$s"
    expect_locked "$s" "无障碍方式" "accessibility"

    # 3) 设备管理员方式
    disable_self_a11y "$s"
    sleep 2
    adb -s "$s" shell dpm set-active-admin --user current "$ADMIN" >/dev/null
    wake_and_unlock "$s"
    adb -s "$s" logcat -b main -c
    launch_icon "$s"
    expect_locked "$s" "设备管理员方式" "device admin"

    # 3b) 两种都开启：必须优先走无障碍（保留生物识别解锁）
    enable_self_a11y "$s"
    sleep 3
    wake_and_unlock "$s"
    adb -s "$s" logcat -b main -c
    launch_icon "$s"
    expect_locked "$s" "两种都开启" "accessibility"
    disable_self_a11y "$s"
    sleep 2

    # 4) 已授权状态的设置页截图，然后在界面内取消激活（卸载前的正常流程）
    wake_and_unlock "$s"
    adb -s "$s" shell am start -W -n "${PKG}/.SetupActivity" >/dev/null
    sleep 2
    adb -s "$s" exec-out screencap -p > "${SHOT_DIR}/setup_api${sdk}_admin_on.png"
    deactivate_admin_via_ui "$s"

    # 5) 无崩溃
    if adb -s "$s" logcat -d -b crash | grep -q "$PKG"; then
        fail "发现崩溃日志"
    fi
    echo "  ✓ 无崩溃日志"

    adb -s "$s" shell input keyevent KEYCODE_HOME
done

echo "全部通过，截图位于 ${SHOT_DIR}"
