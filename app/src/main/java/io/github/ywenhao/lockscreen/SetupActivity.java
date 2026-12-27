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
import android.provider.Settings;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

/** 引导页：开启无障碍服务或设备管理员。 */
public class SetupActivity extends Activity {

    private TextView statusA11y;
    private TextView statusAdmin;
    private TextView badgeRecommended;
    private TextView a11yHint;
    private Button btnA11y;
    private Button btnAppInfo;
    private Button btnAdmin;
    private Button btnLock;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_setup);
        setupEdgeToEdge();

        statusA11y = findViewById(R.id.statusA11y);
        statusAdmin = findViewById(R.id.statusAdmin);
        badgeRecommended = findViewById(R.id.badgeRecommended);
        a11yHint = findViewById(R.id.a11yHint);
        btnA11y = findViewById(R.id.btnA11y);
        btnAppInfo = findViewById(R.id.btnAppInfo);
        btnAdmin = findViewById(R.id.btnAdmin);
        btnLock = findViewById(R.id.btnLock);

        tintChip(
                badgeRecommended,
                R.color.md_primary_container,
                R.color.md_on_primary_container
        );

        btnA11y.setOnClickListener(v -> openAccessibilitySettings());
        btnAppInfo.setOnClickListener(v -> openAppInfo());
        btnAdmin.setOnClickListener(v -> toggleAdmin());
        btnLock.setOnClickListener(v -> lockNow());
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshState();
    }

    private void refreshState() {
        boolean a11yOn = LockHelper.isAccessibilityEnabled(this);
        boolean adminOn = LockHelper.isAdminActive(this);

        applyStatus(statusA11y, a11yOn);
        applyStatus(statusAdmin, adminOn);

        btnA11y.setText(a11yOn ? R.string.a11y_manage : R.string.a11y_enable);
        btnAdmin.setText(adminOn ? R.string.admin_disable : R.string.admin_enable);

        // 已开启后隐藏「受限设置」提示
        int hintVisibility = a11yOn ? View.GONE : View.VISIBLE;
        a11yHint.setVisibility(hintVisibility);
        btnAppInfo.setVisibility(hintVisibility);

        btnLock.setEnabled(a11yOn || adminOn);
    }

    private void applyStatus(TextView chip, boolean on) {
        chip.setText(on ? R.string.status_on : R.string.status_off);
        if (on) {
            tintChip(chip, R.color.md_tertiary_container, R.color.md_on_tertiary_container);
        } else {
            tintChip(chip, R.color.md_surface_container_high, R.color.md_on_surface_variant);
        }
    }

    private void tintChip(TextView chip, int bgColorRes, int textColorRes) {
        chip.setBackgroundTintList(ColorStateList.valueOf(getColor(bgColorRes)));
        chip.setTextColor(getColor(textColorRes));
    }

    private void openAccessibilitySettings() {
        Intent intent = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);

        // 部分系统支持高亮定位到本应用的条目
        String key = LockHelper.accessibilityComponent(this).flattenToString();
        Bundle args = new Bundle();
        args.putString(":settings:fragment_args_key", key);
        intent.putExtra(":settings:fragment_args_key", key);
        intent.putExtra(":settings:show_fragment_args", args);

        safeStart(intent);
    }

    private void openAppInfo() {
        Intent intent = new Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", getPackageName(), null)
        );
        safeStart(intent);
    }

    private void toggleAdmin() {
        ComponentName admin = LockHelper.adminComponent(this);

        if (LockHelper.isAdminActive(this)) {
            DevicePolicyManager dpm = getSystemService(DevicePolicyManager.class);
            if (dpm != null) {
                dpm.removeActiveAdmin(admin);
            }
            // 取消激活是异步的，稍后刷新
            btnAdmin.postDelayed(this::refreshState, 500);
            return;
        }

        Intent intent = new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
        intent.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin);
        intent.putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                getString(R.string.admin_explanation)
        );
        safeStart(intent);
    }

    private void lockNow() {
        if (!LockHelper.tryLock(this)) {
            Toast.makeText(this, R.string.toast_lock_failed, Toast.LENGTH_SHORT).show();
        }
    }

    private void safeStart(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            safeStartFallback();
        }
    }

    private void safeStartFallback() {
        try {
            startActivity(new Intent(Settings.ACTION_SETTINGS));
        } catch (ActivityNotFoundException ignored) {
            // 极少数设备没有设置页
        }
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
