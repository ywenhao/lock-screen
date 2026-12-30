package io.github.ywenhao.lockscreen

import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.res.ColorStateList
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.View
import android.view.WindowInsets
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import kotlin.math.roundToInt

/** 引导 / 设置页：开启无障碍服务或设备管理员。 */
class SetupActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private val refreshRunnable = Runnable(::refreshState)
    private var adminPollStart = 0L

    private val adminPoll = object : Runnable {
        override fun run() {
            refreshState()

            val stillActive = LockHelper.isAdminActive(this@SetupActivity)
            val timedOut = SystemClock.uptimeMillis() - adminPollStart > ADMIN_POLL_TIMEOUT_MS
            if (stillActive && !timedOut) {
                handler.postDelayed(this, ADMIN_POLL_INTERVAL_MS)
            }
        }
    }

    private lateinit var statusA11y: TextView
    private lateinit var statusAdmin: TextView
    private lateinit var a11yNotRunning: TextView
    private lateinit var restrictedBlock: View
    private lateinit var btnA11y: Button
    private lateinit var btnAdmin: Button
    private lateinit var btnLock: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_setup)
        setupEdgeToEdge()
        limitContentWidth()

        statusA11y = requireViewById(R.id.statusA11y)
        statusAdmin = requireViewById(R.id.statusAdmin)
        a11yNotRunning = requireViewById(R.id.a11yNotRunning)
        restrictedBlock = requireViewById(R.id.restrictedBlock)
        btnA11y = requireViewById(R.id.btnA11y)
        btnAdmin = requireViewById(R.id.btnAdmin)
        btnLock = requireViewById(R.id.btnLock)

        tintChip(
            requireViewById<TextView>(R.id.badgeRecommended),
            R.color.md_primary_container,
            R.color.md_on_primary_container
        )

        btnA11y.setOnClickListener { openAccessibilitySettings() }
        btnAdmin.setOnClickListener { toggleAdmin() }
        btnLock.setOnClickListener { lockNow() }
        requireViewById<View>(R.id.btnAppInfo).setOnClickListener { openAppInfo() }
    }

    override fun onResume() {
        super.onResume()
        refreshState()
        handler.postDelayed(refreshRunnable, RESUME_REFRESH_DELAY_MS)
    }

    override fun onPause() {
        handler.removeCallbacks(refreshRunnable)
        handler.removeCallbacks(adminPoll)
        super.onPause()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun refreshState() {
        val a11yEnabled = LockHelper.isAccessibilityEnabled(this)
        val a11yRunning = LockAccessibilityService.instance != null
        val adminOn = LockHelper.isAdminActive(this)

        val a11yStatus = when {
            !a11yEnabled -> STATUS_OFF
            a11yRunning -> STATUS_ON
            else -> STATUS_NOT_RUNNING
        }

        applyStatus(statusA11y, R.string.a11y_title, a11yStatus)
        applyStatus(statusAdmin, R.string.admin_title, if (adminOn) STATUS_ON else STATUS_OFF)

        a11yNotRunning.visibility =
            if (a11yStatus == STATUS_NOT_RUNNING) View.VISIBLE else View.GONE

        btnA11y.setText(if (a11yEnabled) R.string.a11y_manage else R.string.a11y_enable)
        btnAdmin.setText(if (adminOn) R.string.admin_disable else R.string.admin_enable)

        // 「受限制的设置」只存在于 Android 13+，实测只拦截无障碍（设备管理员不受影响），
        // 所以只要无障碍还没开就显示，即使已激活设备管理员也方便用户改用推荐方式
        val showRestricted = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !a11yEnabled
        restrictedBlock.visibility = if (showRestricted) View.VISIBLE else View.GONE

        btnLock.isEnabled = a11yRunning || adminOn
    }

    private fun applyStatus(chip: TextView, titleRes: Int, status: Int) {
        val textRes: Int
        val bgRes: Int
        val fgRes: Int

        if (status == STATUS_ON) {
            textRes = R.string.status_on
            bgRes = R.color.md_tertiary_container
            fgRes = R.color.md_on_tertiary_container
        } else if (status == STATUS_NOT_RUNNING) {
            textRes = R.string.status_not_running
            bgRes = R.color.md_error_container
            fgRes = R.color.md_on_error_container
        } else {
            textRes = R.string.status_off
            bgRes = R.color.md_surface_container_high
            fgRes = R.color.md_on_surface_variant
        }

        chip.setText(textRes)
        chip.contentDescription = "${getString(titleRes)}: ${getString(textRes)}"
        tintChip(chip, bgRes, fgRes)
    }

    private fun tintChip(chip: TextView, bgColorRes: Int, textColorRes: Int) {
        chip.backgroundTintList = ColorStateList.valueOf(getColor(bgColorRes))
        chip.setTextColor(getColor(textColorRes))
    }

    private fun openAccessibilitySettings() {
        val service = LockHelper.accessibilityComponent(this)
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)

        // 部分系统支持高亮定位到本应用的条目
        val key = service.flattenToString()
        val args = Bundle()
        args.putString(":settings:fragment_args_key", key)
        intent.putExtra(":settings:fragment_args_key", key)
        intent.putExtra(":settings:show_fragment_args", args)

        startOrFallback(intent)
    }

    private fun openAppInfo() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", packageName, null)
        )
        startOrFallback(intent)
    }

    private fun toggleAdmin() {
        val admin = LockHelper.adminComponent(this)

        if (LockHelper.isAdminActive(this)) {
            getSystemService(DevicePolicyManager::class.java)?.removeActiveAdmin(admin)
            handler.removeCallbacks(adminPoll)
            adminPollStart = SystemClock.uptimeMillis()
            handler.postDelayed(adminPoll, ADMIN_POLL_INTERVAL_MS)
            return
        }

        val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
        intent.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin)
        intent.putExtra(
            DevicePolicyManager.EXTRA_ADD_EXPLANATION,
            getString(R.string.admin_explanation)
        )
        startOrFallback(intent)
    }

    private fun lockNow() {
        if (!LockHelper.tryLock(this)) {
            Toast.makeText(this, R.string.toast_lock_failed, Toast.LENGTH_SHORT).show()
        }
    }

    private fun tryStart(intent: Intent): Boolean {
        try {
            startActivity(intent)
            return true
        } catch (e: ActivityNotFoundException) {
            return false
        } catch (e: SecurityException) {
            return false
        }
    }

    private fun startOrFallback(intent: Intent) {
        if (!tryStart(intent)) {
            tryStart(Intent(Settings.ACTION_SETTINGS))
        }
    }

    /** 宽屏时限制内容宽度并居中，避免卡片被拉得过宽。 */
    private fun limitContentWidth() {
        if (resources.configuration.screenWidthDp <= MAX_CONTENT_WIDTH_DP) {
            return
        }

        val content = requireViewById<View>(R.id.content)
        val density = resources.displayMetrics.density
        content.layoutParams.width = (MAX_CONTENT_WIDTH_DP * density).roundToInt()
        content.requestLayout()
    }

    /** Android 15+ 强制全面屏；Android 11+ 主动开启，并按系统栏留出内边距。 */
    private fun setupEdgeToEdge() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            return
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            // Android 15+ 已强制全面屏，无需再调用
            @Suppress("DEPRECATION")
            window.setDecorFitsSystemWindows(false)
        }

        val root = requireViewById<View>(R.id.root)
        root.setOnApplyWindowInsetsListener { v, insets ->
            val bars = insets.getInsets(
                WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
            )
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            WindowInsets.CONSUMED
        }
    }

    private companion object {
        const val STATUS_OFF = 0
        const val STATUS_ON = 1
        const val STATUS_NOT_RUNNING = 2

        /** 从系统设置返回后，服务可能稍后才连接上，延迟再刷新一次。 */
        const val RESUME_REFRESH_DELAY_MS = 600L

        /** 取消激活设备管理员是异步的，轮询直到状态变化。 */
        const val ADMIN_POLL_INTERVAL_MS = 200L
        const val ADMIN_POLL_TIMEOUT_MS = 3000L

        /** 宽屏（横屏 / 平板）下内容的最大宽度。 */
        const val MAX_CONTENT_WIDTH_DP = 560
    }
}
