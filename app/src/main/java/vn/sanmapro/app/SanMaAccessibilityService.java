package vn.sanmapro.app;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.util.Log;

public class SanMaAccessibilityService extends AccessibilityService {

    private static final String TAG = "SanMaPro";

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null) return;

        String packageName = String.valueOf(event.getPackageName());

        if (packageName.contains("shopee")) {
            CharSequence text = event.getText().isEmpty()
                    ? "" : event.getText().toString();

            Log.d(TAG, "Shopee event: " + event.getEventType()
                    + " | " + text);
        }
    }

    @Override
    public void onInterrupt() {
        Log.d(TAG, "Accessibility interrupted");
    }
}
