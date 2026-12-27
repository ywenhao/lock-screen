package io.github.ywenhao.lockscreen;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.view.accessibility.AccessibilityEvent;

/**
 * 只用于执行系统「锁定屏幕」全局动作，不读取任何窗口内容、不监听任何事件。
 */
public class LockAccessibilityService extends AccessibilityService {

    private static volatile LockAccessibilityService instance;

    static LockAccessibilityService getInstance() {
        return instance;
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
    }

    @Override
    public boolean onUnbind(Intent intent) {
        instance = null;
        return super.onUnbind(intent);
    }

    @Override
    public void onDestroy() {
        instance = null;
        super.onDestroy();
    }

    boolean lockScreen() {
        return performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // 不处理任何事件
    }

    @Override
    public void onInterrupt() {
        // 无需处理
    }
}
