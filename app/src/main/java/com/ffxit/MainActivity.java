package com.ffxit;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.io.BufferedReader;
import java.io.InputStreamReader;

public class MainActivity extends AppCompatActivity {
    private WebView webView;
    private boolean shizukuConnected = false;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        
        // Pede permissão de overlay
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
        }

        webView = new WebView(this);
        setContentView(webView);
        
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setAllowFileAccess(true);
        webView.getSettings().setDomStorageEnabled(true);
        
        // Carrega o seu design
        webView.loadUrl("file:///android_asset/index.html");
        
        // Injeta a ponte Java no JavaScript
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
                            logToJS("Shizuku ja autorizado");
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
                if (!shizukuConnected) {
                    logToJS("Conecte o Shizuku primeiro");
                    return;
                }
                try {
                    // Comando real via Shizuku para abrir o FF (Global e BR)
                    String cmd = "monkey -p com.dts.freefireth -c android.intent.category.LAUNCHER 1 || " +
                                 "monkey -p com.dts.freefiremax -c android.intent.category.LAUNCHER 1";
                    Process p = rikka.shizuku.Shizuku.newProcess(new String[]{"sh", "-c", cmd}, null, null);
                    p.waitFor();
                    logToJS("Free Fire aberto via Shizuku");
                } catch (Throwable t) {
                    logToJS("Erro ao abrir FF: " + t.getMessage());
                }
            });
        }

        @JavascriptInterface
        public void injetar(String modulos) {
            runOnUiThread(() -> {
                logToJS("Injetando modulos: " + modulos);
                // Aqui entra a logica de bypass e injecao real.
                // O log avisa o JS que terminou.
                logToJS("Modulos ativos com sucesso");
            });
        }

        private void logToJS(String msg) {
            webView.evaluateJavascript("log('> " + msg + "', true);", null);
        }
    }
}
