package com.ffxit;

import android.app.Activity;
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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 50, 50, 50);
        
        TextView tv = new TextView(this);
        tv.setText("1. Conceda permissao de Overlay\n2. Permita a gravacao de tela para a IA");
        tv.setTextSize(16);
        
        Button btn = new Button(this);
        btn.setText("INICIAR SISTEMA");
        btn.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
                startActivityForResult(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())), OVERLAY_REQ);
            } else {
                pedirTela();
            }
        });
        
        layout.addView(tv);
        layout.addView(btn);
        setContentView(layout);
    }

    private void pedirTela() {
        MediaProjectionManager mpm = (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
        startActivityForResult(mpm.createScreenCaptureIntent(), MEDIA_REQ);
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == OVERLAY_REQ && Settings.canDrawOverlays(this)) {
            pedirTela();
        } else if (req == MEDIA_REQ && res == RESULT_OK) {
            Toast.makeText(this, "Iniciando Overlay...", Toast.LENGTH_SHORT).show();
            Intent svc = new Intent(this, OverlayService.class);
            startService(svc);
            
            // Passa os dados da tela para o Service
            Intent i = new Intent("FFXIT_START_PROJECTION");
            i.putExtra("code", res);
            i.putExtra("data", data);
            sendBroadcast(i);
            
            moveTaskToBack(true);
        }
    }
}
