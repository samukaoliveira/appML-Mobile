package com.example.appml.web;

import android.content.Context;
import com.example.appml.BuildConfig;
import java.net.URI;

/** Only accepts HTTPS addresses with normal certificate validation. */
public final class WebEndpointStore {
    private WebEndpointStore() {}

    public static String normalize(String input) {
        if (input == null) return null;
        String text = input.trim();
        try {
            URI uri = new URI(text);
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null
                    || uri.getRawUserInfo() != null || uri.getRawQuery() != null
                    || uri.getRawFragment() != null) return null;
            String normalized = uri.normalize().toASCIIString();
            if (!normalized.endsWith("/")) normalized += "/";
            new WebOrigin(normalized);
            return normalized;
        } catch (Exception e) { return null; }
    }

    public static String get(Context context) {
        String saved = context.getApplicationContext().getSharedPreferences("web_endpoint", Context.MODE_PRIVATE)
                .getString("url", null);
        return normalize(saved != null ? saved : BuildConfig.WEB_BASE_URL);
    }

    public static boolean save(Context context, String input) {
        String url = normalize(input);
        if (url == null) return false;
        context.getApplicationContext().getSharedPreferences("web_endpoint", Context.MODE_PRIVATE)
                .edit().putString("url", url).apply();
        WebAccountStore.clear(context);
        return true;
    }
}
