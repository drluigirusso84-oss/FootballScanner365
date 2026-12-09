package com.footballscanner365;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.TextView;
import java.util.Locale;

public final class QuoteAccessibilityService extends AccessibilityService {
    private static final String PKG="eu.livesport.FlashScore_com";
    private static final String OLD="eu.livesport.Diretta_it";
    private final Handler handler=new Handler(Looper.getMainLooper());
    private WindowManager manager;
    private TextView floating;
    private long lastCheck=0L;
    private boolean direttaActive=false;
    private final Runnable periodic=new Runnable(){
        @Override public void run(){
            if(direttaActive) inspect();
            handler.postDelayed(this,60000);
        }
    };
    private int dp(int x) {return (int)(x*getResources().getDisplayMetrics().density+.5f);}

    @Override protected void onServiceConnected(){
        super.onServiceConnected();
        manager=(WindowManager)getSystemService(WINDOW_SERVICE);
        handler.postDelayed(periodic,60000);
    }

    private boolean isDiretta(String pkg) {return PKG.equals(pkg)||OLD.equals(pkg);}

    @Override public void onAccessibilityEvent(AccessibilityEvent event){
        if(event==null||event.getPackageName()==null)return;
        String pkg=event.getPackageName().toString();
        if(!isDiretta(pkg)){
            if(direttaActive){direttaActive=false;hideFloating();}
            return;
        }
        direttaActive=true;
        showFloating();
        long now=System.currentTimeMillis();
        if(now-lastCheck<1800)return;
        inspect();
    }

    private void inspect(){
        lastCheck=System.currentTimeMillis();
        AccessibilityNodeInfo root=getRootInActiveWindow();
        if(root==null || root.getPackageName()==null ||
            !isDiretta(root.getPackageName().toString())) return;
        int screenWidth=getResources().getDisplayMetrics().widthPixels;
        Scanner.Scan scan=Scanner.read(root,screenWidth);
        ScanStore.add(this,scan.matches,scan.texts,root.getPackageName().toString());
        if(floating!=null) floating.setText("⭐ "+ScanStore.favoritesCount(this));
    }

    private void showFloating(){
        if(floating!=null || manager==null)return;
        floating=new TextView(this);
        floating.setText("⭐ "+ScanStore.favoritesCount(this));
        floating.setTextSize(17);
        floating.setTextColor(Color.WHITE);
        floating.setGravity(Gravity.CENTER);
        floating.setPadding(dp(10),dp(7),dp(10),dp(7));
        floating.setBackgroundColor(Color.rgb(30,78,109));
        floating.setOnClickListener(v->{
            Intent i=new Intent(this,MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(i);
        });
        WindowManager.LayoutParams p=new WindowManager.LayoutParams(
            dp(74),dp(46),WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT);
        p.gravity=Gravity.END|Gravity.TOP;
        p.y=dp(115);
        try{manager.addView(floating,p);}catch(Exception e){floating=null;}
    }

    private void hideFloating(){
        if(floating==null || manager==null)return;
        try{manager.removeView(floating);}catch(Exception ignored){}
        floating=null;
    }

    @Override public void onInterrupt(){}
    @Override public void onDestroy(){
        direttaActive=false;handler.removeCallbacksAndMessages(null);hideFloating();
        super.onDestroy();
    }
}
