package com.example.appml.bible;

import android.content.Context;
import android.content.SharedPreferences;
import com.example.appml.web.WebAccountStore;

/** Local progress is namespaced by the session subject. It grants no permissions. */
public final class BibleProgressStore implements BiblePlan.ReadState {
    private final SharedPreferences preferences;
    private final String userId;
    private final String serverPrefix;
    private final boolean guest;

    public BibleProgressStore(Context context) { this(context, false); }

    public BibleProgressStore(Context context, boolean guest) {
        this.guest = guest;
        userId = guest ? "0" : currentUserId(context);
        if (userId == null) throw new IllegalStateException("Entre novamente para acessar seu progresso.");
        serverPrefix = serverPrefix();
        preferences = context.getApplicationContext().getSharedPreferences("bible_progress", Context.MODE_PRIVATE);
    }
    private static String serverPrefix() { return "web-v1:"; }
    public static String currentUserId(Context context) {
        String account = WebAccountStore.get(context);
        return account == null ? "0" : account;
    }
    public boolean belongsToCurrentUser(Context context) { return guest || userId.equals(currentUserId(context)); }
    @Override public boolean isRead(int day, int index) {
        return preferences.getBoolean(serverPrefix + BiblePlan.progressKey(userId, day, index), false);
    }
    public void setRead(int day, int index, boolean read) {
        preferences.edit().putBoolean(serverPrefix + BiblePlan.progressKey(userId, day, index), read).apply();
    }
}
