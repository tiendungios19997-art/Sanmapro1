package vn.sanmapro.app;

import android.accessibilityservice.AccessibilityService;
import android.content.SharedPreferences;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Reads visible Shopee accessibility text and stores voucher-like entries.
 * This stage is observational only: it does not tap, apply vouchers, or place orders.
 */
public class SanMaAccessibilityService extends AccessibilityService {
    private static final String TAG = "SanMaPro";
    private static final String PREFS = "sanma_data";
    private static final String KEY_OBSERVED = "observed_vouchers";
    private static final int MAX_ITEMS = 60;
    private long lastConnectedNotice = 0L;
    private String lastSnapshot = "";
    private long lastVoucherOpenAt = 0L;

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        prefs().edit().putBoolean("shopee_accessibility_ready", true).apply();
        Log.i(TAG, "Accessibility service connected");
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null || event.getPackageName() == null) return;
        String packageName = event.getPackageName().toString();
        if (!packageName.toLowerCase(Locale.ROOT).contains("shopee")) return;

        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;

        try {
            List<String> visibleTexts = new ArrayList<>();
            collectVisibleText(root, visibleTexts, 0);
            tryOpenVoucherList(root);
            processSnapshot(packageName, visibleTexts);
        } finally {
            root.recycle();
        }
    }

    private void tryOpenVoucherList(AccessibilityNodeInfo node) {
        if (node == null || !node.isVisibleToUser()) return;

        long now = System.currentTimeMillis();
        if (now - lastVoucherOpenAt < 2000L) return;

        String text = node.getText() == null ? "" :
                node.getText().toString().toLowerCase(Locale.ROOT);
        String desc = node.getContentDescription() == null ? "" :
                node.getContentDescription().toString().toLowerCase(Locale.ROOT);

        boolean match = text.contains("shopee voucher")
                || text.contains("xem voucher")
                || text.contains("chọn voucher")
                || text.contains("chon voucher")
                || desc.contains("shopee voucher")
                || desc.contains("xem voucher")
                || desc.contains("chọn voucher")
                || desc.contains("chon voucher");

        if (match) {
            lastVoucherOpenAt = now;
            Log.i(TAG, "Voucher node: text=" + text + ", desc=" + desc
                    + ", clickable=" + node.isClickable()
                    + ", enabled=" + node.isEnabled());
            if (clickVoucherNode(node)) {
                Log.i(TAG, "Voucher click action succeeded");
            } else {
                Log.w(TAG, "Voucher click action failed");
            }
            return;
        }

        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child == null) continue;
            try {
                tryOpenVoucherList(child);
            } finally {
                child.recycle();
            }
            if (System.currentTimeMillis() - lastVoucherOpenAt < 2000L) return;
        }
    }

    private boolean clickVoucherNode(AccessibilityNodeInfo node) {
        if (node == null || !node.isVisibleToUser() || !node.isEnabled()) {
            return false;
        }

        if (node.isClickable()) {
            return node.performAction(AccessibilityNodeInfo.ACTION_CLICK);
        }

        AccessibilityNodeInfo parent = node.getParent();
        if (parent == null) return false;

        try {
            if (parent.isVisibleToUser()
                    && parent.isEnabled()
                    && parent.isClickable()) {
                return parent.performAction(AccessibilityNodeInfo.ACTION_CLICK);
            }
        } finally {
            parent.recycle();
        }
        return false;
    }

    private String collectVisibleText(AccessibilityNodeInfo node, List<String> output, int depth) {
        if (node == null || depth > 35) return "";

        StringBuilder combined = new StringBuilder();

        if (node.isVisibleToUser()) {
            appendNodeText(combined, node.getText());
            appendNodeText(combined, node.getContentDescription());
        }

        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child != null) {
                try {
                    String childText = collectVisibleText(child, output, depth + 1);
                    if (!childText.isEmpty()) {
                        if (combined.length() > 0) combined.append(" ");
                        combined.append(childText);
                    }
                } finally {
                    child.recycle();
                }
            }
        }

        String result = combined.toString().trim();
        if (!result.isEmpty()) {
            addText(output, result);
            String lower = result.toLowerCase(Locale.ROOT);
            if (result.length() <= 1800 && lower.contains("%")
                    && (lower.contains("giảm tối đa") || lower.contains("giam toi da")
                    || lower.contains("tối đa") || lower.contains("toi da"))) {
                if (!output.contains(result)) output.add(result);
            }
        }
        return result;
    }

    private void appendNodeText(StringBuilder out, CharSequence value) {
        if (value == null) return;
        String text = value.toString().replace('\n', ' ').replace('\r', ' ').trim();
        if (text.length() < 2 || text.length() > 240) return;
        if (out.length() > 0) out.append(" ");
        out.append(text);
    }

    private void addText(List<String> output, CharSequence value) {
        if (value == null) return;
        String text = value.toString().replace('\n', ' ').replace('\r', ' ').trim();
        if (text.length() < 2 || text.length() > 240) return;
        if (!output.contains(text)) output.add(text);
    }

    private void processSnapshot(String packageName, List<String> texts) {
        StringBuilder snapshot = new StringBuilder();
        for (String value : texts) snapshot.append(value).append(" | ");
        String current = snapshot.toString();
        long now = System.currentTimeMillis();

        SharedPreferences.Editor editor = prefs().edit()
                .putBoolean("shopee_seen", true)
                .putString("last_shopee_package", packageName)
                .putLong("last_shopee_scan_at", now)
                .putString("last_shopee_snapshot", current.length() > 12000
                        ? current.substring(0, 12000) : current);

        if (!current.equals(lastSnapshot)) {
            lastSnapshot = current;
            Set<String> saved = new LinkedHashSet<>(prefs().getStringSet(KEY_OBSERVED, new HashSet<String>()));
            int before = saved.size();
            for (String value : texts) {
                if (looksLikeVoucher(value)) saved.add(value);
            }
            while (saved.size() > MAX_ITEMS) {
                String first = saved.iterator().next();
                saved.remove(first);
            }
            if (saved.size() != before) {
                editor.putStringSet(KEY_OBSERVED, saved);
                Log.i(TAG, "Detected voucher-like text. Total=" + saved.size());
            }
        }

        String joined = current.toLowerCase(Locale.ROOT);
        boolean voucherPrompt = joined.contains("xem voucher")
                || joined.contains("chọn voucher")
                || joined.contains("chon voucher")
                || joined.contains("áp dụng")
                || joined.contains("ap dung");
        editor.putBoolean("voucher_prompt_detected", voucherPrompt);
        editor.apply();

        if (now - lastConnectedNotice > 30000L) {
            lastConnectedNotice = now;
            Log.d(TAG, "Shopee screen observed");
        }
    }

    private boolean looksLikeVoucher(String value) {
        String s = value.toLowerCase(Locale.ROOT);
        boolean hasVoucherWord = s.contains("voucher") || s.contains("mã giảm")
                || s.contains("ma giam") || s.contains("freeship")
                || s.contains("giảm giá") || s.contains("giam gia")
                || s.contains("giảm tối đa") || s.contains("giam toi da")
                || s.contains("xu");
        boolean hasDiscountSignal = s.contains("%") || s.contains("đ") || s.contains("đơn")
                || s.contains("don") || s.matches(".*\\b[0-9][0-9.,]*\\b.*");
        return hasVoucherWord && (hasDiscountSignal || s.contains("voucher"));
    }

    private SharedPreferences prefs() {
        return getSharedPreferences(PREFS, MODE_PRIVATE);
    }

    @Override
    public void onInterrupt() {
        prefs().edit().putBoolean("shopee_accessibility_ready", false).apply();
        Log.w(TAG, "Accessibility interrupted");
    }

    @Override
    public void onDestroy() {
        prefs().edit().putBoolean("shopee_accessibility_ready", false).apply();
        super.onDestroy();
    }
}
