package com.example.appml.views;
import android.content.Intent;
import android.os.Bundle;
import com.example.appml.BaseActivity;
import com.example.appml.services.RetrofitInstance;
import com.google.gson.*;
import retrofit2.*;

public class NotificationsActivity extends BaseActivity {
    private Screen screen;
    private String cursor;
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); screen = new Screen(this, "Notificações"); load("0");
    }
    private void load(String page) {
        RetrofitInstance.api(this).read("notificacoes", null, page).enqueue(new Callback<JsonElement>() {
            public void onResponse(Call<JsonElement> call, Response<JsonElement> r) {
                if (!r.isSuccessful() || r.body() == null || !r.body().isJsonObject()) { failure(); return; }
                JsonObject data = r.body().getAsJsonObject();
                JsonArray items = data.getAsJsonArray("items");
                if (items == null) { failure(); return; }
                if (items.size() == 0 && "0".equals(page)) screen.text("Nenhuma notificação.");
                for (JsonElement item : items) {
                    if (!item.isJsonObject()) continue;
                    JsonObject e = item.getAsJsonObject();
                    if (!e.has("escala_id") || e.get("escala_id").isJsonNull()) continue;
                    int id = e.get("escala_id").getAsInt();
                    screen.button((e.has("tipo") ? e.get("tipo").getAsString() : "Escala") + " · " +
                            (e.has("data") && !e.get("data").isJsonNull() ? e.get("data").getAsString() : ""), v ->
                            startActivity(new Intent(NotificationsActivity.this, EscalaDetalheActivity.class).putExtra("escala_id", id)));
                }
                cursor = data.has("next_cursor") && !data.get("next_cursor").isJsonNull() ? data.get("next_cursor").getAsString() : null;
                if (cursor != null && items.size() >= 50 && !cursor.equals(page))
                    screen.button("Mais notificações", v -> { v.setEnabled(false); load(cursor); });
            }
            public void onFailure(Call<JsonElement> call, Throwable e) { failure(); }
        });
    }
    private void failure() { screen.text("Não foi possível carregar as notificações."); screen.button("Tentar novamente", v -> recreate()); }
}
