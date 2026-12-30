package io.github.ywenhao.lockscreen

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.WindowManager

/** 透明的桌面入口。锁屏后立即退出，尚未授权时跳转到引导页。 */
class LockActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private var startTime = 0L

    private val attempt = object : Runnable {
        override fun run() {
            if (LockHelper.tryAccessibilityLock()) {
                finish()
                return
            }

            // 刚更新、重启或进程被杀后，先等待已开启的无障碍服务重新连接。
            // 过早退回设备管理员会导致下次解锁必须输密码。
            val waitForA11y = LockHelper.isAccessibilityEnabled(this@LockActivity) &&
                SystemClock.uptimeMillis() - startTime < MAX_WAIT_MS
            if (waitForA11y) {
                handler.postDelayed(this, RETRY_INTERVAL_MS)
                return
            }

            if (LockHelper.tryAdminLock(this@LockActivity)) {
                finish()
                return
            }

            openSetup()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 等待期间透明窗口不拦截桌面触摸。
        window.addFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE)
        startTime = SystemClock.uptimeMillis()
        attempt.run()
    }

    private fun openSetup() {
        val intent = Intent(this, SetupActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
        finish()
    }

    override fun onDestroy() {
        handler.removeCallbacks(attempt)
        super.onDestroy()
    }

    private companion object {
        const val MAX_WAIT_MS = 1500L
        const val RETRY_INTERVAL_MS = 100L
    }
}
