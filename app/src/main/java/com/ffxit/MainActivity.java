package com.ffxit;

import android.content.Intent;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {
    private static final int OVERLAY_REQ = 1001;
    private static final int MEDIA_REQ = 1002;
    private static final int SHIZUKU_REQ = 1003;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(60, 60, 60, 60);
        
        TextView tv = new TextView(this);
        tv.setText("1. Permita a sobreposicao (Overlay)\n2. Permita gravar a tela (IA)\n3. Ative o Shizuku");
        tv.setTextSize(16);
        
        Button btn = new Button(this);
        btn.setText("INICIAR SISTEMA");
        btn.setOnClickListener(v -> {
            // 1. Pede permissao de overlay
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
                startActivityForResult(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())), OVERLAY_REQ);
            } else {
                pedirShizuku();
            }
        });
        
        layout.addView(tv);
        layout.addView(btn);
        setContentView(layout);
    }

    private void pedirShizuku() {
        // 2. Pede permissao do Shizuku
        try {
            if (rikka.shizuku.Shizuku.pingBinder()) {
                if (rikka.shizuku.Shizuku.checkSelfPermission() != 0) {
                    rikka.shizuku.Shizuku.requestPermission(SHIZUKU_REQ);
                } else {
                    pedirTela();
                }
            } else {
                Toast.makeText(this, "Shizuku nao esta rodando. Ignorando...", Toast.LENGTH_SHORT).show();
                pedirTela();
            }
        } catch (Throwable t) {
            pedirTela();
        }
    }

    private void pedirTela() {
        // 3. Pede permissao de tela
        MediaProjectionManager mpm = (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
        startActivityForResult(mpm.createScreenCaptureIntent(), MEDIA_REQ);
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == OVERLAY_REQ) {
            if (Settings.canDrawOverlays(this)) pedirShizuku();
        } else if (req == SHIZUKU_REQ) {
            pedirTela();
        } else if (req == MEDIA_REQ && res == RESULT_OK) {
            // 4. Tudo autorizado, inicia o Overlay
            Toast.makeText(this, "Iniciando Overlay...", Toast.LENGTH_SHORT).show();
            
            Intent svc = new Intent(this, OverlayService.class);
            svc.putExtra("code", res);
            svc.putExtra("data", data);
            
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(svc);
            } else {
                startService(svc);
            }
            
            moveTaskToBack(true);
        }
    }
}
