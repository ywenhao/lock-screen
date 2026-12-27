package io.github.ywenhao.lockscreen;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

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

    private final Runnable retry = new Runnable() {
        @Override
        public void run() {
            if (LockHelper.tryLock(LockActivity.this)) {
                finish();
                return;
            }

            boolean waiting = LockHelper.isAccessibilityEnabled(LockActivity.this)
                    && System.currentTimeMillis() - startTime < MAX_WAIT_MS;

            if (waiting) {
                handler.postDelayed(this, RETRY_INTERVAL_MS);
            } else {
                openSetup();
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        startTime = System.currentTimeMillis();
        retry.run();
    }

    private void openSetup() {
        Intent intent = new Intent(this, SetupActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(retry);
        super.onDestroy();
    }
}
