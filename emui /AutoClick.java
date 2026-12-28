package e;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.List;

public class AutoClick extends AccessibilityService {
  public static volatile long armUntilMs = 0L;
  private long lastClickMs = 0L;

  @Override
  public void onAccessibilityEvent(AccessibilityEvent event) {
    if (event == null || System.currentTimeMillis() > armUntilMs) {
      return;
    }
    CharSequence pkgCs = event.getPackageName();
    if (pkgCs == null) {
      return;
    }
    String pkg = pkgCs.toString();
    if (!pkg.contains("packageinstaller")) {
      return;
    }
    AccessibilityNodeInfo root = getRootInActiveWindow();
    if (root == null) {
      return;
    }
    try {
      String[] ids = {
        "com.android.packageinstaller:id/ok_button",
        "com.google.android.packageinstaller:id/ok_button",
        "android:id/button1"
      };
      for (String id : ids) {
        List<AccessibilityNodeInfo> byId = root.findAccessibilityNodeInfosByViewId(id);
        if (clickFirst(byId)) {
          return;
        }
      }
      String[] labels = {"Установить", "УСТАНОВИТЬ", "Install", "INSTALL"};
      for (String label : labels) {
        List<AccessibilityNodeInfo> byText = root.findAccessibilityNodeInfosByText(label);
        if (clickFirst(byText)) {
          return;
        }
      }
    } finally {
      root.recycle();
    }
  }

  private boolean clickFirst(List<AccessibilityNodeInfo> nodes) {
    if (nodes == null) {
      return false;
    }
    long now = System.currentTimeMillis();
    if (now - lastClickMs < 600L) {
      return false;
    }
    for (AccessibilityNodeInfo node : nodes) {
      AccessibilityNodeInfo target = node;
      while (target != null && !target.isClickable()) {
        target = target.getParent();
      }
      if (target != null && target.isEnabled()) {
        lastClickMs = now;
        armUntilMs = 0L;
        target.performAction(AccessibilityNodeInfo.ACTION_CLICK);
        return true;
      }
    }
    return false;
  }

  @Override
  public void onInterrupt() {}
}
