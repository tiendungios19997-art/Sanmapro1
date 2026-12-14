package vn.sanmapro.app;

import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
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
        selectTabs(true); clearContent();
        LinearLayout percent = row();
        TextView percentLabel = text("◆  Săn theo % + giảm tối đa", 14, false); percent.addView(percentLabel, new LinearLayout.LayoutParams(0, dp(48), 1));
        Switch percentSwitch = new Switch(this); percentSwitch.setChecked(true); percent.addView(percentSwitch); content.addView(percent, lp(-1, 48));

        // Bộ lọc được lưu trên máy. Đây là bộ lọc dữ liệu mẫu trong giao diện,
        // chưa phải bộ quét trực tiếp từ Shopee.
        SharedPreferences prefs = getSharedPreferences("san_ma_pro", MODE_PRIVATE);
        EditText minPercent = timeInput(prefs.getString("min_percent", "30"));
        EditText minCap = timeInput(prefs.getString("min_cap", "100000"));
        minPercent.setHint("30"); minCap.setHint("100000");
        minPercent.setInputType(8194); minCap.setInputType(2);
        minPercent.setTextSize(14); minCap.setTextSize(14);

        content.addView(heading("Điều kiện voucher"));
        LinearLayout percentRow = row();
        percentRow.addView(text("% giảm tối thiểu", 13, false), new LinearLayout.LayoutParams(0, dp(44), 1));
        percentRow.addView(minPercent, lp(105, 42));
        content.addView(percentRow, lp(-1, 46));

        LinearLayout capRow = row();
        capRow.addView(text("Giảm tối đa tối thiểu (đ)", 13, false), new LinearLayout.LayoutParams(0, dp(44), 1));
        capRow.addView(minCap, lp(125, 42));
        content.addView(capRow, lp(-1, 46));

        Button applyFilter = actionButton("Lưu và lọc voucher", 0xFF3A8D65);
        content.addView(applyFilter, lp(-1, 46));

        content.addView(heading("Voucher phù hợp"));
        LinearLayout voucherBox = new LinearLayout(this); voucherBox.setOrientation(LinearLayout.VERTICAL); voucherBox.setPadding(dp(10), dp(6), dp(10), dp(6)); voucherBox.setBackground(shape(0xFF25252E, 14));

        String[] voucherNames = {"Giảm 50% · tối đa 1.200.000đ", "Giảm 30% · tối đa 100.000đ", "Giảm 40% · tối đa 500.000đ", "Freeship", "Voucher Shopee VIP"};
        int[] voucherPercents = {50, 30, 40, 0, 0};
        int[] voucherCaps = {1200000, 100000, 500000, 0, 0};

        Runnable renderVouchers = () -> {
            voucherBox.removeAllViews();
            int p = 0, c = 0;
            try { p = Integer.parseInt(minPercent.getText().toString().trim()); } catch (Exception ignored) {}
            try { c = Integer.parseInt(minCap.getText().toString().trim()); } catch (Exception ignored) {}
            int shown = 0;
            for (int i = 0; i < voucherNames.length; i++) {
                if (percentSwitch.isChecked() && (voucherPercents[i] < p || voucherCaps[i] < c)) continue;
                CheckBox cb = new CheckBox(this); cb.setText(voucherNames[i]); cb.setTextColor(Color.WHITE); cb.setTextSize(14);
                voucherBox.addView(cb, lp(-1, 42)); shown++;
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
                prefs.edit().putString("min_percent", String.valueOf(pv)).putString("min_cap", String.valueOf(cv)).apply();
                renderVouchers.run();
                Toast.makeText(this, "Đã lưu điều kiện lọc", Toast.LENGTH_SHORT).show();
            } catch (NumberFormatException ex) {
                Toast.makeText(this, "Nhập % từ 0–100 và số tiền không âm", Toast.LENGTH_SHORT).show();
            }
        });
        content.addView(voucherBox, lp(-1, -2));
        renderVouchers.run();
        LinearLayout timeRow = row();
        TextView timeLabel = text("◷  Săn theo mốc thời gian", 14, false); timeRow.addView(timeLabel, new LinearLayout.LayoutParams(0, dp(48), 1));
        Switch timeSwitch = new Switch(this); timeSwitch.setChecked(true); timeRow.addView(timeSwitch); content.addView(timeRow, lp(-1, 48));
        LinearLayout times = row(); times.setGravity(Gravity.CENTER);
        times.addView(timeInput("12")); times.addView(text(" : ", 16, true)); times.addView(timeInput("00")); times.addView(text(" : ", 16, true)); times.addView(timeInput("00"));
        content.addView(times, lp(-1, 48));
        addGap(content, 12);
        LinearLayout buttons = row();
        Button start = actionButton("▶  Bắt đầu", 0xFFF4512D); Button stop = actionButton("■  Dừng", 0xFF292930);
        buttons.addView(start, new LinearLayout.LayoutParams(0, dp(58), 1));
        View gap = new View(this); buttons.addView(gap, lp(8, 1));
        buttons.addView(stop, new LinearLayout.LayoutParams(0, dp(58), 1)); content.addView(buttons, lp(-1, 58));
        start.setOnClickListener(v -> { running = true; status.setText("● Đã bật · Chưa có bộ quét voucher"); Toast.makeText(this, "Giao diện điều khiển đã bật; bộ quét chưa được triển khai", Toast.LENGTH_SHORT).show(); });
        stop.setOnClickListener(v -> { running = false; status.setText("● Đã dừng"); });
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
        content.addView(heading("Deal SVIP"));
        TextView note = text("Khu vực quản lý deal SVIP\n\nChọn và theo dõi các deal đã lưu tại đây.", 14, false);
        note.setGravity(Gravity.TOP); note.setPadding(dp(12), dp(14), dp(12), dp(14)); note.setBackground(shape(0xFF25252E, 14));
        content.addView(note, lp(-1, 130));
        Button back = actionButton("Quay lại Săn mã", 0xFFF4512D); content.addView(back, lp(-1, 52)); back.setOnClickListener(v -> showHunt());
    }
    private void toggleExpanded() {
        expanded = !expanded;
        if (expanded) {
            params.height = dp(570); collapse.setText("⌃");
            for (int i = 0; i < root.getChildCount(); i++) root.getChildAt(i).setVisibility(View.VISIBLE);
        } else {
            params.height = dp(126); collapse.setText("⌄");
            // Keep header and footer visible; hide the scrolling content.
            if (root.getChildCount() > 1) root.getChildAt(1).setVisibility(View.GONE);
        }
        wm.updateViewLayout(root, params);
    }
    private void attachDrag(View handle) {
        handle.setOnTouchListener(new View.OnTouchListener() {
            int startX, startY; float downX, downY;
            @Override public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) { startX=params.x; startY=params.y; downX=e.getRawX(); downY=e.getRawY(); return false; }
                if (e.getAction() == MotionEvent.ACTION_MOVE) { params.x=startX+(int)(downX-e.getRawX()); params.y=startY+(int)(e.getRawY()-downY); wm.updateViewLayout(root, params); return false; }
                return false;
            }
        });
    }
    @Override public int onStartCommand(Intent intent, int flags, int startId) { return START_NOT_STICKY; }
    @Override public void onDestroy() { handler.removeCallbacks(clockTask); if (root != null && wm != null) { try { wm.removeView(root); } catch (Exception ignored) {} root=null; } super.onDestroy(); }
    @Override public IBinder onBind(Intent intent) { return null; }
}
