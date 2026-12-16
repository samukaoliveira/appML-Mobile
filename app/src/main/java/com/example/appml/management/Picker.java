package com.example.appml.management;

import android.app.Activity;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AlertDialog;
import com.example.appml.services.RetrofitInstance;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.*;
import retrofit2.*;

/** Loads authorized choices from the server and filters them locally. */
public final class Picker {
    public interface Selected { void choose(List<JsonObject> choices); }
    private Picker() {}
    public static void show(Activity a,String path,boolean multi,Set<String> selected,Selected listener) {
        List<JsonObject> items=new ArrayList<>(); Set<String> cursors=new HashSet<>();
        load(a,path,null,items,cursors,() -> dialog(a,items,multi,selected,listener));
    }
    private static void load(Activity a,String path,String cursor,List<JsonObject> items,Set<String> cursors,Runnable done) {
        RetrofitInstance.api(a).read(path,null,cursor).enqueue(new Callback<JsonElement>() {
            public void onResponse(Call<JsonElement> c,Response<JsonElement> r) {
                if(a.isFinishing()) return;
                if(!r.isSuccessful() || r.body()==null) { fail(a); return; }
                items.addAll(ManagementData.items(r.body()));
                String next=ManagementData.cursor(r.body());
                if(next==null) next=r.headers().get("X-Next-Cursor");
                if(next!=null && cursors.add(next) && items.size()<5000) load(a,path,next,items,cursors,done);
                else done.run();
            }
            public void onFailure(Call<JsonElement> c,Throwable e) { if(!a.isFinishing()) fail(a); }
        });
    }
    private static void fail(Activity a) { Toast.makeText(a,"Não foi possível carregar as opções.",Toast.LENGTH_SHORT).show(); }
    private static void dialog(Activity a,List<JsonObject> all,boolean multi,Set<String> selected,Selected listener) {
        LinearLayout box=new LinearLayout(a); box.setOrientation(LinearLayout.VERTICAL);
        EditText filter=new EditText(a); filter.setHint("Buscar"); box.addView(filter);
        ListView list=new ListView(a); box.addView(list);
        List<JsonObject> visible=new ArrayList<>(all); Set<String> chosen=new LinkedHashSet<>(selected);
        ArrayAdapter<String> adapter=new ArrayAdapter<>(a, multi?android.R.layout.simple_list_item_multiple_choice:
                android.R.layout.simple_list_item_single_choice);
        list.setChoiceMode(multi?ListView.CHOICE_MODE_MULTIPLE:ListView.CHOICE_MODE_SINGLE);
        list.setAdapter(adapter);
        Runnable refresh=() -> {
            list.clearChoices(); adapter.clear();
            for(int i=0;i<visible.size();i++) {
                JsonObject o=visible.get(i); adapter.add(ManagementData.label(o));
                list.setItemChecked(i,chosen.contains(ManagementData.string(o,"id")));
            }
        };
        refresh.run();
        AlertDialog dialog=new AlertDialog.Builder(a).setTitle("Selecionar").setView(box)
                .setNegativeButton("Cancelar",null).setPositiveButton("Confirmar",(d,w) -> {
                    List<JsonObject> result=new ArrayList<>();
                    for(JsonObject o:all) if(chosen.contains(ManagementData.string(o,"id"))) result.add(o);
                    listener.choose(result);
                }).create();
        list.setOnItemClickListener((p,v,i,id) -> {
            String key=ManagementData.string(visible.get(i),"id");
            if(!multi) chosen.clear();
            if(multi && chosen.contains(key) && !list.isItemChecked(i)) chosen.remove(key); else chosen.add(key);
            if(!multi) { listener.choose(Collections.singletonList(visible.get(i))); dialog.dismiss(); }
        });
        filter.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s,int st,int count,int after) {}
            public void onTextChanged(CharSequence s,int st,int before,int count) {
                visible.clear(); String q=s.toString().toLowerCase(Locale.ROOT);
                for(JsonObject o:all) if(ManagementData.label(o).toLowerCase(Locale.ROOT).contains(q)) visible.add(o);
                refresh.run();
            }
            public void afterTextChanged(Editable e) {}
        });
        dialog.show();
    }
}
