package vn.sanmapro.app;

import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class FloatingPanelService extends Service {
    private WindowManager wm;
    private View panel;
    private WindowManager.LayoutParams params;
    private TextView status;

    @Override public void onCreate(){
        super.onCreate();
        wm=(WindowManager)getSystemService(WINDOW_SERVICE);
        buildPanel();
    }

    private GradientDrawable bg(int color,int radius){
        GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(radius); return d;
    }
    private TextView txt(String value,int size,boolean bold){
        TextView t=new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(Color.WHITE);
        if(bold)t.setTypeface(null, Typeface.BOLD); t.setGravity(Gravity.CENTER); return t;
    }
    private void buildPanel(){
        LinearLayout box=new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(12,10,12,10); box.setBackground(bg(0xEE24242B,22));
        TextView title=txt("SĂN MÃ PRO   ×",14,true); title.setPadding(8,5,8,10);
        box.addView(title,new LinearLayout.LayoutParams(220,-2));
        title.setOnClickListener(v->stopSelf());
        status=txt("● Sẵn sàng",12,false); status.setPadding(5,5,5,10); box.addView(status);
        LinearLayout buttons=new LinearLayout(this); buttons.setOrientation(LinearLayout.HORIZONTAL);
        TextView start=txt("▶ BẮT ĐẦU",12,true); start.setBackground(bg(0xFFFF5335,14)); start.setPadding(10,12,10,12);
        TextView stop=txt("■ DỪNG",12,true); stop.setBackground(bg(0xFF45454F,14)); stop.setPadding(10,12,10,12);
        LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(0,-2,1); bp.setMargins(3,0,3,0);
        buttons.addView(start,bp); buttons.addView(stop,bp); box.addView(buttons);
        start.setOnClickListener(v->{status.setText("● Đã bật điều khiển\nChưa có bộ quét voucher"); Toast.makeText(this,"Bảng nổi đã bật; chức năng quét đang phát triển",Toast.LENGTH_SHORT).show();});
        stop.setOnClickListener(v->status.setText("● Đã dừng"));
        panel=box;
        int type=Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_PHONE;
        params=new WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT,WindowManager.LayoutParams.WRAP_CONTENT,type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        params.gravity=Gravity.TOP|Gravity.RIGHT; params.x=18; params.y=260;
        wm.addView(panel,params);
        title.setOnTouchListener(new View.OnTouchListener(){
            private int startX,startY; private float downX,downY;
            @Override public boolean onTouch(View v,MotionEvent e){
                if(e.getAction()==MotionEvent.ACTION_DOWN){startX=params.x;startY=params.y;downX=e.getRawX();downY=e.getRawY();return true;}
                if(e.getAction()==MotionEvent.ACTION_MOVE){params.x=startX+(int)(downX-e.getRawX());params.y=startY+(int)(e.getRawY()-downY);wm.updateViewLayout(panel,params);return true;}
                return false;
            }
        });
    }
    @Override public int onStartCommand(Intent intent,int flags,int startId){return START_NOT_STICKY;}
    @Override public void onDestroy(){if(panel!=null&&wm!=null){try{wm.removeView(panel);}catch(Exception ignored){} panel=null;}super.onDestroy();}
    @Override public IBinder onBind(Intent intent){return null;}
}
