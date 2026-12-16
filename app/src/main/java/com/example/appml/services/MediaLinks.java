package com.example.appml.services;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;
import com.example.appml.core.AppRules;
import java.net.URI;

public final class MediaLinks {
    private MediaLinks() {}
    public static String audio(String value) {
        if (value == null || value.trim().isEmpty()) return null;
        try {
            URI base = URI.create(RetrofitInstance.BASE_URL);
            URI url = base.resolve(value.trim());
            if (url.getHost() == null || url.getUserInfo() != null) return null;
            if ("https".equalsIgnoreCase(url.getScheme())) return url.toString();
            // The existing server may use HTTP. Permit it only on the configured API origin.
            if ("http".equalsIgnoreCase(base.getScheme()) && "http".equalsIgnoreCase(url.getScheme())
                    && base.getHost().equalsIgnoreCase(url.getHost()) && base.getPort() == url.getPort())
                return url.toString();
        } catch (IllegalArgumentException ignored) {}
        return null;
    }
    public static void openYoutube(Context c, String link) {
        if (!AppRules.safeWebUrl(link, true)) {
            Toast.makeText(c, "Link do YouTube indisponível.", Toast.LENGTH_SHORT).show(); return;
        }
        try { c.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(link.trim()))); }
        catch (ActivityNotFoundException e) { Toast.makeText(c, "Nenhum navegador disponível.", Toast.LENGTH_SHORT).show(); }
    }
}
