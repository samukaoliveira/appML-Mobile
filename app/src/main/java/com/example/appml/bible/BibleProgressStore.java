package com.example.appml.bible;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;
import com.example.appml.services.SessionStore;
import com.example.appml.BuildConfig;
import org.json.JSONObject;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;

/** Local progress is namespaced by the session subject. It grants no permissions. */
public final class BibleProgressStore implements BiblePlan.ReadState {
    private final SharedPreferences preferences;
    private final String userId;
    private final String serverPrefix;

    public BibleProgressStore(Context context) {
        userId = currentUserId(context);
        if (userId == null) throw new IllegalStateException("Entre novamente para acessar seu progresso.");
        serverPrefix = serverPrefix();
        preferences = context.getApplicationContext().getSharedPreferences("bible_progress", Context.MODE_PRIVATE);
    }
    private static String serverPrefix() {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(BuildConfig.API_BASE_URL.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder();
            for (byte b : hash) result.append(String.format(Locale.ROOT, "%02x", b & 255));
            return result.append(':').toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponível", e);
        }
    }
    public static String currentUserId(Context context) {
        String token = SessionStore.get(context);
        if (token == null || token.length() > 8192) return null;
        try {
            String[] parts = token.split("\\.", -1);
            if (parts.length != 3) return null;
            byte[] bytes = Base64.decode(parts[1], Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
            JSONObject claims = new JSONObject(new String(bytes, StandardCharsets.UTF_8));
            String id = claims.optString("sub", "");
            return "appml-mobile".equals(claims.optString("iss")) && id.matches("[1-9][0-9]*") ? id : null;
        } catch (Exception e) {
            return null;
        }
    }
    public boolean belongsToCurrentUser(Context context) { return userId.equals(currentUserId(context)); }
    @Override public boolean isRead(int day, int index) {
        return preferences.getBoolean(serverPrefix + BiblePlan.progressKey(userId, day, index), false);
    }
    public void setRead(int day, int index, boolean read) {
        preferences.edit().putBoolean(serverPrefix + BiblePlan.progressKey(userId, day, index), read).apply();
    }
}
