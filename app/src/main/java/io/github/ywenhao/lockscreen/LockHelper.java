package io.github.ywenhao.lockscreen;

import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;

/** 锁屏相关的状态判断与执行。 */
final class LockHelper {

    private static final String TAG = "LockScreen";

    private LockHelper() {
    }

    static ComponentName accessibilityComponent(Context context) {
        return new ComponentName(context, LockAccessibilityService.class);
    }

    static ComponentName adminComponent(Context context) {
        return new ComponentName(context, LockAdminReceiver.class);
    }

    /** 系统设置里是否已开启本应用的无障碍服务。 */
    static boolean isAccessibilityEnabled(Context context) {
        String enabled = Settings.Secure.getString(
                context.getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        );
        if (TextUtils.isEmpty(enabled)) {
            return false;
        }

        ComponentName self = accessibilityComponent(context);
        TextUtils.SimpleStringSplitter splitter = new TextUtils.SimpleStringSplitter(':');
        splitter.setString(enabled);

        for (String item : splitter) {
            ComponentName cn = ComponentName.unflattenFromString(item);
            if (self.equals(cn)) {
                return true;
            }
        }
        return false;
    }

    static boolean isAdminActive(Context context) {
        DevicePolicyManager dpm = context.getSystemService(DevicePolicyManager.class);
        return dpm != null && dpm.isAdminActive(adminComponent(context));
    }

    /**
     * 尝试锁屏：优先无障碍（保留生物识别解锁），其次设备管理员。
     *
     * @return 是否已成功发起锁屏
     */
    static boolean tryLock(Context context) {
        return tryAccessibilityLock() || tryAdminLock(context);
    }

    /** 通过无障碍服务锁屏；服务未连接时返回 false。 */
    static boolean tryAccessibilityLock() {
        LockAccessibilityService service = LockAccessibilityService.getInstance();
        if (service != null && service.lockScreen()) {
            Log.i(TAG, "locked via accessibility");
            return true;
        }
        return false;
    }

    /** 通过设备管理员锁屏；未激活时返回 false。 */
    static boolean tryAdminLock(Context context) {
        DevicePolicyManager dpm = context.getSystemService(DevicePolicyManager.class);
        if (dpm == null || !dpm.isAdminActive(adminComponent(context))) {
            return false;
        }

        try {
            dpm.lockNow();
            Log.i(TAG, "locked via device admin");
            return true;
        } catch (SecurityException ignored) {
            return false;
        }
    }
}
