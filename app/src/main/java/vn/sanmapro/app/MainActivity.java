package vn.sanmapro.app;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public class MainActivity extends Activity {
    private final int BG = Color.rgb(21,21,25), PANEL = Color.rgb(35,35,43),
        ORANGE = Color.rgb(255,83,53), WHITE = Color.WHITE, MUTED = Color.rgb(165,165,175);
    private LinearLayout root, content, footer;
    private TextView clock, status;
    private EditText hour, minute, second, targetPrice, margin;
    private Switch timeSwitch, percentSwitch;
    private final Handler handler = new Handler();
    private long endAt = 0;
    private boolean running = false;
    private Runnable ticker;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        build();
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(radius); return d;
    }
    private TextView text(String s, int size, boolean bold, int color) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size);
        t.setTextColor(color); if (bold) t.setTypeface(null, Typeface.BOLD);
        return t;
    }
    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l;
    }
    private LinearLayout row() {
        LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL); return l;
    }
    private void pad(View v, int l, int t, int r, int b) { v.setPadding(l,t,r,b); }
    private void gap(LinearLayout box, int h) {
        View v = new View(this); box.addView(v, new LinearLayout.LayoutParams(1,h));
    }
    private TextView button(String label, boolean primary) {
        TextView b = text(label, 16, true, WHITE); b.setGravity(Gravity.CENTER);
        b.setBackground(shape(primary ? ORANGE : PANEL, 22)); pad(b,16,17,16,17);
        return b;
    }
    private EditText field(String value, String hint) {
        EditText e = new EditText(this); e.setSingleLine(true); e.setText(value);
        e.setHint(hint); e.setTextColor(WHITE); e.setHintTextColor(MUTED);
        e.setTextSize(16); e.setBackground(shape(PANEL,18)); pad(e,16,5,16,5);
        return e;
    }
    private void label(LinearLayout box, String s) {
        TextView t = text(s,16,true,WHITE); box.addView(t); gap(box,9);
    }
    private void build() {
        ScrollView scroll = new ScrollView(this); scroll.setFillViewport(true);
        root = column(); root.setBackgroundColor(BG); scroll.addView(root);
        setContentView(scroll);

        LinearLayout header = row(); header.setBackground(new GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT, new int[]{0xFFFF693D,0xFFD93620}));
        pad(header,20,18,20,18);
        TextView title = text("Săn Mã Pro",20,true,WHITE);
        header.addView(title, new LinearLayout.LayoutParams(0,-2,1));
        TextView sub = text("SHOPEE • BẢN MIỄN PHÍ",11,true,WHITE); header.addView(sub);
        root.addView(header);

        LinearLayout tabs = row(); pad(tabs,16,16,16,8);
        TextView hunt = button("Săn mã",true), vip = button("Deal giá",false);
        tabs.addView(hunt,new LinearLayout.LayoutParams(0,-2,1));
        LinearLayout.LayoutParams vp = new LinearLayout.LayoutParams(0,-2,1); vp.leftMargin=8; tabs.addView(vip,vp);
        root.addView(tabs);

        content = column(); pad(content,18,12,18,18); root.addView(content);
        buildHunt();

        footer = column(); footer.setBackground(new GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,new int[]{0xFFE95A35,0xFFD93B22}));
        pad(footer,20,16,20,16);
        clock = text("00:00:00",25,true,WHITE); clock.setGravity(Gravity.CENTER);
        status = text("●  Sẵn sàng • Chưa kết nối Shopee",13,false,0xFFFFD7CC);
        status.setGravity(Gravity.CENTER);
        footer.addView(clock); gap(footer,5); footer.addView(status); root.addView(footer);

        hunt.setOnClickListener(v -> { hunt.setBackground(shape(ORANGE,22)); vip.setBackground(shape(PANEL,22)); buildHunt(); });
        vip.setOnClickListener(v -> { vip.setBackground(shape(ORANGE,22)); hunt.setBackground(shape(PANEL,22)); buildDeal(); });
    }
    private void buildHunt() {
        content.removeAllViews();
        LinearLayout toggle = row();
        TextView pct = text("Săn theo % giảm + giảm tối đa",15,false,WHITE);
        toggle.addView(pct,new LinearLayout.LayoutParams(0,-2,1));
        percentSwitch = new Switch(this); percentSwitch.setChecked(false); toggle.addView(percentSwitch);
        content.addView(toggle); gap(content,22);

        label(content,"Voucher cần theo dõi");
        String[] names = {"Giảm 50% • đơn từ 1,2 triệu","Giảm 30% • giảm tối đa 12 triệu","Giảm 30% • giảm tối đa 50.000đ","Giảm 50% • giảm tối đa 50.000đ"};
        for (String n : names) {
            CheckBox cb = new CheckBox(this); cb.setText(n); cb.setTextColor(WHITE);
            cb.setTextSize(14); cb.setButtonTintList(android.content.res.ColorStateList.valueOf(ORANGE));
            cb.setPadding(8,7,8,7); cb.setBackground(shape(PANEL,16)); content.addView(cb);
            gap(content,8);
        }
        gap(content,12);
        addSchedule(content);
        addStartStop(content);
        TextView note = text("Lưu ý: ứng dụng hiện hỗ trợ chọn voucher và hẹn giờ nhắc. Chưa kết nối API Shopee, không tự nhận mã hoặc tự đặt hàng.",12,false,MUTED);
        pad(note,4,16,4,4); content.addView(note);
    }
    private void buildDeal() {
        content.removeAllViews();
        label(content,"Giá mục tiêu (nghìn đồng)");
        targetPrice = field("399","Ví dụ: 399"); content.addView(targetPrice); gap(content,18);
        label(content,"Chênh lệch ± (nghìn đồng)");
        margin = field("150","Ví dụ: 150"); content.addView(margin); gap(content,20);
        addSchedule(content); addStartStop(content);
        TextView note = text("Bản đầu tiên lưu ngưỡng giá để theo dõi thủ công. Chưa đọc giá trực tiếp từ Shopee.",12,false,MUTED);
        pad(note,4,16,4,4); content.addView(note);
    }
    private void addSchedule(LinearLayout box) {
        LinearLayout r = row();
        timeSwitch = new Switch(this); timeSwitch.setChecked(true);
        TextView l = text("Hẹn giờ bắt đầu",15,false,WHITE);
        r.addView(l,new LinearLayout.LayoutParams(0,-2,1)); r.addView(timeSwitch); box.addView(r);
        gap(box,10);
        LinearLayout fields = row();
        hour=field("12","HH"); minute=field("00","MM"); second=field("00","SS");
        fields.addView(hour,new LinearLayout.LayoutParams(0,54,1));
        TextView c1=text(" : ",18,true,WHITE); fields.addView(c1);
        fields.addView(minute,new LinearLayout.LayoutParams(0,54,1));
        TextView c2=text(" : ",18,true,WHITE); fields.addView(c2);
        fields.addView(second,new LinearLayout.LayoutParams(0,54,1));
        box.addView(fields); gap(box,22);
    }
    private void addStartStop(LinearLayout box) {
        LinearLayout r=row();
        TextView start=button("▶  Bắt đầu",true), stop=button("■  Dừng",false);
        r.addView(start,new LinearLayout.LayoutParams(0,-2,1));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1); p.leftMargin=10; r.addView(stop,p);
        box.addView(r);
        start.setOnClickListener(v -> startTimer());
        stop.setOnClickListener(v -> stopTimer());
    }
    private void startTimer() {
        long delay = 0;
        if (timeSwitch != null && timeSwitch.isChecked()) {
            try {
                int h=Integer.parseInt(hour.getText().toString());
                int m=Integer.parseInt(minute.getText().toString());
                int s=Integer.parseInt(second.getText().toString());
                if(h<0||h>23||m<0||m>59||s<0||s>59) throw new Exception();
                java.util.Calendar c=java.util.Calendar.getInstance();
                c.set(java.util.Calendar.HOUR_OF_DAY,h); c.set(java.util.Calendar.MINUTE,m);
                c.set(java.util.Calendar.SECOND,s); c.set(java.util.Calendar.MILLISECOND,0);
                if(c.getTimeInMillis()<=System.currentTimeMillis()) c.add(java.util.Calendar.DAY_OF_YEAR,1);
                delay=c.getTimeInMillis()-System.currentTimeMillis();
            } catch(Exception e) { status.setText("●  Giờ không hợp lệ (HH 0–23, MM/SS 0–59)"); return; }
        }
        running=true; endAt=System.currentTimeMillis()+delay;
        status.setText(delay>0 ? "●  Đang chờ đến giờ đã chọn" : "●  Đang chạy bộ hẹn giờ");
        if(ticker!=null) handler.removeCallbacks(ticker);
        ticker=new Runnable(){ public void run(){
            if(!running) return;
            long remain=Math.max(0,endAt-System.currentTimeMillis());
            long hh=TimeUnit.MILLISECONDS.toHours(remain);
            long mm=TimeUnit.MILLISECONDS.toMinutes(remain)%60;
            long ss=TimeUnit.MILLISECONDS.toSeconds(remain)%60;
            clock.setText(String.format(Locale.getDefault(),"%02d:%02d:%02d",hh,mm,ss));
            if(remain==0){ status.setText("●  Đến giờ! Hãy mở Shopee kiểm tra thủ công."); running=false; return; }
            handler.postDelayed(this,250);
        }};
        handler.post(ticker);
    }
    private void stopTimer() {
        running=false; if(ticker!=null) handler.removeCallbacks(ticker);
        clock.setText("00:00:00"); status.setText("●  Đã dừng");
    }
    @Override protected void onDestroy() {
        running=false; if(ticker!=null) handler.removeCallbacks(ticker);
        super.onDestroy();
    }
}
