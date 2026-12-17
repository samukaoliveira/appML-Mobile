package com.example.appml;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.*;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.example.appml.views.*;
import com.example.appml.management.ManagementActivity;
import com.example.appml.bible.BiblePlanActivity;
import com.example.appml.services.UpdateChecker;
import com.example.appml.worker.WorkScheduler;

public class MainActivity extends BaseActivity {
    private UpdateChecker updates;
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        int p = Math.round(20 * getResources().getDisplayMetrics().density); root.setPadding(p,p,p,p);
        ScrollView scroll = new ScrollView(this); scroll.addView(root); setContentView(scroll);
        TextView title = new TextView(this); title.setText("AppML"); title.setTextSize(28); root.addView(title);
        add(root, "Escalas", EscalasActivity.class);
        add(root, "Músicas", MusicasActivity.class);
        add(root, "Leitura anual da Bíblia", BiblePlanActivity.class);
        add(root, "Minhas mensalidades", MensalidadeActivity.class);
        add(root, "Notificações", NotificationsActivity.class);
        add(root, "Meu perfil", AccountActivity.class);
        add(root, "Administração", ManagementActivity.class);
        Button update = new Button(this); update.setText("Verificar atualização"); root.addView(update);
        updates = new UpdateChecker(this); update.setOnClickListener(v -> updates.checkForUpdate());
        Button exit = new Button(this); exit.setText("Sair"); root.addView(exit); exit.setOnClickListener(v -> logout());
        WorkScheduler.schedule(this);
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED && !getSharedPreferences("AppPrefs", MODE_PRIVATE).getBoolean("asked_notifications", false)) {
            getSharedPreferences("AppPrefs", MODE_PRIVATE).edit().putBoolean("asked_notifications", true).apply();
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
        if (state == null) updates.checkForUpdate();
    }
    private void add(LinearLayout root, String label, Class<?> target) {
        Button b = new Button(this); b.setText(label); root.addView(b);
        b.setOnClickListener(v -> startActivity(new Intent(this, target)));
    }
    @Override protected void onResume() { super.onResume(); if (updates != null) updates.onResume(); }
}
