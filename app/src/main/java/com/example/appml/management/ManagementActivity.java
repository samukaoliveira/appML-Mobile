package com.example.appml.management;

import android.content.Intent;
import android.os.Bundle;
import com.example.appml.BaseActivity;
import com.example.appml.services.RetrofitInstance;
import com.example.appml.views.Screen;
import com.google.gson.*;
import java.util.ArrayList;
import retrofit2.*;

public class ManagementActivity extends BaseActivity {
    private Screen screen;
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); screen=new Screen(this,"Administração"); screen.text("Verificando permissões…");
        RetrofitInstance.api(this).read("me",null,null).enqueue(new Callback<JsonElement>() {
            public void onResponse(Call<JsonElement> c,Response<JsonElement> r) {
                if(!r.isSuccessful() || r.body()==null || !r.body().isJsonObject()) { failed(); return; }
                ArrayList<String> caps=ManagementData.capabilities(r.body().getAsJsonObject());
                screen=new Screen(ManagementActivity.this,"Administração");
                int count=0;
                for(String key:new String[]{"escalas","musicas","ministerios","membros","usuarios","tipo_skills","mensalidades",
                        "mais_tocadas","mais_escalas","musicas_esquecidas","por_instrumento"}) {
                    String cap=java.util.Arrays.asList("mais_tocadas","mais_escalas","musicas_esquecidas","por_instrumento").contains(key)
                            ? "relatorios" : key;
                    if(!ManagementData.allowed(caps,cap,"read")) continue;
                    ResourceSpec spec=ResourceSpec.get(key,0);
                    screen.button(spec.title,v -> open(key,caps)); count++;
                }
                if(count==0) screen.text("Sua conta não possui acesso administrativo.");
            }
            public void onFailure(Call<JsonElement> c,Throwable e) { failed(); }
        });
    }
    private void open(String key,ArrayList<String> caps) {
        if(key.equals("membros")) {
            ResourceActivity.pickParent(this,caps,key); return;
        }
        startActivity(new Intent(this,ResourceActivity.class).putExtra("resource",key).putStringArrayListExtra("caps",caps));
    }
    private void failed() {
        screen.text("Não foi possível obter as permissões da API.");
        screen.button("Tentar novamente",v -> recreate());
    }
}
