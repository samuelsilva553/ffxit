package com.ffxit;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {
    private WebView webView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        webView = new WebView(this);
        setContentView(webView);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.loadUrl("file:///android_asset/index.html");
        webView.addJavascriptInterface(new WebAppInterface(), "Android");
    }

    public class WebAppInterface {
        @JavascriptInterface
        public void conectarShizuku() {
            runOnUiThread(() -> logToJS("Shizuku pronto (Modo Nativo)"));
        }

        @JavascriptInterface
        public void abrirFreeFire() {
            runOnUiThread(() -> {
                try {
                    // Abre o Free Fire global ou BR direto pelo Android, sem precisar de Shizuku
                    Intent launchIntent = getPackageManager().getLaunchIntentForPackage("com.dts.freefireth");
                    if (launchIntent == null) {
                        launchIntent = getPackageManager().getLaunchIntentForPackage("com.dts.freefiremax");
                    }
                    
                    if (launchIntent != null) {
                        startActivity(launchIntent);
                        logToJS("Free Fire iniciado!");
                        
                        // Depois de abrir o jogo, minimiza o app e liga o menu flutuante branco
                        new android.os.Handler().postDelayed(() -> {
                            Intent svc = new Intent(MainActivity.this, OverlayService.class);
                            startService(svc);
                            moveTaskToBack(true);
                        }, 2000); // 2 segundos de espera pra dar tempo do jogo abrir
                        
                    } else {
                        logToJS("Free Fire nao instalado.");
                    }
                } catch (Exception e) {
                    logToJS("Erro ao abrir: " + e.getMessage());
                }
            });
        }

        @JavascriptInterface
        public void injetar(String modulos) {
            runOnUiThread(() -> logToJS("Injetado: " + modulos));
        }

        private void logToJS(String msg) {
            webView.post(() -> {
                String safeMsg = msg.replace("'", "\\'");
                webView.evaluateJavascript("log('> " + safeMsg + "', true);", null);
            });
        }
    }
}
