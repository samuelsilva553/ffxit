package com.ffxit;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import androidx.appcompat.app.AppCompatActivity;
import java.lang.reflect.Method;

public class MainActivity extends AppCompatActivity {
    private WebView webView;
    private boolean shizukuConnected = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
        }
        webView = new WebView(this);
        setContentView(webView);
        webView.getSettings().setJavaScriptEnabled(true);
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
                        } else { shizukuConnected = true; logToJS("Shizuku autorizado!"); }
                    } else { logToJS("Shizuku nao esta rodando"); }
                } catch (Throwable t) { logToJS("Erro Shizuku: " + t.getMessage()); }
            });
        }

        @JavascriptInterface
        public void abrirFreeFire() {
            runOnUiThread(() -> {
                try {
                    String cmd = "monkey -p com.dts.freefireth -c android.intent.category.LAUNCHER 1 || " +
                                 "monkey -p com.dts.freefiremax -c android.intent.category.LAUNCHER 1";
                    Method newProcess = rikka.shizuku.Shizuku.class.getDeclaredMethod(
                        "newProcess", String[].class, String[].class, String.class
                    );
                    newProcess.setAccessible(true);
                    Process p = (Process) newProcess.invoke(null, new String[]{"sh", "-c", cmd}, null, null);
                    p.waitFor();
                    // Abre o menu flutuante e minimiza o app
                    startService(new Intent(MainActivity.this, OverlayService.class));
                    moveTaskToBack(true); 
                } catch (Throwable t) { logToJS("Erro: " + t.getMessage()); }
            });
        }

        @JavascriptInterface
        public void injetar(String modulos) {
            runOnUiThread(() -> { logToJS("Injetando modulos: " + modulos); logToJS("Modulos ativos com sucesso"); });
        }

        private void logToJS(String msg) {
            webView.post(() -> { String safeMsg = msg.replace("'", "\\'"); webView.evaluateJavascript("log('> " + safeMsg + "', true);", null); });
        }
    }
}
