package com.ffxit;

import android.content.Intent;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {
    private WebView webView;
    private boolean shizukuConnected = false;
    private int mediaResultCode;
    private Intent mediaData;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        webView = new WebView(this);
        setContentView(webView);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setAllowFileAccess(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.setWebViewClient(new WebViewClient());
        
        // Carrega o SEU index.html original
        webView.loadUrl("file:///android_asset/index.html");
        webView.addJavascriptInterface(new WebAppInterface(), "Android");
    }

    public class WebAppInterface {
        @JavascriptInterface
        public void conectarShizuku() {
            runOnUiThread(() -> {
                try {
                    if (rikka.shizuku.Shizuku.pingBinder()) {
                        if (rikka.shizuku.Shizuku.checkSelfPermission() != 0) {
                            rikka.shizuku.Shizuku.requestPermission(2001);
                        } else {
                            shizukuConnected = true;
                            logToJS("Shizuku autorizado!");
                        }
                    } else {
                        logToJS("Shizuku nao esta rodando");
                    }
                } catch (Throwable t) {
                    logToJS("Erro Shizuku: " + t.getMessage());
                }
            });
        }

        @JavascriptInterface
        public void abrirFreeFire() {
            runOnUiThread(() -> {
                try {
                    // 1. Abre o jogo via Shizuku
                    String cmd = "monkey -p com.dts.freefireth -c android.intent.category.LAUNCHER 1 || " +
                                 "monkey -p com.dts.freefiremax -c android.intent.category.LAUNCHER 1";
                    java.lang.reflect.Method newProcess = rikka.shizuku.Shizuku.class.getDeclaredMethod(
                        "newProcess", String[].class, String[].class, String.class);
                    newProcess.setAccessible(true);
                    Process p = (Process) newProcess.invoke(null, new String[]{"sh", "-c", cmd}, null, null);
                    p.waitFor();

                    // 2. Pede permissao de tela pro ESP
                    MediaProjectionManager mpm = (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
                    startActivityForResult(mpm.createScreenCaptureIntent(), 1002);
                    
                } catch (Throwable t) {
                    logToJS("Erro ao abrir FF: " + t.getMessage());
                }
            });
        }

        @JavascriptInterface
        public void toggleFeature(String feature, boolean ativo) {
            runOnUiThread(() -> logToJS(feature + " " + (ativo ? "ON" : "OFF")));
        }

        private void logToJS(String msg) {
            webView.post(() -> {
                String safeMsg = msg.replace("'", "\\'");
                webView.evaluateJavascript("log('> " + safeMsg + "', true);", null);
            });
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == 1002 && res == RESULT_OK) {
            // Permissao de tela concedida, inicia o Overlay Flutuante
            Intent svc = new Intent(this, OverlayService.class);
            svc.putExtra("code", res);
            svc.putExtra("data", data);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(svc);
            else startService(svc);
            
            moveTaskToBack(true); // Minimiza o app pra mostrar o FF
        }
    }
}
