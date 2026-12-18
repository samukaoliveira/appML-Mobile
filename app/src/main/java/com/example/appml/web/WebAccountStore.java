package com.example.appml.web;

import android.content.Context;
import android.content.SharedPreferences;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;

/** Local reading progress is partitioned by Rails account and configured server. */
public final class WebAccountStore {
    private WebAccountStore() {}
    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences("web_account", Context.MODE_PRIVATE);
    }
    private static String hash(String value) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder out = new StringBuilder();
            for (byte b : bytes) out.append(String.format(Locale.ROOT, "%02x", b & 255));
            return out.toString();
        } catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
    private static String serverKey(Context context) {
        String url = WebEndpointStore.get(context);
        return url == null ? "" : new WebOrigin(url).key();
    }
    public static void save(Context context, String email) {
        if (email == null || email.length() > 254 || !email.contains("@")) return;
        String server = serverKey(context);
        if (server.isEmpty()) return;
        String identity = new BigInteger(hash(server + "\n" + email.trim().toLowerCase(Locale.ROOT)), 16)
                .add(BigInteger.ONE).toString();
        prefs(context).edit().putString("identity", identity).putString("server", server).apply();
    }
    public static String get(Context context) {
        SharedPreferences p = prefs(context);
        return serverKey(context).equals(p.getString("server", null)) ? p.getString("identity", null) : null;
    }
    public static void clear(Context context) { prefs(context).edit().clear().apply(); }
}
