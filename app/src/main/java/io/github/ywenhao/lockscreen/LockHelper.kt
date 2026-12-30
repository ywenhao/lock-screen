package io.github.ywenhao.lockscreen

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.util.Log

/** 锁屏相关的状态判断与执行。 */
internal object LockHelper {
    private const val TAG = "LockScreen"

    fun accessibilityComponent(context: Context) =
        ComponentName(context, LockAccessibilityService::class.java)

    fun adminComponent(context: Context) =
        ComponentName(context, LockAdminReceiver::class.java)

    /** 系统设置里是否已开启本应用的无障碍服务。 */
    fun isAccessibilityEnabled(context: Context): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        )
        if (enabled.isNullOrEmpty()) return false

        val self = accessibilityComponent(context)
        return enabled.splitToSequence(':').any { ComponentName.unflattenFromString(it) == self }
    }

    fun isAdminActive(context: Context): Boolean {
        val dpm = context.getSystemService(DevicePolicyManager::class.java)
        return dpm?.isAdminActive(adminComponent(context)) == true
    }

    /** 优先通过无障碍服务锁屏，保留生物识别解锁。 */
    fun tryLock(context: Context): Boolean = tryAccessibilityLock() || tryAdminLock(context)

    fun tryAccessibilityLock(): Boolean {
        if (LockAccessibilityService.instance?.lockScreen() != true) return false

        Log.i(TAG, "locked via accessibility")
        return true
    }

    fun tryAdminLock(context: Context): Boolean {
        val dpm = context.getSystemService(DevicePolicyManager::class.java) ?: return false
        if (!dpm.isAdminActive(adminComponent(context))) return false

        return try {
            dpm.lockNow()
            Log.i(TAG, "locked via device admin")
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
