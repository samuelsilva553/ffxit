package com.ffxit;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.WindowManager;
import android.webkit.WebView;

public class OverlayService extends Service {
    private WindowManager wm;
    private WebView menuView;
    private WebView espView;

    @Override
    public void onCreate() {
        super.onCreate();
        
        String CHANNEL_ID = "ffxit_channel";
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "FF XIT", NotificationManager.IMPORTANCE_LOW);
            ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(channel);
        }
        Notification notification = new Notification.Builder(this, CHANNEL_ID)
                .setContentTitle("FF XIT PRO").setContentText("Overlay ativo")
                .setSmallIcon(android.R.drawable.ic_menu_compass).build();
        startForeground(1, notification);

        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        int type = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ? 
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE;

        // 1. ESP View (Invisível)
        espView = new WebView(this);
        espView.setBackgroundColor(0x00000000);
        espView.getSettings().setJavaScriptEnabled(true);
        espView.loadUrl("file:///android_asset/esp_view.html");
        WindowManager.LayoutParams espParams = new WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
            type, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE, PixelFormat.TRANSLUCENT);
        wm.addView(espView, espParams);

        // 2. Menu View (Botão branco e painel)
        menuView = new WebView(this);
        menuView.setBackgroundColor(0x00000000);
        menuView.getSettings().setJavaScriptEnabled(true);
        menuView.loadUrl("file:///android_asset/menu.html");
        WindowManager.LayoutParams menuParams = new WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
            type, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        menuParams.gravity = Gravity.TOP | Gravity.START;
        wm.addView(menuView, menuParams);
    }

    @Override
    public void onDestroy() {
        if (menuView != null) wm.removeView(menuView);
        if (espView != null) wm.removeView(espView);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }
}
