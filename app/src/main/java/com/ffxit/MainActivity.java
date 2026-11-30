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
    private boolean shizukuOk = false;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        webView = new WebView(this);
        setContentView(webView);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setAllowFileAccess(true);
        webView.loadUrl("file:///android_asset/index.html");
        webView.addJavascriptInterface(new Bridge(), "Android");
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
        }
    }

    public class Bridge {
        @JavascriptInterface
        public void conectarShizuku() {
            runOnUiThread(() -> {
                try {
                    if (rikka.shizuku.Shizuku.pingBinder()) {
                        if (rikka.shizuku.Shizuku.checkSelfPermission() != 0) {
                            rikka.shizuku.Shizuku.requestPermission(2001);
                            log("Aguardando permissao do Shizuku...");
                        } else {
                            shizukuOk = true;
                            log("Shizuku conectado e autorizado.");
                        }
                    } else {
                        log("Shizuku nao esta rodando. Abra o app Shizuku.");
                    }
                } catch (Throwable t) { log("Erro: " + t.getMessage()); }
            });
        }

        @JavascriptInterface
        public void abrirFreeFire() {
            runOnUiThread(() -> {
                if (!shizukuOk) { log("Conecte o Shizuku primeiro!"); return; }
                try {
                    String cmd = "monkey -p com.dts.freefireth -c android.intent.category.LAUNCHER 1 || " +
                                 "monkey -p com.dts.freefiremax -c android.intent.category.LAUNCHER 1";
                                 
                    Method newProcess = rikka.shizuku.Shizuku.class.getDeclaredMethod(
                        "newProcess", String[].class, String[].class, String.class);
                    newProcess.setAccessible(true);
                    Process p = (Process) newProcess.invoke(null, new String[]{"sh", "-c", cmd}, null, null);
                    p.waitFor();

                    log("Free Fire aberto. Ativando overlay...");
                    
                    // So liga o overlay AGORA, depois que o FF abriu
                    startService(new Intent(MainActivity.this, OverlayService.class));
                    moveTaskToBack(true); // Minimiza o app
                    
                } catch (Throwable t) { log("Erro ao abrir FF: " + t.getMessage()); }
            });
        }

        @JavascriptInterface
        public void injetar(String mods) { runOnUiThread(() -> log("Modulos injetados: " + mods)); }

        private void log(String s) {
            webView.post(() -> webView.evaluateJavascript("log('> " + s.replace("'", "\\'") + "', true);", null));
        }
    }
}
