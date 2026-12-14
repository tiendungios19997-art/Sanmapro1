package vn.sanmapro.app;

import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class FloatingPanelService extends Service {
    private WindowManager wm;
    private View panel;
    private WindowManager.LayoutParams params;
    private LinearLayout root, content;
    private View compactView;
    private WindowManager.LayoutParams compactParams;
    private TextView status, clock, collapse;
    private LinearLayout huntTab, dealTab;
    private boolean expanded = true;
    private boolean running = false;
    private final Handler handler = new Handler();
    private final Runnable clockTask = new Runnable() {
        @Override public void run() {
            if (clock != null) clock.setText(new SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault()).format(new Date()));
            handler.postDelayed(this, 50);
        }
    };

    @Override public void onCreate() {
        super.onCreate();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        buildPanel();
        handler.post(clockTask);
    }

    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }
    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); return d;
    }
    private TextView text(String value, int size, boolean bold) {
        TextView t = new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(Color.WHITE);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        t.setGravity(Gravity.CENTER_VERTICAL); return t;
    }
    private LinearLayout row() {
        LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.HORIZONTAL); l.setGravity(Gravity.CENTER_VERTICAL); return l;
    }
    private LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w < 0 ? w : dp(w), h < 0 ? h : dp(h)); }
    private void addGap(LinearLayout parent, int height) { View v = new View(this); parent.addView(v, lp(1, height)); }

    private void buildPanel() {
        root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setBackground(shape(0xFF17171D, 22));
        root.setClipToOutline(true);

        // Header
        LinearLayout header = row(); header.setPadding(dp(14), dp(10), dp(10), dp(10)); header.setBackground(shape(0xFFF4512D, 20));
        TextView title = text("Săn Mã Pro", 17, true); header.addView(title, new LinearLayout.LayoutParams(0, dp(42), 1));
        TextView close = text("×", 28, false); close.setGravity(Gravity.CENTER); close.setBackground(shape(0x33FFFFFF, 30)); header.addView(close, lp(42, 42));
        close.setOnClickListener(v -> stopSelf());
        root.addView(header, lp(-1, 62));
        attachDrag(header);

        content = new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL); content.setPadding(dp(12), dp(12), dp(12), dp(12));
        ScrollView scroll = new ScrollView(this); scroll.setFillViewport(true); scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        // Tabs
        LinearLayout tabs = row(); tabs.setPadding(dp(4), dp(4), dp(4), dp(4)); tabs.setBackground(shape(0xFF25252E, 16));
        huntTab = tab("Săn mã", true); dealTab = tab("Deal SVIP", false);
        tabs.addView(huntTab, new LinearLayout.LayoutParams(0, dp(42), 1));
        tabs.addView(dealTab, new LinearLayout.LayoutParams(0, dp(42), 1));
        content.addView(tabs, lp(-1, 50));
        huntTab.setOnClickListener(v -> showHunt()); dealTab.setOnClickListener(v -> showDeal());
        showHunt();

        // Footer
        LinearLayout footer = row(); footer.setPadding(dp(12), dp(8), dp(12), dp(8)); footer.setBackground(shape(0xFFF04B2D, 18));
        collapse = text("⌃", 24, true); collapse.setGravity(Gravity.CENTER); footer.addView(collapse, lp(42, 48));
        collapse.setOnClickListener(v -> toggleExpanded());
        LinearLayout info = new LinearLayout(this); info.setOrientation(LinearLayout.VERTICAL); info.setGravity(Gravity.CENTER);
        clock = text("--:--:--", 20, true); clock.setGravity(Gravity.CENTER);
        status = text("● Service đã kết nối", 12, false); status.setGravity(Gravity.CENTER);
        info.addView(clock); info.addView(status); footer.addView(info, new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(footer, lp(-1, 64));

        int type = Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE;
        params = new WindowManager.LayoutParams(dp(330), dp(570), type,
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.RIGHT; params.x = dp(12); params.y = dp(90);
        wm.addView(root, params); panel = root;
    }

    private LinearLayout tab(String label, boolean selected) {
        LinearLayout t = new LinearLayout(this); t.setGravity(Gravity.CENTER); t.setBackground(shape(selected ? 0xFFF4512D : 0xFF25252E, 13));
        TextView tv = text(label, 14, true); tv.setGravity(Gravity.CENTER); t.addView(tv); return t;
    }
    private void selectTabs(boolean hunt) {
        huntTab.setBackground(shape(hunt ? 0xFFF4512D : 0xFF25252E, 13));
        dealTab.setBackground(shape(hunt ? 0xFF25252E : 0xFFF4512D, 13));
    }
    private void clearContent() {
        // Preserve the tabs at index zero.
        while (content.getChildCount() > 1) content.removeViewAt(1);
    }
    private TextView heading(String s) { TextView t = text(s, 15, true); t.setPadding(dp(2), dp(10), dp(2), dp(8)); return t; }
    private void showHunt() {
        selectTabs(true);
        clearContent();

        LinearLayout percent = row();
        TextView percentLabel = text("◆  Săn theo % + giảm tối đa", 14, false);
        percent.addView(percentLabel, new LinearLayout.LayoutParams(0, dp(48), 1));
        Switch percentSwitch = new Switch(this);
        percentSwitch.setChecked(prefs().getBoolean("hunt_percent_filter", true));
        percentSwitch.setOnCheckedChangeListener((button, checked) ->
                prefs().edit().putBoolean("hunt_percent_filter", checked).apply());
        percent.addView(percentSwitch);
        content.addView(percent, lp(-1, 48));

        EditText minPercent = timeInput(prefs().getString("min_percent", "30"));
        EditText minCap = timeInput(prefs().getString("min_cap", "100000"));
        minPercent.setInputType(2);
        minCap.setInputType(2);
        minPercent.setHint("%");
        minCap.setHint("đồng");

        content.addView(heading("Điều kiện voucher"));
        LinearLayout percentRow = row();
        percentRow.addView(text("% giảm tối thiểu", 13, false),
                new LinearLayout.LayoutParams(0, dp(44), 1));
        percentRow.addView(minPercent, lp(105, 42));
        content.addView(percentRow, lp(-1, 46));

        LinearLayout capRow = row();
        capRow.addView(text("Giảm tối đa tối thiểu (đ)", 13, false),
                new LinearLayout.LayoutParams(0, dp(44), 1));
        capRow.addView(minCap, lp(125, 42));
        content.addView(capRow, lp(-1, 46));

        Button applyFilter = actionButton("Lưu và lọc voucher", 0xFF3A8D65);
        content.addView(applyFilter, lp(-1, 46));

        content.addView(heading("Voucher phù hợp (dữ liệu mẫu)"));
        LinearLayout voucherBox = new LinearLayout(this);
        voucherBox.setOrientation(LinearLayout.VERTICAL);
        voucherBox.setPadding(dp(10), dp(6), dp(10), dp(6));
        voucherBox.setBackground(shape(0xFF25252E, 14));

        String[] voucherNames = {
                "Giảm 50% · tối đa 1.200.000đ",
                "Giảm 30% · tối đa 100.000đ",
                "Giảm 40% · tối đa 500.000đ",
                "Freeship",
                "Voucher Shopee VIP"
        };
        int[] voucherPercents = {50, 30, 40, 0, 0};
        int[] voucherCaps = {1200000, 100000, 500000, 0, 0};

        Runnable renderVouchers = () -> {
            voucherBox.removeAllViews();
            int minP = 0;
            int minC = 0;
            try { minP = Integer.parseInt(minPercent.getText().toString().trim()); }
            catch (Exception ignored) {}
            try { minC = Integer.parseInt(minCap.getText().toString().trim()); }
            catch (Exception ignored) {}
            int shown = 0;
            for (int i = 0; i < voucherNames.length; i++) {
                if (percentSwitch.isChecked()
                        && (voucherPercents[i] < minP || voucherCaps[i] < minC)) continue;
                CheckBox cb = new CheckBox(this);
                cb.setText(voucherNames[i]);
                cb.setTextColor(Color.WHITE);
                cb.setTextSize(14);
                cb.setChecked(prefs().getBoolean("voucher_sample_" + i, false));
                final int index = i;
                cb.setOnCheckedChangeListener((button, checked) ->
                        prefs().edit().putBoolean("voucher_sample_" + index, checked).apply());
                voucherBox.addView(cb, lp(-1, 42));
                shown++;
            }
            if (shown == 0) {
                TextView empty = text("Không có voucher mẫu phù hợp điều kiện.", 12, false);
                voucherBox.addView(empty, lp(-1, 42));
            }
        };

        applyFilter.setOnClickListener(v -> {
            String p = minPercent.getText().toString().trim();
            String c = minCap.getText().toString().trim();
            try {
                int pv = p.isEmpty() ? 0 : Integer.parseInt(p);
                int cv = c.isEmpty() ? 0 : Integer.parseInt(c);
                if (pv < 0 || pv > 100 || cv < 0) throw new NumberFormatException();
                prefs().edit()
                        .putString("min_percent", String.valueOf(pv))
                        .putString("min_cap", String.valueOf(cv))
                        .apply();
                renderVouchers.run();
                Toast.makeText(this, "Đã lưu điều kiện lọc", Toast.LENGTH_SHORT).show();
            } catch (NumberFormatException ex) {
                Toast.makeText(this, "Nhập % từ 0–100 và số tiền không âm",
                        Toast.LENGTH_SHORT).show();
            }
        });

        content.addView(voucherBox, lp(-1, -2));
        renderVouchers.run();

        addScheduleFields(false);

        LinearLayout buttons = row();
        Button start = actionButton("▶  Bắt đầu", 0xFFF4512D);
        Button stop = actionButton("■  Dừng", 0xFF292930);
        buttons.addView(start, new LinearLayout.LayoutParams(0, dp(58), 1));
        buttons.addView(stop, new LinearLayout.LayoutParams(0, dp(58), 1));
        content.addView(buttons, lp(-1, 58));
        start.setOnClickListener(v -> startScheduledRun(false));
        stop.setOnClickListener(v -> stopScheduledRun());

        TextView note = text("Bộ lọc dùng dữ liệu mẫu; chưa tự quét hoặc tự áp voucher Shopee.", 11, false);
        note.setPadding(dp(3), dp(10), dp(3), dp(4));
        content.addView(note);
    }

    private EditText timeInput(String value) {
        EditText e = new EditText(this); e.setSingleLine(true); e.setText(value); e.setTextColor(Color.WHITE); e.setTextSize(15); e.setGravity(Gravity.CENTER);
        e.setInputType(2); e.setSelectAllOnFocus(true); e.setBackground(shape(0xFF303039, 12)); e.setPadding(dp(5), 0, dp(5), 0);
        LinearLayout.LayoutParams p = lp(54, 42); p.setMargins(dp(3), 0, dp(3), 0); e.setLayoutParams(p); return e;
    }
    private Button actionButton(String label, int color) {
        Button b = new Button(this); b.setText(label); b.setTextColor(Color.WHITE); b.setTextSize(14); b.setTypeface(null, Typeface.BOLD); b.setAllCaps(false); b.setBackground(shape(color, 14)); return b;
    }
    private void showDeal() {
        selectTabs(false); clearContent();

        content.addView(heading("Thiết lập Deal SVIP"));

        content.addView(heading("Giá mục tiêu (nghìn đồng)"));
        EditText target = timeInput(prefs().getString("deal_target", "399"));
        target.setHint("Ví dụ: 399");
        content.addView(target, lp(-1, 44));
        addGap(content, 8);

        content.addView(heading("Biên độ ± (nghìn đồng)"));
        EditText margin = timeInput(prefs().getString("deal_margin", "150"));
        margin.setHint("Ví dụ: 150");
        content.addView(margin, lp(-1, 44));
        addGap(content, 8);

        LinearLayout percentRow = row();
        TextView percentLabel = text("◆  Lọc voucher theo % giảm", 14, false);
        percentRow.addView(percentLabel, new LinearLayout.LayoutParams(0, dp(46), 1));
        Switch percentSwitch = new Switch(this);
        percentSwitch.setChecked(prefs().getBoolean("deal_percent_filter", true));
        percentRow.addView(percentSwitch);
        content.addView(percentRow, lp(-1, 46));

        Button save = actionButton("Lưu thiết lập Deal SVIP", 0xFF303039);
        content.addView(save, lp(-1, 46));
        save.setOnClickListener(v -> {
            prefs().edit()
                .putString("deal_target", target.getText().toString())
                .putString("deal_margin", margin.getText().toString())
                .putBoolean("deal_percent_filter", percentSwitch.isChecked())
                .apply();
            Toast.makeText(this, "Đã lưu thiết lập Deal SVIP", Toast.LENGTH_SHORT).show();
        });

        addGap(content, 8);
        addScheduleFields(true);

        LinearLayout buttons = row();
        Button start = actionButton("▶  Bắt đầu", 0xFFF4512D);
        Button stop = actionButton("■  Dừng", 0xFF292930);
        buttons.addView(start, new LinearLayout.LayoutParams(0, dp(54), 1));
        buttons.addView(stop, new LinearLayout.LayoutParams(0, dp(54), 1));
        content.addView(buttons, lp(-1, 54));
        start.setOnClickListener(v -> {
            save.performClick();
            startScheduledRun(true);
        });
        stop.setOnClickListener(v -> stopScheduledRun());

        TextView note = text("Hẹn giờ và thiết lập được lưu trên máy. Chức năng đọc deal, tự áp voucher và đặt hàng chưa được triển khai.", 11, false);
        note.setPadding(dp(3), dp(10), dp(3), dp(4));
        content.addView(note);
    }

    private android.content.SharedPreferences prefs() {
        return getSharedPreferences("sanma_floating", MODE_PRIVATE);
    }

    private EditText dealHour, dealMinute, dealSecond, dealMillis;
    private EditText huntHour, huntMinute, huntSecond;

    private void addScheduleFields(boolean includeMillis) {
        LinearLayout titleRow = row();
        titleRow.addView(text("◷  Săn theo mốc thời gian", 14, false),
                new LinearLayout.LayoutParams(0, dp(44), 1));
        Switch enabled = new Switch(this);
        enabled.setChecked(prefs().getBoolean(includeMillis ? "deal_time_enabled" : "hunt_time_enabled", true));
        titleRow.addView(enabled);
        content.addView(titleRow, lp(-1, 44));

        LinearLayout fields = row();
        fields.setGravity(Gravity.CENTER);
        EditText h = timeInput(prefs().getString(includeMillis ? "deal_h" : "hunt_h", "12"));
        EditText m = timeInput(prefs().getString(includeMillis ? "deal_m" : "hunt_m", "00"));
        EditText s = timeInput(prefs().getString(includeMillis ? "deal_s" : "hunt_s", "00"));
        h.setHint("HH"); m.setHint("MM"); s.setHint("SS");
        fields.addView(h, lp(includeMillis ? 43 : 54, 42));
        fields.addView(text(":", 16, true));
        fields.addView(m, lp(includeMillis ? 43 : 54, 42));
        fields.addView(text(":", 16, true));
        fields.addView(s, lp(includeMillis ? 43 : 54, 42));
        EditText ms = null;
        if (includeMillis) {
            fields.addView(text(".", 16, true));
            ms = timeInput(prefs().getString("deal_ms", "000"));
            ms.setHint("MS");
            fields.addView(ms, lp(55, 42));
        }
        content.addView(fields, lp(-1, 48));

        if (includeMillis) {
            dealHour = h; dealMinute = m; dealSecond = s; dealMillis = ms;
            enabled.setOnCheckedChangeListener((b, checked) -> prefs().edit().putBoolean("deal_time_enabled", checked).apply());
        } else {
            huntHour = h; huntMinute = m; huntSecond = s;
            enabled.setOnCheckedChangeListener((b, checked) -> prefs().edit().putBoolean("hunt_time_enabled", checked).apply());
        }
        final EditText millisField = ms;
        View.OnFocusChangeListener saveOnBlur = (v, hasFocus) -> {
            if (!hasFocus) {
                prefs().edit()
                    .putString(includeMillis ? "deal_h" : "hunt_h", h.getText().toString())
                    .putString(includeMillis ? "deal_m" : "hunt_m", m.getText().toString())
                    .putString(includeMillis ? "deal_s" : "hunt_s", s.getText().toString())
                    .apply();
                if (includeMillis && millisField != null) prefs().edit().putString("deal_ms", millisField.getText().toString()).apply();
            }
        };
        h.setOnFocusChangeListener(saveOnBlur);
        m.setOnFocusChangeListener(saveOnBlur);
        s.setOnFocusChangeListener(saveOnBlur);
        if (millisField != null) millisField.setOnFocusChangeListener(saveOnBlur);
        addGap(content, 8);
    }

    private void startScheduledRun(boolean dealMode) {
        boolean enabled = prefs().getBoolean(dealMode ? "deal_time_enabled" : "hunt_time_enabled", true);
        if (!enabled) {
            running = true;
            status.setText("● Đã bật · chưa có bộ quét voucher");
            Toast.makeText(this, "Đã bật chế độ chờ; bộ quét chưa được triển khai", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            EditText hField = dealMode ? dealHour : huntHour;
            EditText mField = dealMode ? dealMinute : huntMinute;
            EditText sField = dealMode ? dealSecond : huntSecond;
            EditText msField = dealMode ? dealMillis : null;
            int h = Integer.parseInt(hField.getText().toString().trim());
            int m = Integer.parseInt(mField.getText().toString().trim());
            int s = Integer.parseInt(sField.getText().toString().trim());
            int ms = msField == null ? 0 : Integer.parseInt(msField.getText().toString().trim());
            if (h < 0 || h > 23 || m < 0 || m > 59 || s < 0 || s > 59 || ms < 0 || ms > 999)
                throw new IllegalArgumentException();
            prefs().edit()
                .putString(dealMode ? "deal_h" : "hunt_h", hField.getText().toString())
                .putString(dealMode ? "deal_m" : "hunt_m", mField.getText().toString())
                .putString(dealMode ? "deal_s" : "hunt_s", sField.getText().toString())
                .apply();
            if (dealMode && msField != null) prefs().edit().putString("deal_ms", msField.getText().toString()).apply();

            java.util.Calendar c = java.util.Calendar.getInstance();
            c.set(java.util.Calendar.HOUR_OF_DAY, h);
            c.set(java.util.Calendar.MINUTE, m);
            c.set(java.util.Calendar.SECOND, s);
            c.set(java.util.Calendar.MILLISECOND, ms);
            if (c.getTimeInMillis() <= System.currentTimeMillis()) c.add(java.util.Calendar.DAY_OF_YEAR, 1);
            scheduledAt = c.getTimeInMillis();
            scheduledDealMode = dealMode;
            running = true;
            status.setText("● Đang chờ mốc " + String.format(Locale.getDefault(), "%02d:%02d:%02d.%03d", h, m, s, ms));
            handler.removeCallbacks(scheduleTask);
            handler.post(scheduleTask);
        } catch (Exception ex) {
            Toast.makeText(this, "Thời gian không hợp lệ. Kiểm tra HH:MM:SS.mmm", Toast.LENGTH_SHORT).show();
        }
    }

    private long scheduledAt = 0L;
    private boolean scheduledDealMode = false;
    private final Runnable scheduleTask = new Runnable() {
        @Override public void run() {
            if (!running || scheduledAt == 0L) return;
            long remaining = scheduledAt - System.currentTimeMillis();
            if (remaining <= 0L) {
                running = false;
                scheduledAt = 0L;
                status.setText("● Đến mốc giờ · sẵn sàng kiểm tra Shopee");
                Toast.makeText(FloatingPanelService.this, "Đã đến mốc thời gian đã chọn", Toast.LENGTH_LONG).show();
                return;
            }
            handler.postDelayed(this, Math.min(50L, remaining));
        }
    };

    private void stopScheduledRun() {
        running = false;
        scheduledAt = 0L;
        handler.removeCallbacks(scheduleTask);
        status.setText("● Đã dừng");
    }

    private void toggleExpanded() {
        if (expanded) {
            expanded = false;
            root.setVisibility(View.GONE);
            showCompactButton();
        } else {
            expanded = true;
            removeCompactButton();
            root.setVisibility(View.VISIBLE);
            wm.updateViewLayout(root, params);
        }
    }

    private void showCompactButton() {
        if (compactView != null) return;

        TextView bubble = text("S", 20, true);
        bubble.setGravity(Gravity.CENTER);
        bubble.setTextColor(Color.WHITE);
        bubble.setBackground(shape(0xFFF4512D, 30));

        int type = Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        compactParams = new WindowManager.LayoutParams(
                dp(54), dp(54), type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT);

        compactParams.gravity = Gravity.TOP | Gravity.RIGHT;
        compactParams.x = params.x;
        compactParams.y = params.y;

        bubble.setOnTouchListener(new View.OnTouchListener() {
            int startX, startY;
            float downX, downY;
            boolean moved;

            @Override public boolean onTouch(View v, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        startX = compactParams.x;
                        startY = compactParams.y;
                        downX = e.getRawX();
                        downY = e.getRawY();
                        moved = false;
                        return true;

                    case MotionEvent.ACTION_MOVE:
                        float dx = e.getRawX() - downX;
                        float dy = e.getRawY() - downY;
                        if (Math.abs(dx) > dp(6) || Math.abs(dy) > dp(6))
                            moved = true;
                        if (moved) {
                            compactParams.x = startX + (int) dx;
                            compactParams.y = startY + (int) dy;
                            try { wm.updateViewLayout(compactView, compactParams); }
                            catch (Exception ignored) {}
                        }
                        return true;

                    case MotionEvent.ACTION_UP:
                        if (!moved) toggleExpanded();
                        return true;

                    case MotionEvent.ACTION_CANCEL:
                        return true;

                    default:
                        return true;
                }
            }
        });

        compactView = bubble;
        wm.addView(compactView, compactParams);
    }

    private void removeCompactButton() {
        if (compactView != null) {
            try { wm.removeView(compactView); }
            catch (Exception ignored) {}
            compactView = null;
            compactParams = null;
        }
    }
    private void attachDrag(View handle) {
        handle.setOnTouchListener(new View.OnTouchListener() {
            int startX, startY;
            float downX, downY;
            @Override public boolean onTouch(View v, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        startX = params.x;
                        startY = params.y;
                        downX = e.getRawX();
                        downY = e.getRawY();
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        params.x = startX + (int)(e.getRawX() - downX);
                        params.y = startY + (int)(e.getRawY() - downY);
                        try { wm.updateViewLayout(root, params); }
                        catch (Exception ignored) {}
                        return true;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        return true;
                    default:
                        return true;
                }
            }
        });
    }
    @Override public int onStartCommand(Intent intent, int flags, int startId) { return START_NOT_STICKY; }
    @Override public void onDestroy() {
        handler.removeCallbacks(clockTask);
        handler.removeCallbacks(scheduleTask);
        if (wm != null) removeCompactButton();
        if (root != null && wm != null) {
            try { wm.removeView(root); } catch (Exception ignored) {}
            root = null;
        }
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent intent) { return null; }
}
