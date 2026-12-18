package com.example.appml.bible;

import android.content.Context;
import android.content.SharedPreferences;
import com.example.appml.web.WebAccountStore;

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
    private static String serverPrefix() { return "web-v1:"; }
    public static String currentUserId(Context context) {
        return WebAccountStore.get(context);
    }
    public boolean belongsToCurrentUser(Context context) { return userId.equals(currentUserId(context)); }
    @Override public boolean isRead(int day, int index) {
        return preferences.getBoolean(serverPrefix + BiblePlan.progressKey(userId, day, index), false);
    }
    public void setRead(int day, int index, boolean read) {
        preferences.edit().putBoolean(serverPrefix + BiblePlan.progressKey(userId, day, index), read).apply();
    }
}
