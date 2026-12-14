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
import android.content.SharedPreferences;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.text.SimpleDateFormat;
import java.util.Date;

public class MainActivity extends Activity {
    private final int BG=Color.rgb(21,21,25), PANEL=Color.rgb(35,35,43),
        ORANGE=Color.rgb(255,83,53), WHITE=Color.WHITE, MUTED=Color.rgb(165,165,175);
    private LinearLayout root, content, voucherList;
    private TextView clock, status;
    private EditText hour, minute, second, targetPrice, margin, minPercent, minCap;
    private Switch timeSwitch, percentSwitch;
    private final Handler handler=new Handler();
    private SharedPreferences prefs;
    private long huntEndAt=0, dealEndAt=0;
    private boolean huntRunning=false, dealRunning=false;
    private Runnable huntTicker, dealTicker;

    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        prefs=getSharedPreferences("sanma_data",MODE_PRIVATE);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        build();
    }
    private GradientDrawable shape(int color,int radius){
        GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(radius); return d;
    }
    private TextView text(String s,int size,boolean bold,int color){
        TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if(bold)t.setTypeface(null,Typeface.BOLD); return t;
    }
    private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(0);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private void pad(View v,int l,int t,int r,int b){v.setPadding(l,t,r,b);}
    private void gap(LinearLayout box,int h){View v=new View(this);box.addView(v,new LinearLayout.LayoutParams(1,h));}
    private TextView button(String s,boolean primary){
        TextView b=text(s,15,true,WHITE);b.setGravity(Gravity.CENTER);b.setBackground(shape(primary?ORANGE:PANEL,20));pad(b,14,15,14,15);return b;
    }
    private EditText field(String value,String hint){
        EditText e=new EditText(this);e.setSingleLine(true);e.setText(value);e.setHint(hint);
        e.setTextColor(WHITE);e.setHintTextColor(MUTED);e.setTextSize(16);e.setBackground(shape(PANEL,16));pad(e,14,4,14,4);return e;
    }
    private void label(LinearLayout box,String s){box.addView(text(s,16,true,WHITE));gap(box,8);}
    private void build(){
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);
        root=column();root.setBackgroundColor(BG);scroll.addView(root);setContentView(scroll);
        LinearLayout header=row();header.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{0xFFFF693D,0xFFD93620}));
        pad(header,18,17,18,17);header.addView(text("Săn Mã Pro",20,true,WHITE),new LinearLayout.LayoutParams(0,-2,1));
        TextView floating= text("BẢNG NỔI",11,true,WHITE); floating.setGravity(Gravity.CENTER); floating.setPadding(10,8,10,8); floating.setBackground(shape(0xCC9B2D20,14)); header.addView(floating); root.addView(header);
        floating.setOnClickListener(v->openFloatingPanel());
        LinearLayout nav=row();pad(nav,14,12,14,4);
        TextView hunt=button("Săn mã",true),deal=button("Deal SVIP",false),saved=button("Voucher đã lưu",false),logs=button("Nhật ký",false);
        addWeighted(nav,hunt,0);addWeighted(nav,deal,5);root.addView(nav);
        LinearLayout nav2=row();pad(nav2,14,5,14,8);addWeighted(nav2,saved,0);addWeighted(nav2,logs,5);root.addView(nav2);
        content=column();pad(content,16,8,16,16);root.addView(content);
        LinearLayout footer=column();footer.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{0xFFE95A35,0xFFD93B22}));
        pad(footer,18,13,18,13);clock=text("00:00:00",24,true,WHITE);clock.setGravity(Gravity.CENTER);
        status=text("● Sẵn sàng • Chưa kết nối Shopee",12,false,0xFFFFD7CC);status.setGravity(Gravity.CENTER);
        footer.addView(clock);gap(footer,4);footer.addView(status);root.addView(footer);
        showHunt();
        hunt.setOnClickListener(v->showHunt());deal.setOnClickListener(v->showDeal());
        saved.setOnClickListener(v->showSaved());logs.setOnClickListener(v->showLogs());
    }

    private void openFloatingPanel(){
        if(!Settings.canDrawOverlays(this)){
            toast("Hãy cấp quyền hiển thị trên ứng dụng khác");
            Intent i=new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:"+getPackageName()));
            startActivity(i);
            return;
        }
        startService(new Intent(this, FloatingPanelService.class));
        toast("Đã mở bảng điều khiển nổi");
    }
    private void addWeighted(LinearLayout box,View v,int left){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.leftMargin=left;box.addView(v,p);
    }

    private void showHunt(){
        content.removeAllViews();
        LinearLayout r=row();
        r.addView(text("Lọc theo % giảm và mức giảm tối đa",14,false,WHITE),new LinearLayout.LayoutParams(0,-2,1));
        percentSwitch=new Switch(this);
        percentSwitch.setChecked(prefs.getBoolean("percent_filter",true));
        r.addView(percentSwitch);content.addView(r);gap(content,8);

        label(content,"Điều kiện voucher");
        content.addView(text("% giảm tối thiểu",14,false,WHITE));
        gap(content,5);
        minPercent=field(prefs.getString("min_percent","30"),"Nhập phần trăm tối thiểu");
        minPercent.setInputType(2);
        content.addView(minPercent,new LinearLayout.LayoutParams(-1,52));
        gap(content,10);

        content.addView(text("Giảm tối đa tối thiểu (đ)",14,false,WHITE));
        gap(content,5);
        minCap=field(prefs.getString("min_cap","100000"),"Nhập số tiền giảm tối thiểu");
        minCap.setInputType(2);
        content.addView(minCap,new LinearLayout.LayoutParams(-1,52));
        gap(content,9);

        TextView apply=button("Lưu và lọc voucher",true);
        content.addView(apply);gap(content,12);
        label(content,"Voucher cần theo dõi");
        voucherList=column();
        content.addView(voucherList);

        Set<String> selected=prefs.getStringSet("selected_vouchers",new HashSet<String>());
        renderVoucherList(selected);

        apply.setOnClickListener(v->saveAndFilter());
        percentSwitch.setOnCheckedChangeListener((b,c)->{
            prefs.edit().putBoolean("percent_filter",c).apply();
            renderVoucherList(prefs.getStringSet("selected_vouchers",new HashSet<String>()));
        });

        gap(content,10);addSchedule(content);addStartStop(content,false);
        TextView note=text("Danh sách lấy từ nội dung Shopee mà Trợ năng đọc được. Chưa tự áp voucher hoặc đặt hàng.",12,false,MUTED);
        pad(note,3,13,3,3);content.addView(note);
    }

    private int parseVoucherAmount(String value) {
        if (value == null) return -1;
        String v = value.toLowerCase(Locale.ROOT).replace(" ", "");
        try {
            double multiplier = 1;
            if (v.endsWith("triệu") || v.endsWith("tr")) {
                multiplier = 1000000;
                v = v.replaceAll("(triệu|tr)$", "");
            } else if (v.endsWith("nghìn") || v.endsWith("nghin") || v.endsWith("k")) {
                multiplier = 1000;
                v = v.replaceAll("(nghìn|nghin|k)$", "");
            } else {
                v = v.replaceAll("(đ|₫)$", "");
            }
            v = v.replace(".", "").replace(",", ".");
            return (int)(Double.parseDouble(v) * multiplier);
        } catch (Exception e) {
            return -1;
        }
    }

    private int parseVoucherPercent(String value) {
        java.util.regex.Matcher m = java.util.regex.Pattern
            .compile("(\\d{1,3})\\s*%").matcher(value);
        if (!m.find()) return -1;
        try {
            int n = Integer.parseInt(m.group(1));
            return n >= 0 && n <= 100 ? n : -1;
        } catch (Exception e) {
            return -1;
        }
    }

    private int parseVoucherCap(String value) {
        java.util.regex.Matcher m = java.util.regex.Pattern
            .compile("(?i)(?:giảm\\s*tối\\s*đa|giam\\s*toi\\s*da|tối\\s*đa|toi\\s*da)\\s*[:\\-]?\\s*([0-9][0-9.,]*\\s*(?:triệu|tr|nghìn|nghin|k|đ|₫)?)")
            .matcher(value);
        if (!m.find()) return -1;
        return parseVoucherAmount(m.group(1));
    }

    private void renderVoucherList(Set<String> selected){
        if (voucherList == null) return;
        voucherList.removeAllViews();

        int p = 30, c = 100000;
        try { p = Integer.parseInt(minPercent.getText().toString().trim()); } catch(Exception ignored) {}
        try { c = Integer.parseInt(minCap.getText().toString().trim()); } catch(Exception ignored) {}

        boolean filter = percentSwitch != null && percentSwitch.isChecked();
        Set<String> observed = prefs.getStringSet("observed_vouchers", new HashSet<String>());
        int shown = 0, unknown = 0;

        for (String name : observed) {
            int percent = parseVoucherPercent(name);
            int cap = parseVoucherCap(name);

            if (percent < 0 || cap < 0) {
                unknown++;
                continue;
            }
            if (filter && (percent < p || cap < c)) continue;

            CheckBox cb = new CheckBox(this);
            cb.setText(name);
            cb.setTextColor(WHITE);
            cb.setTextSize(14);
            cb.setButtonTintList(android.content.res.ColorStateList.valueOf(ORANGE));
            cb.setPadding(7,7,7,7);
            cb.setBackground(shape(PANEL,14));
            cb.setChecked(selected.contains(name));
            cb.setOnCheckedChangeListener((b,checked)->{
                Set<String> next = new HashSet<>(prefs.getStringSet("selected_vouchers",new HashSet<String>()));
                if (checked) next.add(name); else next.remove(name);
                prefs.edit().putStringSet("selected_vouchers",next).apply();
                addLog((checked?"Chọn: ":"Bỏ chọn: ")+name);
            });
            voucherList.addView(cb);
            gap(voucherList,7);
            shown++;
        }

        if (shown == 0) {
            voucherList.addView(text(
                observed.isEmpty()
                    ? "Chưa đọc được voucher. Mở Shopee và vào trang voucher trước."
                    : "Chưa có voucher đọc được đầy đủ % giảm và mức giảm tối đa phù hợp.",
                13,false,MUTED));
        }
        if (unknown > 0) {
            gap(voucherList,6);
            voucherList.addView(text(
                unknown + " mục chưa đủ dữ liệu để lọc chính xác. Xem tại tab Voucher đã lưu.",
                12,false,MUTED));
        }
    }
    private void saveAndFilter(){
        try{
            int p=Integer.parseInt(minPercent.getText().toString().trim());
            int c=Integer.parseInt(minCap.getText().toString().trim());
            if(p<0||p>100||c<0)throw new NumberFormatException();
            prefs.edit().putString("min_percent",String.valueOf(p))
                .putString("min_cap",String.valueOf(c))
                .putBoolean("percent_filter",percentSwitch.isChecked()).apply();
            renderVoucherList(prefs.getStringSet("selected_vouchers",new HashSet<String>()));
            toast("Đã lưu điều kiện lọc");
        }catch(Exception e){
            toast("Nhập % từ 0 đến 100 và số tiền không âm");
        }
    }

    private void showDeal(){
        content.removeAllViews();
        label(content,"Cấu hình săn Deal SVIP");

        label(content,"Giá gốc (nghìn đồng)");
        targetPrice=field(prefs.getString("target","10000"),"Ví dụ: 10000 = 10 triệu");
        targetPrice.setInputType(2);
        content.addView(targetPrice,new LinearLayout.LayoutParams(-1,52));
        gap(content,12);

        label(content,"Biên độ tăng/giảm ± (nghìn đồng)");
        margin=field(prefs.getString("margin","2000"),"Ví dụ: 2000 = 2 triệu");
        margin.setInputType(2);
        content.addView(margin,new LinearLayout.LayoutParams(-1,52));
        gap(content,12);

        TextView rangeInfo=text("",14,true,ORANGE);
        rangeInfo.setBackground(shape(PANEL,14));
        pad(rangeInfo,14,14,14,14);
        content.addView(rangeInfo);
        gap(content,12);

        Runnable updateRange=()->{
            try{
                long base=Long.parseLong(targetPrice.getText().toString().trim());
                long delta=Long.parseLong(margin.getText().toString().trim());
                if(base<=0||delta<0)throw new NumberFormatException();
                long low=Math.max(0,base-delta)*1000L;
                long high=(base+delta)*1000L;
                rangeInfo.setText("Khoảng giá được phép đặt:\n"
                    +String.format(Locale.getDefault(),"%,d",low)+"đ - "
                    +String.format(Locale.getDefault(),"%,d",high)+"đ");
            }catch(Exception e){
                rangeInfo.setText("Vui lòng nhập giá gốc và biên độ hợp lệ.");
            }
        };
        updateRange.run();

        TextView save=button("Lưu cấu hình Deal SVIP",true);
        content.addView(save);
        save.setOnClickListener(v->{
            try{
                long base=Long.parseLong(targetPrice.getText().toString().trim());
                long delta=Long.parseLong(margin.getText().toString().trim());
                if(base<=0||delta<0)throw new NumberFormatException();
                prefs.edit()
                    .putString("target",String.valueOf(base))
                    .putString("margin",String.valueOf(delta))
                    .apply();
                updateRange.run();
                addLog("Đã lưu cấu hình Deal SVIP: giá gốc "+base+" nghìn, biên độ ±"+delta+" nghìn");
                toast("Đã lưu cấu hình Deal SVIP");
            }catch(Exception e){
                toast("Giá gốc phải lớn hơn 0, biên độ không được âm");
            }
        });

        gap(content,15);
        addSchedule(content);
        addStartStop(content,true);
        content.addView(text("Giá gốc dùng làm mốc tính toán. Giá nằm trong khoảng cho phép mới đủ điều kiện đặt; chưa kết nối đọc giá Shopee tự động.",12,false,MUTED));
    }
    private void showSaved(){
        content.removeAllViews();label(content,"Voucher đã chọn và lưu trên máy");
        Set<String> selected=prefs.getStringSet("selected_vouchers",new HashSet<String>());
        if(selected.isEmpty())content.addView(text("Chưa có voucher tự chọn. Vào tab Săn mã để chọn.",14,false,MUTED));
        else for(String s:selected){TextView item=text("✓ "+s,14,false,WHITE);pad(item,12,12,12,12);item.setBackground(shape(PANEL,13));content.addView(item);gap(content,7);}

        gap(content,14);label(content,"Voucher nhận diện từ màn hình Shopee");
        Set<String> observed=prefs.getStringSet("observed_vouchers",new HashSet<String>());
        if(observed.isEmpty()){
            content.addView(text("Chưa phát hiện voucher. Bật Trợ năng Săn Mã Pro, mở Shopee và vào trang có voucher.",13,false,MUTED));
        }else{
            for(String s:observed){TextView item=text("• "+s,13,false,WHITE);pad(item,12,10,12,10);item.setBackground(shape(PANEL,13));content.addView(item);gap(content,6);}
        }
        gap(content,14);
        label(content,"Dữ liệu Shopee đang đọc");
        String snapshot=prefs.getString("last_shopee_snapshot","");
        if(snapshot.isEmpty()){
            content.addView(text("Chưa có dữ liệu màn hình Shopee.",13,false,MUTED));
        }else{
            TextView raw=text(snapshot,12,false,WHITE);
            raw.setTextIsSelectable(true);
            raw.setBackground(shape(PANEL,13));
            pad(raw,12,12,12,12);
            content.addView(raw);
        }

        long scanAt=prefs.getLong("last_shopee_scan_at",0L);
        if(scanAt>0){
            String stamp=new SimpleDateFormat("dd/MM HH:mm:ss",Locale.getDefault()).format(new Date(scanAt));
            content.addView(text("Lần đọc màn hình gần nhất: "+stamp,11,false,MUTED));
        }
        gap(content,12);TextView clear=button("Xóa danh sách đã lưu",false);content.addView(clear);
        clear.setOnClickListener(v->{prefs.edit().remove("selected_vouchers").apply();addLog("Đã xóa danh sách voucher đã chọn");showSaved();});
    }
    private void showLogs(){
        content.removeAllViews();label(content,"Nhật ký hoạt động");
        String logs=prefs.getString("logs","");
        TextView body=text(logs.isEmpty()?"Chưa có hoạt động.":logs,13,false,WHITE);body.setBackground(shape(PANEL,14));pad(body,13,13,13,13);content.addView(body);
        gap(content,10);TextView clear=button("Xóa nhật ký",false);content.addView(clear);
        clear.setOnClickListener(v->{prefs.edit().remove("logs").apply();showLogs();});
    }
    private void addLog(String s){
        String old=prefs.getString("logs","");String stamp=new SimpleDateFormat("dd/MM HH:mm:ss",Locale.getDefault()).format(new Date());
        String next=stamp+"  "+s+"\n"+old;prefs.edit().putString("logs",next).apply();
    }
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    private void addSchedule(LinearLayout box){
        LinearLayout r=row();r.addView(text("Hẹn giờ bắt đầu",15,false,WHITE),new LinearLayout.LayoutParams(0,-2,1));
        timeSwitch=new Switch(this);timeSwitch.setChecked(true);r.addView(timeSwitch);box.addView(r);gap(box,8);
        LinearLayout fields=row();hour=field("00","HH");minute=field("00","MM");second=field("00","SS");
        fields.addView(hour,new LinearLayout.LayoutParams(0,52,1));fields.addView(text(" : ",17,true,WHITE));
        fields.addView(minute,new LinearLayout.LayoutParams(0,52,1));fields.addView(text(" : ",17,true,WHITE));
        fields.addView(second,new LinearLayout.LayoutParams(0,52,1));box.addView(fields);gap(box,17);
    }
    private void addStartStop(LinearLayout box, boolean dealMode){
        LinearLayout r=row();
        TextView start=button("▶ Bắt đầu",true);
        TextView stop=button("■ Dừng",false);
        addWeighted(r,start,0);
        addWeighted(r,stop,8);
        box.addView(r);
        start.setOnClickListener(v->startTimer(dealMode));
        stop.setOnClickListener(v->stopTimer(dealMode));
    }

    private void startTimer(boolean dealMode){
        long delay=0;
        if(timeSwitch!=null&&timeSwitch.isChecked())try{
            int h=Integer.parseInt(hour.getText().toString());
            int m=Integer.parseInt(minute.getText().toString());
            int sec=Integer.parseInt(second.getText().toString());
            if(h<0||h>23||m<0||m>59||sec<0||sec>59)throw new Exception();
            java.util.Calendar c=java.util.Calendar.getInstance();
            c.set(java.util.Calendar.HOUR_OF_DAY,h);
            c.set(java.util.Calendar.MINUTE,m);
            c.set(java.util.Calendar.SECOND,sec);
            c.set(java.util.Calendar.MILLISECOND,0);
            if(c.getTimeInMillis()<=System.currentTimeMillis())
                c.add(java.util.Calendar.DAY_OF_YEAR,1);
            delay=c.getTimeInMillis()-System.currentTimeMillis();
        }catch(Exception e){
            status.setText("● Giờ không hợp lệ");
            return;
        }

        final boolean isDeal=dealMode;
        long end=System.currentTimeMillis()+delay;
        if(isDeal){
            dealRunning=true;
            dealEndAt=end;
            if(dealTicker!=null)handler.removeCallbacks(dealTicker);
        }else{
            huntRunning=true;
            huntEndAt=end;
            if(huntTicker!=null)handler.removeCallbacks(huntTicker);
        }

        status.setText(delay>0?"● Đang chờ đến giờ":"● Đang chạy hẹn giờ");
        Runnable task=new Runnable(){
            public void run(){
                boolean active=isDeal?dealRunning:huntRunning;
                if(!active)return;
                long finish=isDeal?dealEndAt:huntEndAt;
                long remain=Math.max(0,finish-System.currentTimeMillis());
                long hh=TimeUnit.MILLISECONDS.toHours(remain);
                long mm=TimeUnit.MILLISECONDS.toMinutes(remain)%60;
                long ss=TimeUnit.MILLISECONDS.toSeconds(remain)%60;
                clock.setText(String.format(Locale.getDefault(),"%02d:%02d:%02d",hh,mm,ss));
                if(remain==0){
                    if(isDeal)dealRunning=false;else huntRunning=false;
                    status.setText(isDeal?"● Deal SVIP đến giờ":"● Săn mã đến giờ");
                    addLog(isDeal?"Hẹn giờ Deal SVIP đến hạn":"Hẹn giờ Săn mã đến hạn");
                    return;
                }
                handler.postDelayed(this,250);
            }
        };

        if(isDeal)dealTicker=task;else huntTicker=task;
        handler.post(task);
        addLog(isDeal?"Bắt đầu hẹn giờ Deal SVIP":"Bắt đầu hẹn giờ Săn mã");
    }

    private void stopTimer(boolean dealMode){
        if(dealMode){
            dealRunning=false;
            if(dealTicker!=null)handler.removeCallbacks(dealTicker);
        }else{
            huntRunning=false;
            if(huntTicker!=null)handler.removeCallbacks(huntTicker);
        }
        clock.setText("00:00:00");
        status.setText(dealMode?"● Đã dừng Deal SVIP":"● Đã dừng Săn mã");
        addLog(dealMode?"Đã dừng hẹn giờ Deal SVIP":"Đã dừng hẹn giờ Săn mã");
    }

    @Override protected void onDestroy(){
        huntRunning=false;
        dealRunning=false;
        if(huntTicker!=null)handler.removeCallbacks(huntTicker);
        if(dealTicker!=null)handler.removeCallbacks(dealTicker);
        super.onDestroy();
    }
}
