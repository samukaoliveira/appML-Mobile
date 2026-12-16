package com.example.appml.worker;

import android.app.*;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import com.example.appml.services.RetrofitInstance;
import com.example.appml.services.SessionStore;
import com.example.appml.views.EscalaDetalheActivity;
import com.google.gson.*;

public class EscalaPollWorker extends Worker {
    public static final String CHANNEL = "escala_updates";
    public EscalaPollWorker(@NonNull Context c, @NonNull WorkerParameters p) { super(c, p); }
    public static boolean permitted(Context c) {
        return (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(c,
                android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)
                && NotificationManagerCompat.from(c).areNotificationsEnabled();
    }
    @NonNull @Override public Result doWork() {
        Context c = getApplicationContext();
        String token = SessionStore.get(c);
        if (token == null) return Result.success();
        android.content.SharedPreferences prefs = c.getSharedPreferences("AppPrefs", Context.MODE_PRIVATE);
        String cursor = prefs.getString("event_cursor", null);
        try {
            for (int page = 0; page < 20; page++) {
                if (!token.equals(SessionStore.get(c))) return Result.success();
                retrofit2.Response<JsonElement> response = RetrofitInstance.api(c).read("notificacoes", null, cursor).execute();
                if (response.code() == 401 || response.code() == 403 || response.code() == 404) return Result.success();
                if (!response.isSuccessful() || response.body() == null) return Result.retry();
                JsonObject body = response.body().getAsJsonObject();
                JsonArray events = body.getAsJsonArray("items");
                String next = body.has("next_cursor") && !body.get("next_cursor").isJsonNull()
                        ? body.get("next_cursor").getAsString() : cursor;
                if (events == null) return Result.retry();
                for (JsonElement element : events) {
                    if (!token.equals(SessionStore.get(c))) return Result.success();
                    if (!element.isJsonObject()) continue;
                    JsonObject e = element.getAsJsonObject();
                    if (!e.has("id") || !e.has("escala_id")) continue;
                    int id = e.get("id").getAsInt(), escala = e.get("escala_id").getAsInt();
                    if (id > 0 && escala > 0 && permitted(c)) notifyEvent(c, id, escala,
                            e.has("tipo") ? e.get("tipo").getAsString() : "", e.has("data") ? e.get("data").getAsString() : "");
                }
                if (next == null || next.equals(cursor) || events.size() == 0) break;
                cursor = next;
                if (token.equals(SessionStore.get(c))) prefs.edit().putString("event_cursor", cursor).commit();
                if (events.size() < 50) break;
            }
            return Result.success();
        } catch (Exception e) { return Result.retry(); }
    }
    private static void notifyEvent(Context c, int id, int escala, String type, String date) {
        if (Build.VERSION.SDK_INT >= 26) {
            c.getSystemService(NotificationManager.class).createNotificationChannel(
                    new NotificationChannel(CHANNEL, "Atualizações de escalas", NotificationManager.IMPORTANCE_DEFAULT));
        }
        Intent intent = new Intent(c, EscalaDetalheActivity.class).putExtra("escala_id", escala)
                .setData(Uri.parse("appml://evento/" + id))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pending = PendingIntent.getActivity(c, id, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        NotificationCompat.Builder n = new NotificationCompat.Builder(c, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("alterada".equals(type) ? "Escala alterada" : "Nova escala")
                .setContentText(date.isEmpty() ? "Toque para ver a escala" : "Escala · " + date)
                .setContentIntent(pending).setAutoCancel(true);
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(c,
                android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return;
        try { NotificationManagerCompat.from(c).notify(id, n.build()); }
        catch (SecurityException ignored) { /* Permission may be revoked after the check. */ }
    }
}
