package com.example.appml.views;

import android.os.Bundle;
import android.text.InputType;
import android.widget.*;
import com.example.appml.BaseActivity;
import com.example.appml.services.RetrofitInstance;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import retrofit2.*;

public class AccountActivity extends BaseActivity {
    private Screen screen;
    private EditText name, email, current, password, confirmation;
    private Button save;
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        screen = new Screen(this, "Meu perfil");
        screen.text("Carregando perfil…");
        RetrofitInstance.api(this).read("me", null, null).enqueue(new Callback<JsonElement>() {
            public void onResponse(Call<JsonElement> call, Response<JsonElement> r) {
                if (!r.isSuccessful() || r.body() == null || !r.body().isJsonObject()) { error(); return; }
                JsonObject obj = r.body().getAsJsonObject();
                screen = new Screen(AccountActivity.this, "Meu perfil");
                name = screen.input("Nome", InputType.TYPE_CLASS_TEXT);
                email = screen.input("Email", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
                if (obj.has("nome") && !obj.get("nome").isJsonNull()) name.setText(obj.get("nome").getAsString());
                if (obj.has("email") && !obj.get("email").isJsonNull()) email.setText(obj.get("email").getAsString());
                current = screen.input("Senha atual", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
                password = screen.input("Nova senha (opcional)", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
                confirmation = screen.input("Confirmar nova senha", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
                save = screen.button("Salvar", v -> submit());
            }
            public void onFailure(Call<JsonElement> call, Throwable e) { error(); }
        });
    }
    private void error() {
        screen.text("Perfil indisponível. Verifique a conexão e a configuração da API.");
        screen.button("Tentar novamente", v -> recreate());
    }
    private void submit() {
        String n = name.getText().toString().trim(), e = email.getText().toString().trim();
        String c = current.getText().toString(), p = password.getText().toString(), confirm = confirmation.getText().toString();
        if (n.isEmpty() || e.isEmpty() || c.isEmpty() || !p.equals(confirm)) {
            Toast.makeText(this, "Confira os dados e as senhas.", Toast.LENGTH_SHORT).show(); return;
        }
        JsonObject body = new JsonObject(), profile = new JsonObject();
        profile.addProperty("nome", n); profile.addProperty("email", e); profile.addProperty("senha_atual", c);
        if (!p.isEmpty()) { profile.addProperty("password", p); profile.addProperty("password_confirmation", confirm); }
        body.add("usuario", profile); save.setEnabled(false);
        RetrofitInstance.api(this).update("me", body).enqueue(new Callback<JsonElement>() {
            public void onResponse(Call<JsonElement> call, Response<JsonElement> r) {
                save.setEnabled(true);
                if (r.isSuccessful()) { Toast.makeText(AccountActivity.this, "Perfil atualizado.", Toast.LENGTH_SHORT).show(); finish(); }
                else Toast.makeText(AccountActivity.this, r.code() == 422 ? "Dados ou senha inválidos." : "Falha ao salvar.", Toast.LENGTH_SHORT).show();
            }
            public void onFailure(Call<JsonElement> call, Throwable e) { save.setEnabled(true); Toast.makeText(AccountActivity.this, "Falha de conexão.", Toast.LENGTH_SHORT).show(); }
        });
    }
}
