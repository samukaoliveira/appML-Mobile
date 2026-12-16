package com.example.appml.services;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.concurrent.CopyOnWriteArraySet;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** Session data stays in the Android Keystore-backed encrypted preferences. */
public final class SessionStore {
    private static final String PREFS = "session_secure", ALIAS = "appml_session_v1";
    private static final CopyOnWriteArraySet<Runnable> listeners = new CopyOnWriteArraySet<>();
    private SessionStore() {}
    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
    private static SecretKey key() throws Exception {
        KeyStore store = KeyStore.getInstance("AndroidKeyStore"); store.load(null);
        if (store.containsAlias(ALIAS)) return (SecretKey) store.getKey(ALIAS, null);
        KeyGenerator gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        gen.init(new KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
        return gen.generateKey();
    }
    public static synchronized boolean save(Context c, String token) {
        if (token == null || token.trim().isEmpty()) return false;
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key());
            String iv = Base64.encodeToString(cipher.getIV(), Base64.NO_WRAP);
            String encrypted = Base64.encodeToString(cipher.doFinal(token.getBytes(StandardCharsets.UTF_8)), Base64.NO_WRAP);
            boolean ok = prefs(c).edit().putString("iv", iv).putString("token", encrypted).commit();
            if (ok) c.getSharedPreferences("AppPrefs", Context.MODE_PRIVATE).edit().remove("auth_token").apply();
            return ok;
        } catch (Exception e) { return false; }
    }
    public static synchronized String get(Context c) {
        String encrypted = prefs(c).getString("token", null), iv = prefs(c).getString("iv", null);
        if (encrypted == null || iv == null) {
            String legacy = c.getSharedPreferences("AppPrefs", Context.MODE_PRIVATE).getString("auth_token", null);
            return legacy != null && save(c, legacy) ? legacy : null;
        }
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP)));
            return new String(cipher.doFinal(Base64.decode(encrypted, Base64.NO_WRAP)), StandardCharsets.UTF_8);
        } catch (Exception e) { clear(c); return null; }
    }
    public static synchronized void clear(Context c) {
        prefs(c).edit().clear().commit();
        c.getSharedPreferences("AppPrefs", Context.MODE_PRIVATE).edit().clear().apply();
        com.example.appml.worker.WorkScheduler.cancel(c);
        c.stopService(new android.content.Intent(c, MusicService.class));
    }
    public static synchronized void invalidate(Context c, String expected) {
        if (expected == null || !expected.equals(get(c))) return;
        clear(c);
        new Handler(Looper.getMainLooper()).post(() -> {
            for (Runnable listener : listeners) listener.run();
        });
    }
    public static void listen(Runnable r) { listeners.add(r); }
    public static void unlisten(Runnable r) { listeners.remove(r); }
}
