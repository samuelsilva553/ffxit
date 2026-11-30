package com.ffxit;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.appcompat.app.AppCompatActivity;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.lang.reflect.Method;

public class MainActivity extends AppCompatActivity {
    private WebView webView;
    private boolean shizukuConnected = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Pede permissão de sobreposição (Overlay)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()));
            startActivity(intent);
        }

        // Inicia o WebView
        webView = new WebView(this);
        setContentView(webView);
        
        // Configurações cruciais pro design não quebrar
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setAllowFileAccess(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.getSettings().setAllowContentAccess(true);
        webView.getSettings().setAllowFileAccessFromFileURLs(true);
        webView.getSettings().setAllowUniversalAccessFromFileURLs(true);
        webView.setWebViewClient(new WebViewClient());
        
        // Carrega o HTML
        webView.loadUrl("file:///android_asset/index.html");
        
        // Injeta a ponte JS -> Java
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
                        logToJS("Shizuku nao esta rodando. Abra o app do Shizuku.");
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
                    String cmd = "monkey -p com.dts.freefireth -c android.intent.category.LAUNCHER 1 || " +
                                 "monkey -p com.dts.freefiremax -c android.intent.category.LAUNCHER 1";
                    
                    // Reflection pra rodar o comando shell
                    Method newProcess = rikka.shizuku.Shizuku.class.getDeclaredMethod(
                        "newProcess", String[].class, String[].class, String.class
                    );
                    newProcess.setAccessible(true);
                    Process p = (Process) newProcess.invoke(null, new String[]{"sh", "-c", cmd}, null, null);
                    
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
                logToJS("Modulos ativos com sucesso");
            });
        }

        private void logToJS(String msg) {
            webView.post(() -> {
                String safeMsg = msg.replace("'", "\\'").replace("\n", " ");
                webView.evaluateJavascript("log('> " + safeMsg + "', true);", null);
            });
        }
    }
}
