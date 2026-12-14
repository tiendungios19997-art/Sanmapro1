package vn.sanmapro.app;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.util.Log;
import android.widget.Toast;

public class SanMaAccessibilityService extends AccessibilityService {

    private static final String TAG = "SanMaPro";
    private long lastNotice = 0;

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        Log.d(TAG, "SANMAPRO SERVICE CONNECTED");
        Toast.makeText(this, "Săn Mã Pro đã kết nối Trợ năng",
                Toast.LENGTH_LONG).show();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null || event.getPackageName() == null) return;

        String packageName = event.getPackageName().toString();

        if (packageName.toLowerCase().contains("shopee")) {
            AccessibilityNodeInfo root = getRootInActiveWindow();
            StringBuilder content = new StringBuilder();

            if (root != null) {
                readNodes(root, content);
                root.recycle();
            }

            Log.d(TAG, "SHOPEE: " + content);

            long now = System.currentTimeMillis();
            if (now - lastNotice > 10000) {
                lastNotice = now;
                Toast.makeText(this, "Săn Mã Pro đang nhận diện Shopee",
                        Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void readNodes(AccessibilityNodeInfo node, StringBuilder output) {
        if (node == null) return;

        CharSequence text = node.getText();
        CharSequence description = node.getContentDescription();

        if (text != null && text.length() > 0) {
            output.append(text).append(" | ");
        }

        if (description != null && description.length() > 0) {
            output.append(description).append(" | ");
        }

        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child != null) {
                readNodes(child, output);
                child.recycle();
            }
        }
    }

    @Override
    public void onInterrupt() {
        Log.d(TAG, "Accessibility interrupted");
    }
}
