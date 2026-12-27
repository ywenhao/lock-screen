package io.github.ywenhao.lockscreen;

import android.app.Activity;
import android.app.admin.DevicePolicyManager;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

/** 引导 / 设置页：开启无障碍服务或设备管理员。 */
public class SetupActivity extends Activity {

    private static final int STATUS_OFF = 0;
    private static final int STATUS_ON = 1;
    private static final int STATUS_NOT_RUNNING = 2;

    /** 从系统设置返回后，服务可能稍后才连接上，延迟再刷新一次。 */
    private static final long RESUME_REFRESH_DELAY_MS = 600;

    /** 取消激活设备管理员是异步的，轮询直到状态变化。 */
    private static final long ADMIN_POLL_INTERVAL_MS = 200;
    private static final long ADMIN_POLL_TIMEOUT_MS = 3000;

    /** 宽屏（横屏 / 平板）下内容的最大宽度。 */
    private static final int MAX_CONTENT_WIDTH_DP = 560;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable refreshRunnable = this::refreshState;
    private long adminPollStart;

    private final Runnable adminPoll = new Runnable() {
        @Override
        public void run() {
            refreshState();

            boolean stillActive = LockHelper.isAdminActive(SetupActivity.this);
            boolean timedOut = SystemClock.uptimeMillis() - adminPollStart > ADMIN_POLL_TIMEOUT_MS;
            if (stillActive && !timedOut) {
                handler.postDelayed(this, ADMIN_POLL_INTERVAL_MS);
            }
        }
    };

    private TextView statusA11y;
    private TextView statusAdmin;
    private TextView a11yNotRunning;
    private View restrictedBlock;
    private Button btnA11y;
    private Button btnAdmin;
    private Button btnLock;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_setup);
        setupEdgeToEdge();
        limitContentWidth();

        statusA11y = findViewById(R.id.statusA11y);
        statusAdmin = findViewById(R.id.statusAdmin);
        a11yNotRunning = findViewById(R.id.a11yNotRunning);
        restrictedBlock = findViewById(R.id.restrictedBlock);
        btnA11y = findViewById(R.id.btnA11y);
        btnAdmin = findViewById(R.id.btnAdmin);
        btnLock = findViewById(R.id.btnLock);

        tintChip(
                findViewById(R.id.badgeRecommended),
                R.color.md_primary_container,
                R.color.md_on_primary_container
        );

        btnA11y.setOnClickListener(v -> openAccessibilitySettings());
        btnAdmin.setOnClickListener(v -> toggleAdmin());
        btnLock.setOnClickListener(v -> lockNow());
        findViewById(R.id.btnAppInfo).setOnClickListener(v -> openAppInfo());
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshState();
        handler.postDelayed(refreshRunnable, RESUME_REFRESH_DELAY_MS);
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(refreshRunnable);
        handler.removeCallbacks(adminPoll);
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    private void refreshState() {
        boolean a11yEnabled = LockHelper.isAccessibilityEnabled(this);
        boolean a11yRunning = LockAccessibilityService.getInstance() != null;
        boolean adminOn = LockHelper.isAdminActive(this);

        int a11yStatus;
        if (a11yEnabled && a11yRunning) {
            a11yStatus = STATUS_ON;
        } else if (a11yEnabled) {
            a11yStatus = STATUS_NOT_RUNNING;
        } else {
            a11yStatus = STATUS_OFF;
        }

        applyStatus(statusA11y, R.string.a11y_title, a11yStatus);
        applyStatus(statusAdmin, R.string.admin_title, adminOn ? STATUS_ON : STATUS_OFF);

        a11yNotRunning.setVisibility(a11yStatus == STATUS_NOT_RUNNING ? View.VISIBLE : View.GONE);

        btnA11y.setText(a11yEnabled ? R.string.a11y_manage : R.string.a11y_enable);
        btnAdmin.setText(adminOn ? R.string.admin_disable : R.string.admin_enable);

        // 「受限制的设置」只存在于 Android 13+，实测只拦截无障碍（设备管理员不受影响），
        // 所以只要无障碍还没开就显示，即使已激活设备管理员也方便用户改用推荐方式
        boolean showRestricted = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && !a11yEnabled;
        restrictedBlock.setVisibility(showRestricted ? View.VISIBLE : View.GONE);

        btnLock.setEnabled(a11yRunning || adminOn);
    }

    private void applyStatus(TextView chip, int titleRes, int status) {
        int textRes;
        int bgRes;
        int fgRes;

        if (status == STATUS_ON) {
            textRes = R.string.status_on;
            bgRes = R.color.md_tertiary_container;
            fgRes = R.color.md_on_tertiary_container;
        } else if (status == STATUS_NOT_RUNNING) {
            textRes = R.string.status_not_running;
            bgRes = R.color.md_error_container;
            fgRes = R.color.md_on_error_container;
        } else {
            textRes = R.string.status_off;
            bgRes = R.color.md_surface_container_high;
            fgRes = R.color.md_on_surface_variant;
        }

        chip.setText(textRes);
        chip.setContentDescription(getString(titleRes) + ": " + getString(textRes));
        tintChip(chip, bgRes, fgRes);
    }

    private void tintChip(TextView chip, int bgColorRes, int textColorRes) {
        chip.setBackgroundTintList(ColorStateList.valueOf(getColor(bgColorRes)));
        chip.setTextColor(getColor(textColorRes));
    }

    private void openAccessibilitySettings() {
        ComponentName service = LockHelper.accessibilityComponent(this);
        Intent intent = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);

        // 部分系统支持高亮定位到本应用的条目
        String key = service.flattenToString();
        Bundle args = new Bundle();
        args.putString(":settings:fragment_args_key", key);
        intent.putExtra(":settings:fragment_args_key", key);
        intent.putExtra(":settings:show_fragment_args", args);

        startOrFallback(intent);
    }

    private void openAppInfo() {
        Intent intent = new Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", getPackageName(), null)
        );
        startOrFallback(intent);
    }

    private void toggleAdmin() {
        ComponentName admin = LockHelper.adminComponent(this);

        if (LockHelper.isAdminActive(this)) {
            DevicePolicyManager dpm = getSystemService(DevicePolicyManager.class);
            if (dpm != null) {
                dpm.removeActiveAdmin(admin);
            }
            handler.removeCallbacks(adminPoll);
            adminPollStart = SystemClock.uptimeMillis();
            handler.postDelayed(adminPoll, ADMIN_POLL_INTERVAL_MS);
            return;
        }

        Intent intent = new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
        intent.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin);
        intent.putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                getString(R.string.admin_explanation)
        );
        startOrFallback(intent);
    }

    private void lockNow() {
        if (!LockHelper.tryLock(this)) {
            Toast.makeText(this, R.string.toast_lock_failed, Toast.LENGTH_SHORT).show();
        }
    }

    private boolean tryStart(Intent intent) {
        try {
            startActivity(intent);
            return true;
        } catch (ActivityNotFoundException | SecurityException e) {
            return false;
        }
    }

    private void startOrFallback(Intent intent) {
        if (!tryStart(intent)) {
            tryStart(new Intent(Settings.ACTION_SETTINGS));
        }
    }

    /** 宽屏时限制内容宽度并居中，避免卡片被拉得过宽。 */
    private void limitContentWidth() {
        if (getResources().getConfiguration().screenWidthDp <= MAX_CONTENT_WIDTH_DP) {
            return;
        }

        View content = findViewById(R.id.content);
        float density = getResources().getDisplayMetrics().density;
        content.getLayoutParams().width = Math.round(MAX_CONTENT_WIDTH_DP * density);
        content.requestLayout();
    }

    /** Android 15+ 强制全面屏；Android 11+ 主动开启，并按系统栏留出内边距。 */
    private void setupEdgeToEdge() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            return;
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            // Android 15+ 已强制全面屏，无需再调用
            getWindow().setDecorFitsSystemWindows(false);
        }

        View root = findViewById(R.id.root);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout()
            );
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return WindowInsets.CONSUMED;
        });
    }
}
