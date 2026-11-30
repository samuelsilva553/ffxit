package com.ffxit;

import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.view.Gravity;
import android.view.WindowManager;
import android.webkit.WebView;

import java.nio.ByteBuffer;

public class OverlayService extends Service {
    private WindowManager wm;
    private WebView menuView;
    private WebView espView;
    
    private MediaProjection projection;
    private VirtualDisplay virtualDisplay;
    private ImageReader imageReader;

    @Override
    public void onCreate() {
        super.onCreate();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);

        int type = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ? 
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE;

        // 1. View do ESP (Invisível ao toque, só desenha)
        espView = new WebView(this);
        espView.setBackgroundColor(0x00000000);
        espView.getSettings().setJavaScriptEnabled(true);
        espView.loadUrl("file:///android_asset/esp_view.html");
        
        WindowManager.LayoutParams espParams = new WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
            type, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | 
                  WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE | 
                  WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        );
        wm.addView(espView, espParams);

        // 2. View do Menu (Botão + Painel)
        menuView = new WebView(this);
        menuView.setBackgroundColor(0x00000000);
        menuView.getSettings().setJavaScriptEnabled(true);
        menuView.loadUrl("file:///android_asset/menu.html");
        
        WindowManager.LayoutParams menuParams = new WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
            type, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        );
        menuParams.gravity = Gravity.TOP | Gravity.START;
        wm.addView(menuView, menuParams);
    }

    // Iniciar Captura (Chamado pelo MainActivity após permissão)
    public void startProjection(int resultCode, Intent data) {
        MediaProjectionManager mpm = (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
        projection = mpm.getMediaProjection(resultCode, data);
        
        int width = getResources().getDisplayMetrics().widthPixels;
        int height = getResources().getDisplayMetrics().heightPixels;
        int dpi = getResources().getDisplayMetrics().densityDpi;

        imageReader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2);
        virtualDisplay = projection.createVirtualDisplay("FF_XIT", width, height, dpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, imageReader.getSurface(), null, null);

        imageReader.setOnImageAvailableListener(reader -> {
            Image image = reader.acquireLatestImage();
            if (image != null) {
                // AQUI A IA TRABALHA:
                // Transformar o Image em Bitmap e rodar a biblioteca de IA (YOLO/ML Kit)
                // Exemplo fictício: Detectar inimigo na posição (X, Y) da tela
                
                // float enemyX = 400; float enemyY = 800; 
                // String js = String.format("drawEsp(%f, %f, 50, 120, %f);", enemyX, enemyY, 15.5);
                // espView.evaluateJavascript(js, null);

                image.close();
            }
        }, new Handler(Looper.getMainLooper()), null);
    }

    @Override
    public void onDestroy() {
        if (menuView != null) wm.removeView(menuView);
        if (espView != null) wm.removeView(espView);
        if (virtualDisplay != null) virtualDisplay.release();
        if (projection != null) projection.stop();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }
}
