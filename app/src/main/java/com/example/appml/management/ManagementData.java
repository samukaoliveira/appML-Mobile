package com.example.appml.management;
import com.google.gson.*;
import java.util.*;

public final class ManagementData {
    private ManagementData() {}
    public static String string(JsonObject o,String key) {
        if (o==null || !o.has(key) || o.get(key).isJsonNull() || !o.get(key).isJsonPrimitive()) return "";
        return o.get(key).getAsString();
    }
    public static List<JsonObject> items(JsonElement body) {
        List<JsonObject> out=new ArrayList<>();
        if (body==null || body.isJsonNull()) return out;
        JsonElement array=body.isJsonArray()?body:body.isJsonObject()?body.getAsJsonObject().get("items"):null;
        if (array!=null && array.isJsonArray()) for(JsonElement e:array.getAsJsonArray()) if(e.isJsonObject()) out.add(e.getAsJsonObject());
        return out;
    }
    public static String label(JsonObject o) {
        for(String key:new String[]{"nome","titulo","descricao","email","id"}) {
            String value=string(o,key); if(!value.isEmpty()) return value;
        }
        return "Registro";
    }
    public static String cursor(JsonElement body) {
        if(body==null || !body.isJsonObject()) return null;
        String cursor=string(body.getAsJsonObject(),"next_cursor"); return cursor.isEmpty()?null:cursor;
    }
    public static boolean allowed(Collection<String> caps,String resource,String action) {
        return caps.contains(resource+"."+action) || caps.contains(resource+".manage");
    }
    public static ArrayList<String> capabilities(JsonObject user) {
        ArrayList<String> caps=new ArrayList<>();
        JsonElement e=user.get("capabilities");
        if(e!=null && e.isJsonArray()) for(JsonElement x:e.getAsJsonArray()) if(x.isJsonPrimitive()) caps.add(x.getAsString());
        return caps;
    }
}
