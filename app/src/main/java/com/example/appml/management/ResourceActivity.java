package com.example.appml.management;

import android.content.Intent;
import android.os.Bundle;
import android.text.*;
import android.widget.*;
import androidx.appcompat.app.AlertDialog;
import com.example.appml.BaseActivity;
import com.example.appml.services.RetrofitInstance;
import com.example.appml.views.Screen;
import com.google.gson.*;
import java.util.*;
import retrofit2.*;

public class ResourceActivity extends BaseActivity {
    private ResourceSpec spec;
    private ArrayList<String> caps;
    private int parent;
    private Screen screen;
    private boolean reload;
    private String query="", reportStart="", reportEnd="";
    private final Set<String> cursors=new HashSet<>();
    private final List<JsonObject> records=new ArrayList<>();
    private LinearLayout results;
    private TextView state;
    private Button more;
    private int generation;
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        caps=getIntent().getStringArrayListExtra("caps");
        if(caps==null) caps=new ArrayList<>();
        parent=getIntent().getIntExtra("parent",0);
        try { spec=ResourceSpec.get(getIntent().getStringExtra("resource"),parent); }
        catch(Exception e) { finish(); return; }
        build(); load();
    }
    private boolean can(String action) { return ManagementData.allowed(caps,spec.capability,action); }
    private void build() {
        screen=new Screen(this,spec.title);
        if(spec.writable && can("create") && !spec.key.equals("membros"))
            screen.button("Criar "+spec.singular,v -> edit(spec.key,parent,0,null));
        if(spec.key.equals("membros") && can("create"))
            screen.button("Vincular membro",v -> edit("membros",parent,0,null));
        if(spec.key.equals("mensalidades") && can("generate"))
            screen.button("Gerar mensalidades",v -> pickParent(this,caps,"gerar"));
        if(spec.key.equals("escalas") || spec.key.equals("mensalidades")) {
            screen.button(parent>0?"Trocar ministério · #"+parent:"Selecionar ministério",v ->
                Picker.show(this,"ministerios",false,Collections.emptySet(),list -> {
                    if(!list.isEmpty()) { parent=id(list.get(0)); build(); load(); }
                }));
            if(parent>0) screen.button("Todos os ministérios",v -> { parent=0; build(); load(); });
        }
        EditText search=screen.input("Buscar por nome",InputType.TYPE_CLASS_TEXT);
        search.setText(query);
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s,int st,int c,int a) {}
            public void onTextChanged(CharSequence s,int st,int before,int count) {
                query=s.toString(); generation++;
                search.removeCallbacks(searchTask); search.postDelayed(searchTask,350);
            }
            public void afterTextChanged(Editable e) {}
        });
        if(spec.capability.equals("relatorios")) {
            screen.button("Definir período",v -> {
                LinearLayout box=new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
                EditText start=new EditText(this),end=new EditText(this);
                start.setHint("Início AAAA-MM-DD"); end.setHint("Fim AAAA-MM-DD");
                start.setText(reportStart); end.setText(reportEnd); box.addView(start); box.addView(end);
                new AlertDialog.Builder(this).setTitle("Período do relatório").setView(box).setNegativeButton("Cancelar",null)
                    .setPositiveButton("Aplicar",(d,w) -> {
                        String a=start.getText().toString(), z=end.getText().toString();
                        if(!com.example.appml.core.AppRules.validIsoDate(a) || !com.example.appml.core.AppRules.validIsoDate(z) || a.compareTo(z)>0) {
                            Toast.makeText(this,"Informe um período válido.",Toast.LENGTH_SHORT).show(); return;
                        }
                        reportStart=a; reportEnd=z; load();
                    }).show();
            });
            screen.text("Contagem por período. Em instrumentos, cada função preenchida conta uma participação.");
        }
        state=screen.text(""); results=new LinearLayout(this); results.setOrientation(LinearLayout.VERTICAL); screen.body.addView(results);
        more=screen.button("Mais resultados",v -> {}); more.setVisibility(android.view.View.GONE);
    }
    private final Runnable searchTask=() -> load();
    private String path() {
        String path=spec.path;
        if(spec.key.equals("escalas") && parent>0) path += "?ministerio_id="+parent;
        if(spec.key.equals("mensalidades") && parent>0) path += "?ministerio_id="+parent;
        if(spec.capability.equals("relatorios") && !reportStart.isEmpty())
            path += "?inicio="+reportStart+"&fim="+reportEnd;
        return path;
    }
    private void load() {
        generation++; more.setText("Mais resultados"); records.clear(); cursors.clear(); results.removeAllViews(); more.setVisibility(android.view.View.GONE);
        fetch(null,generation);
    }
    private void fetch(String cursor,int gen) {
        state.setText("Carregando…");
        RetrofitInstance.api(this).read(path(),query.trim().isEmpty()?null:query,cursor).enqueue(new Callback<JsonElement>() {
            public void onResponse(Call<JsonElement> c,Response<JsonElement> r) {
                if(gen!=generation || isFinishing()) return;
                if(!r.isSuccessful() || r.body()==null) { failed(); return; }
                if(spec.key.equals("mensalidades") && cursor==null && r.body().isJsonObject()) {
                    JsonObject envelope=r.body().getAsJsonObject();
                    if(envelope.has("total_pago")) state.setText("Caixa pago · R$ "+ManagementData.string(envelope,"total_pago"));
                }
                List<JsonObject> page=ManagementData.items(r.body()); records.addAll(page);
                for(JsonObject item:page) screenRow(item);
                String summary="";
                if(spec.key.equals("mensalidades") && r.body().isJsonObject())
                    summary=ManagementData.string(r.body().getAsJsonObject(),"total_pago");
                state.setText((records.isEmpty()?"Nenhum resultado. ":"")+(summary.isEmpty()?"":"Caixa pago · R$ "+summary));
                String next=ManagementData.cursor(r.body());
                if(next==null) next=r.headers().get("X-Next-Cursor");
                final String nextPage=next;
                if(nextPage!=null && cursors.add(nextPage)) {
                    more.setVisibility(android.view.View.VISIBLE);
                    more.setOnClickListener(v -> { more.setVisibility(android.view.View.GONE); fetch(nextPage,gen); });
                } else more.setVisibility(android.view.View.GONE);
            }
            public void onFailure(Call<JsonElement> c,Throwable e) { if(gen==generation) failed(); }
        });
    }
    private void screenRow(JsonObject item) {
        String label=ManagementData.label(item);
        if(spec.key.equals("mensalidades")) label=ManagementData.string(item,"mes")+"/"+ManagementData.string(item,"ano")
                +" · "+ManagementData.string(item,"status")+" · "+ManagementData.string(item,"valor");
        if(spec.capability.equals("relatorios")) {
            String count=ManagementData.string(item,"count");
            if(!count.isEmpty()) label += " · "+count;
        }
        final String text=label;
        Button row=new Button(this); row.setText(text); results.addView(row);
        row.setOnClickListener(v -> detail(id(item),item));
    }
    private void failed() {
        state.setText("Falha ao carregar. Verifique o acesso à API.");
        more.setVisibility(android.view.View.VISIBLE); more.setText("Tentar novamente"); more.setOnClickListener(v -> load());
    }
    private void detail(int id,JsonObject fallback) {
        if(spec.capability.equals("relatorios")) { showDetail(id,fallback); return; }
        RetrofitInstance.api(this).read(spec.path+"/"+id,null,null).enqueue(new Callback<JsonElement>() {
            public void onResponse(Call<JsonElement> c,Response<JsonElement> r) {
                if(r.isSuccessful() && r.body()!=null && r.body().isJsonObject()) showDetail(id,r.body().getAsJsonObject());
                else Toast.makeText(ResourceActivity.this,"Detalhe indisponível.",Toast.LENGTH_SHORT).show();
            }
            public void onFailure(Call<JsonElement> c,Throwable e) { Toast.makeText(ResourceActivity.this,"Falha de conexão.",Toast.LENGTH_SHORT).show(); }
        });
    }
    private void showDetail(int id,JsonObject item) {
        Screen detail=new Screen(this,spec.title+" · "+ManagementData.label(item));
        detail.button("Voltar à lista",v -> { build(); load(); });
        for(String k:new String[]{"nome","email","data","hora","ministerio_nome","mes","ano","valor","status","role","ativo",
                "interprete","tom_original","obs","lider","administrador","funcao","count","total","ultima_data","instrumento"})
            if(!ManagementData.string(item,k).isEmpty()) detail.text(k.replace('_',' ')+ " · "+ManagementData.string(item,k));
        if(spec.writable && can("update") && !spec.key.equals("membros"))
            detail.button("Editar",v -> edit(spec.key,parent,id,item));
        if(spec.writable && can("delete"))
            detail.button("Excluir",v -> confirm("Excluir este registro?",() -> remove(id)));
        if(spec.key.equals("musicas") && ManagementData.allowed(caps,"versoes","read"))
            detail.button("Versões",v -> open(this,caps,"versoes",id));
        if(spec.key.equals("ministerios") && ManagementData.allowed(caps,"membros","read"))
            detail.button("Membros",v -> open(this,caps,"membros",id));
        if(spec.key.equals("mensalidades") && "pendente".equalsIgnoreCase(ManagementData.string(item,"status")) && can("pay"))
            detail.button("Registrar pagamento",v -> confirm("Confirmar pagamento?",() -> pay(id,item)));
    }
    private void confirm(String text,Runnable action) {
        new AlertDialog.Builder(this).setMessage(text).setNegativeButton("Cancelar",null)
                .setPositiveButton("Confirmar",(d,w) -> action.run()).show();
    }
    private void remove(int id) {
        RetrofitInstance.api(this).delete(spec.path+"/"+id).enqueue(new Callback<JsonElement>() {
            public void onResponse(Call<JsonElement> c,Response<JsonElement> r) { if(r.isSuccessful()) { build(); load(); } else failedToast(r.code()); }
            public void onFailure(Call<JsonElement> c,Throwable e) { failedToast(0); }
        });
    }
    private void pay(int id,JsonObject item) {
        JsonObject data=new JsonObject(); if(item.has("lock_version")) data.add("lock_version",item.get("lock_version"));
        RetrofitInstance.api(this).update("mensalidades/"+id+"/pagamento",data).enqueue(new Callback<JsonElement>() {
            public void onResponse(Call<JsonElement> c,Response<JsonElement> r) { if(r.isSuccessful()) { build(); load(); } else failedToast(r.code()); }
            public void onFailure(Call<JsonElement> c,Throwable e) { failedToast(0); }
        });
    }
    private void failedToast(int code) { Toast.makeText(this,code==409?"Registro alterado. Atualize a lista.":"Operação não concluída.",Toast.LENGTH_SHORT).show(); }
    private void edit(String key,int parent,int id,JsonObject item) {
        reload=true;
        Intent i=new Intent(this,EditorActivity.class).putExtra("resource",key).putExtra("parent",parent).putExtra("id",id);
        if(item!=null) i.putExtra("item",item.toString());
        startActivity(i);
    }
    @Override protected void onResume() {
        super.onResume();
        if(reload && spec!=null) { reload=false; build(); load(); }
    }
    public static void open(android.app.Activity a,ArrayList<String> caps,String key,int parent) {
        a.startActivity(new Intent(a,ResourceActivity.class).putExtra("resource",key).putExtra("parent",parent)
                .putStringArrayListExtra("caps",caps));
    }
    public static void pickParent(android.app.Activity a,ArrayList<String> caps,String key) {
        Picker.show(a,"ministerios",false,Collections.emptySet(),list -> {
            if(list.isEmpty()) return;
            int id=id(list.get(0));
            if(key.equals("gerar")) a.startActivity(new Intent(a,EditorActivity.class).putExtra("resource",key).putExtra("parent",id).putExtra("id",0));
            else open(a,caps,key,id);
        });
    }
    static int id(JsonObject item) { try { return item.get("id").getAsInt(); } catch(Exception e) { return 0; } }
}
