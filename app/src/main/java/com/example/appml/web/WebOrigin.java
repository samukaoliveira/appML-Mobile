package com.example.appml.web;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

/** Matches the configured Rails origin and its application path. */
public final class WebOrigin {
    private final URI base;

    public WebOrigin(String url) {
        base = parse(url);
        if (!isHttp(base) || base.getHost() == null || base.getRawUserInfo() != null
                || base.getRawQuery() != null || base.getRawFragment() != null
                || !base.getPath().endsWith("/")) {
            throw new IllegalArgumentException("Endereço web inválido");
        }
    }

    private static URI parse(String value) {
        try { return new URI(value).normalize(); }
        catch (URISyntaxException | IllegalArgumentException | NullPointerException e) { return null; }
    }

    private static boolean isHttp(URI uri) {
        return uri != null && "https".equalsIgnoreCase(uri.getScheme());
    }

    private static int port(URI uri) {
        return uri.getPort() >= 0 ? uri.getPort() : "https".equalsIgnoreCase(uri.getScheme()) ? 443 : 80;
    }

    public boolean contains(String url) {
        URI target = parse(url);
        if (!isHttp(target) || target.getHost() == null || target.getRawUserInfo() != null) return false;
        String path = target.getPath();
        String prefix = base.getPath();
        return base.getScheme().equalsIgnoreCase(target.getScheme())
                && base.getHost().equalsIgnoreCase(target.getHost())
                && port(base) == port(target)
                && (path.startsWith(prefix) || path.equals(prefix.substring(0, prefix.length() - 1)));
    }

    public String url(String relative) { return base.resolve(relative).toString(); }
    public String key() {
        return base.getScheme().toLowerCase(Locale.ROOT) + "://" + base.getHost().toLowerCase(Locale.ROOT)
                + ":" + port(base) + base.getPath();
    }

    public boolean isPath(String url, String relative) {
        if (!contains(url)) return false;
        URI target = parse(url);
        String actual = target.getPath().replaceAll("/+$", "");
        String expected = base.resolve(relative).getPath().replaceAll("/+$", "");
        return actual.equals(expected);
    }
}
