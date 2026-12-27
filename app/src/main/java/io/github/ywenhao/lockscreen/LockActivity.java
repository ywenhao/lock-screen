package io.github.ywenhao.lockscreen;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.WindowManager;

/**
 * 桌面图标入口。界面透明，能锁屏就立刻锁屏并退出；
 * 尚未授权时跳转到引导页。
 */
public class LockActivity extends Activity {

    /** 无障碍已开启但服务尚未连上时的最长等待时间。 */
    private static final long MAX_WAIT_MS = 1500;
    private static final long RETRY_INTERVAL_MS = 100;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private long startTime;

    private final Runnable attempt = new Runnable() {
        @Override
        public void run() {
            // 1) 优先无障碍（保留指纹 / 人脸解锁）
            if (LockHelper.tryAccessibilityLock()) {
                finish();
                return;
            }

            // 2) 无障碍已开启但服务还没连上（刚更新 / 重启 / 进程被杀）：
            //    先只等无障碍，避免过早退回设备管理员导致下次解锁必须输密码
            boolean waitForA11y = LockHelper.isAccessibilityEnabled(LockActivity.this)
                    && SystemClock.uptimeMillis() - startTime < MAX_WAIT_MS;
            if (waitForA11y) {
                handler.postDelayed(this, RETRY_INTERVAL_MS);
                return;
            }

            // 3) 退回设备管理员
            if (LockHelper.tryAdminLock(LockActivity.this)) {
                finish();
                return;
            }

            // 4) 都不可用：打开引导页
            openSetup();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 透明窗口不拦截触摸，等待期间也不会"卡住"桌面
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);

        startTime = SystemClock.uptimeMillis();
        attempt.run();
    }

    private void openSetup() {
        Intent intent = new Intent(this, SetupActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(attempt);
        super.onDestroy();
    }
}
