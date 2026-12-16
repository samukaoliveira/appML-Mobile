package com.example.appml.management;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.text.*;
import android.widget.*;
import androidx.annotation.Nullable;
import com.example.appml.BaseActivity;
import com.example.appml.core.AppRules;
import com.example.appml.services.RetrofitInstance;
import com.example.appml.views.Screen;
import com.google.gson.*;
import java.io.*;
import java.math.BigDecimal;
import java.util.*;
import okhttp3.*;
import okio.BufferedSink;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class EditorActivity extends BaseActivity {
    private ResourceSpec spec;
    private int id, parent;
    private final JsonObject values=new JsonObject();
    private final Map<String,String> labels=new HashMap<>();
    private Screen screen;
    private Button save;
    private Uri audio;
    private String audioName, audioType;
    private static final int AUDIO_REQUEST=17;
    private static final long MAX_AUDIO=50L*1024*1024;
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        parent=getIntent().getIntExtra("parent",0); id=getIntent().getIntExtra("id",0);
        try {
            spec=ResourceSpec.get(getIntent().getStringExtra("resource"),parent);
            String json=getIntent().getStringExtra("item");
            if(json!=null) {
                JsonObject item=JsonParser.parseString(json).getAsJsonObject();
                for(Map.Entry<String,JsonElement> e:item.entrySet()) values.add(e.getKey(),e.getValue());
                if(spec.key.equals("escalas")) unpackRepertoire(item);
                values.remove("password");
            }
            if(spec.key.equals("escalas") && parent>0 && !values.has("ministerio_id")) values.addProperty("ministerio_id",parent);
            if(spec.key.equals("gerar") && id==0) {
                Calendar c=Calendar.getInstance(); values.addProperty("mes",c.get(Calendar.MONTH)+1); values.addProperty("ano",c.get(Calendar.YEAR));
            }
            if(spec.key.equals("usuarios") && id==0) { values.addProperty("ativo",true); values.addProperty("role","usuario"); }
            render();
        } catch(Exception e) { finish(); }
    }
    private void unpackRepertoire(JsonObject item) {
        JsonElement e=item.get("escalas_musicas");
        if(e==null || !e.isJsonArray()) return;
        int pos=1;
        for(JsonElement x:e.getAsJsonArray()) {
            if(!x.isJsonObject() || pos>4) continue;
            JsonObject row=x.getAsJsonObject();
            if(row.has("id")) values.add("musica_id_"+pos,row.get("id"));
            if(row.has("musica_id")) values.add("musica_id_"+pos,row.get("musica_id"));
            if(row.has("versao") && row.get("versao").isJsonObject()) {
                JsonObject version=row.getAsJsonObject("versao");
                if(version.has("id")) values.add("versao_id_"+pos,version.get("id"));
            }
            if(row.has("versao_id")) values.add("versao_id_"+pos,row.get("versao_id"));
            if(row.has("tom")) values.add("tom_"+pos,row.get("tom"));
            pos++;
        }
    }
    private void render() {
        screen=new Screen(this,(id>0?"Editar ":"Criar ")+spec.singular);
        for(ResourceSpec.Field f:spec.fields) {
            if(f.kind.equals("lookup") || f.kind.equals("multi")) {
                String current=labels.get(f.key);
                if(current==null) current=ManagementData.string(values,f.key);
                if(current.isEmpty() && values.has(f.key) && values.get(f.key).isJsonArray()) current="Selecionado";
                final String display=current;
                screen.button(f.label+(display.isEmpty()?" · Selecionar":" · "+display),v -> select(f));
                if(!f.required) screen.button("Limpar "+f.label,v -> { values.remove(f.key); labels.remove(f.key); dependent(f.key); render(); });
            } else if(f.kind.equals("audio")) {
                screen.button(audioName==null?"Selecionar áudio":audioName,v -> chooseAudio());
                if(audio!=null) screen.button("Remover seleção de áudio",v -> { audio=null; audioName=null; render(); });
            } else if(f.kind.equals("bool")) {
                CheckBox box=new CheckBox(this); box.setText(f.label); box.setChecked("true".equals(ManagementData.string(values,f.key)));
                screen.body.addView(box); box.setOnCheckedChangeListener((b,checked) -> values.addProperty(f.key,checked));
            } else if(f.kind.equals("choice")) {
                screen.button(f.label+" · "+ManagementData.string(values,f.key),v ->
                    new androidx.appcompat.app.AlertDialog.Builder(this).setTitle(f.label)
                        .setItems(f.choices.toArray(new String[0]),(d,w) -> { values.addProperty(f.key,f.choices.get(w)); render(); }).show());
            } else {
                int type=InputType.TYPE_CLASS_TEXT;
                if(f.kind.equals("number")) type=InputType.TYPE_CLASS_NUMBER;
                if(f.kind.equals("money")) type=InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL;
                if(f.kind.equals("email")) type=InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS;
                if(f.kind.equals("password")) type=InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD;
                EditText field=screen.input(f.label+(f.required?" *":""),type);
                field.setText(ManagementData.string(values,f.key));
                field.addTextChangedListener(new TextWatcher() {
                    public void beforeTextChanged(CharSequence s,int st,int c,int a) {}
                    public void onTextChanged(CharSequence s,int st,int before,int count) { values.addProperty(f.key,s.toString()); }
                    public void afterTextChanged(Editable e) {}
                });
                if(f.kind.equals("date")) screen.button("Escolher data",v -> {
                    Calendar c=Calendar.getInstance();
                    new DatePickerDialog(this,(picker,y,m,d) -> field.setText(String.format(Locale.ROOT,"%04d-%02d-%02d",y,m+1,d)),
                            c.get(Calendar.YEAR),c.get(Calendar.MONTH),c.get(Calendar.DAY_OF_MONTH)).show();
                });
                if(f.kind.equals("time")) screen.button("Escolher hora",v -> {
                    Calendar c=Calendar.getInstance();
                    new TimePickerDialog(this,(picker,h,m) -> field.setText(String.format(Locale.ROOT,"%02d:%02d",h,m)),
                            c.get(Calendar.HOUR_OF_DAY),c.get(Calendar.MINUTE),true).show();
                });
            }
        }
        save=screen.button("Salvar",v -> submit());
    }
    private void dependent(String key) {
        if(key.equals("ministerio_id")) {
            for(ResourceSpec.Field f:spec.fields) if(f.lookup!=null && f.lookup.contains("{ministerio_id}")) {
                values.remove(f.key); labels.remove(f.key);
            }
        }
        if(key.startsWith("musica_id_")) {
            String pos=key.substring("musica_id_".length());
            values.remove("versao_id_"+pos); labels.remove("versao_id_"+pos);
        }
    }
    private void select(ResourceSpec.Field f) {
        String path=f.lookup;
        for(ResourceSpec.Field dep:spec.fields) {
            String placeholder="{"+dep.key+"}";
            if(path.contains(placeholder)) {
                String val=ManagementData.string(values,dep.key);
                if(!val.matches("[0-9]+")) { Toast.makeText(this,"Selecione primeiro "+dep.label+".",Toast.LENGTH_SHORT).show(); return; }
                path=path.replace(placeholder,val);
            }
        }
        Set<String> selected=new LinkedHashSet<>();
        JsonElement current=values.get(f.key);
        if(current!=null && current.isJsonArray()) {
            for(JsonElement e:current.getAsJsonArray()) if(e.isJsonPrimitive()) selected.add(e.getAsString());
        }
        // Scalar values are handled separately from arrays.
        if(current!=null && current.isJsonPrimitive()) selected.add(current.getAsString());
        Picker.show(this,path,f.kind.equals("multi"),selected,chosen -> {
            if(f.kind.equals("multi")) {
                JsonArray ids=new JsonArray(); List<String> names=new ArrayList<>();
                for(JsonObject o:chosen) { ids.add(o.get("id")); names.add(ManagementData.label(o)); }
                values.add(f.key,ids); labels.put(f.key,TextUtils.join(", ",names));
            } else if(!chosen.isEmpty()) {
                JsonObject o=chosen.get(0); values.add(f.key,o.get("id")); labels.put(f.key,ManagementData.label(o));
                dependent(f.key);
            }
            render();
        });
    }
    private void chooseAudio() {
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("audio/*").addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(i,AUDIO_REQUEST);
    }
    @Override protected void onActivityResult(int request,int result,@Nullable Intent data) {
        super.onActivityResult(request,result,data);
        if(request!=AUDIO_REQUEST || result!=RESULT_OK || data==null || data.getData()==null) return;
        Uri uri=data.getData(); String type=getContentResolver().getType(uri), name="audio";
        long size=-1;
        try(Cursor c=getContentResolver().query(uri,null,null,null,null)) {
            if(c!=null && c.moveToFirst()) {
                int n=c.getColumnIndex(OpenableColumns.DISPLAY_NAME), s=c.getColumnIndex(OpenableColumns.SIZE);
                if(n>=0) name=c.getString(n); if(s>=0 && !c.isNull(s)) size=c.getLong(s);
            }
        } catch(RuntimeException ignored) {}
        if(type==null || !type.startsWith("audio/") || size>MAX_AUDIO) {
            Toast.makeText(this,"Selecione áudio de até 50 MB.",Toast.LENGTH_SHORT).show(); return;
        }
        audio=uri; audioName=name; audioType=type; render();
    }
    private void submit() {
        JsonObject data=new JsonObject();
        for(ResourceSpec.Field f:spec.fields) {
            if(f.kind.equals("audio")) continue;
            JsonElement value=values.get(f.key);
            String text=ManagementData.string(values,f.key).trim();
            if(f.required && (value==null || value.isJsonNull() || (value.isJsonPrimitive() && text.isEmpty()))) { invalid(f.label); return; }
            if(f.kind.equals("date") && !text.isEmpty() && !AppRules.validIsoDate(text)) { invalid(f.label); return; }
            if(f.kind.equals("time") && !text.isEmpty() && !text.matches("([01][0-9]|2[0-3]):[0-5][0-9]")) { invalid(f.label); return; }
            if(f.key.equals("link_youtube") && !text.isEmpty() && !AppRules.safeWebUrl(text,true)) { invalid(f.label); return; }
            if(f.kind.equals("number") || f.kind.equals("money")) {
                if(text.isEmpty()) { data.add(f.key,JsonNull.INSTANCE); continue; }
                try {
                    BigDecimal n=new BigDecimal(text.replace(',','.'));
                    if(n.signum()<=0 || (f.kind.equals("number") && n.stripTrailingZeros().scale()>0)) throw new NumberFormatException();
                    if(f.key.equals("mes") && n.intValue()>12) throw new NumberFormatException();
                    data.addProperty(f.key,n);
                } catch(NumberFormatException e) { invalid(f.label); return; }
            } else if(f.kind.equals("lookup") || f.kind.equals("multi") || f.kind.equals("bool")) {
                data.add(f.key,value==null?JsonNull.INSTANCE:value);
            } else if(!text.isEmpty()) data.addProperty(f.key,text);
            else if(!f.kind.equals("password")) data.add(f.key,JsonNull.INSTANCE);
        }
        if(spec.key.equals("escalas")) {
            JsonArray repertoire=new JsonArray();
            for(int i=1;i<=4;i++) {
                JsonElement music=data.remove("musica_id_"+i), version=data.remove("versao_id_"+i), key=data.remove("tom_"+i);
                if(music!=null && !music.isJsonNull()) {
                    JsonObject row=new JsonObject(); row.add("musica_id",music); row.add("versao_id",version==null?JsonNull.INSTANCE:version);
                    row.add("tom",key==null?JsonNull.INSTANCE:key); row.addProperty("posicao",i); repertoire.add(row);
                } else if(version!=null && !version.isJsonNull()) { invalid("Música da posição "+i); return; }
            }
            data.add("escalas_musicas",repertoire);
        }
        if(id>0 && values.has("lock_version")) data.add("lock_version",values.get("lock_version"));
        JsonObject body=new JsonObject(); body.add(spec.wrapper,data);
        String path=spec.path+(id>0?"/"+id:"");
        save.setEnabled(false);
        Call<JsonElement> call;
        if(audio!=null && spec.key.equals("versoes")) {
            RequestBody json=RequestBody.create(MediaType.parse("application/json"),body.toString());
            final Uri selected=audio; final String mime=audioType;
            RequestBody stream=new RequestBody() {
                @Override public MediaType contentType() { return MediaType.parse(mime); }
                @Override public void writeTo(BufferedSink sink) throws IOException {
                    try(InputStream in=getContentResolver().openInputStream(selected)) {
                        if(in==null) throw new IOException("Arquivo indisponível");
                        byte[] buffer=new byte[8192]; int n; long total=0;
                        while((n=in.read(buffer))!=-1) { if((total+=n)>MAX_AUDIO) throw new IOException("Arquivo muito grande"); sink.write(buffer,0,n); }
                    }
                }
            };
            MultipartBody.Part part=MultipartBody.Part.createFormData("audio",audioName,stream);
            call=id>0?RetrofitInstance.api(this).updateUpload(path,json,part):RetrofitInstance.api(this).upload(path,json,part);
        } else call=id>0?RetrofitInstance.api(this).update(path,body):RetrofitInstance.api(this).create(path,body);
        call.enqueue(new Callback<JsonElement>() {
            public void onResponse(Call<JsonElement> c,Response<JsonElement> r) {
                save.setEnabled(true);
                if(r.isSuccessful()) { Toast.makeText(EditorActivity.this,"Salvo.",Toast.LENGTH_SHORT).show(); finish(); }
                else Toast.makeText(EditorActivity.this,r.code()==409?"Registro alterado. Reabra para revisar.":
                        r.code()==422?"Dados recusados. Confira os campos.":r.code()==403?"Acesso negado.":"Falha ao salvar.",Toast.LENGTH_LONG).show();
            }
            public void onFailure(Call<JsonElement> c,Throwable e) { save.setEnabled(true); Toast.makeText(EditorActivity.this,"Falha de conexão.",Toast.LENGTH_SHORT).show(); }
        });
    }
    private void invalid(String label) { Toast.makeText(this,"Confira o campo "+label+".",Toast.LENGTH_SHORT).show(); }
}
