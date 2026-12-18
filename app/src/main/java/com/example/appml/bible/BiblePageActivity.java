package com.example.appml.bible;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.ViewGroup;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.example.appml.BuildConfig;
import com.example.appml.web.WebShellActivity;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;

/** An offline, network-isolated WebView using the same Bootstrap as Rails. */
public abstract class BiblePageActivity extends AppCompatActivity {
    public static final String EXTRA_MENU = "bible_menu";
    public static final String EXTRA_MINISTRY = "bible_ministry";
    protected BibleMenu menu;
    private String ministry;
    private WebView web;
    private int pendingScroll = -1;
    private int restoredScroll = -1;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (state != null) restoredScroll = state.getInt("bible_scroll", -1);
        menu = new BibleMenu(getIntent().getStringArrayExtra(EXTRA_MENU));
        ministry = getIntent().getStringExtra(EXTRA_MINISTRY);
        if (ministry != null && ministry.length() > 250) ministry = null;
        getWindow().setStatusBarColor(0xff007bff);
        FrameLayout root = new FrameLayout(this);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        web = new WebView(this);
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(false);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        web.setWebViewClient(new Client());
        root.addView(web, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
    }

    protected final void showPage(String title, String content, boolean keepScroll) {
        if (web == null) return;
        pendingScroll = restoredScroll >= 0 ? restoredScroll : keepScroll ? web.getScrollY() : 0;
        restoredScroll = -1;
        String html = BibleHtml.page(title, content, menu, ministry, BuildConfig.VERSION_NAME);
        web.loadDataWithBaseURL(BibleHtml.ORIGIN + "/", html, "text/html", "UTF-8", null);
    }

    protected final void copyMenuTo(Intent intent) {
        intent.putExtra(EXTRA_MENU, menu.names());
        intent.putExtra(EXTRA_MINISTRY, ministry);
    }

    protected final void openWeb(String path) {
        if (!BibleMenu.isWebPath(path)) return;
        Intent intent = new Intent(this, WebShellActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        intent.putExtra(WebShellActivity.EXTRA_BIBLE_WEB_PATH, path);
        startActivity(intent);
    }

    protected final void failure(String message) {
        showPage("Leitura anual da Bíblia", "<div class=\"container my-4\"><div class=\"alert alert-danger\" role=\"alert\">"
                + BibleHtml.escape(message) + "</div>" + BibleHtml.link("home", 0, "Home", "btn btn-primary")
                + "</div>", false);
    }

    protected abstract void handlePageAction(String action, int value);

    private void action(String action, int value) {
        if ("home".equals(action)) { openWeb("home"); return; }
        if ("web".equals(action)) {
            BibleMenu.Item item = menu.item(value);
            if (item != null && item.path != null) openWeb(item.path);
            return;
        }
        if ("social".equals(action)) {
            String url = value == 0 ? "https://pt-br.facebook.com/IecIgrejaDoEvangelhoDeCristo/"
                    : value == 1 ? "https://www.instagram.com/ig_evangelhodecristo/" : null;
            if (url != null) {
                try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
                catch (ActivityNotFoundException e) {
                    Toast.makeText(this, "Nenhum aplicativo disponível para este link.", Toast.LENGTH_SHORT).show();
                }
            }
            return;
        }
        if ("bible".equals(action)) action = "plan";
        handlePageAction(action, value);
    }

    private static boolean local(Uri uri) {
        return "https".equalsIgnoreCase(uri.getScheme()) && "bible.appml.invalid".equalsIgnoreCase(uri.getHost())
                && uri.getPort() == -1 && uri.getUserInfo() == null;
    }

    private static WebResourceResponse denied() {
        return new WebResourceResponse("text/plain", StandardCharsets.UTF_8.name(), 403, "Forbidden",
                Collections.emptyMap(), new ByteArrayInputStream(new byte[0]));
    }

    private final class Client extends WebViewClient {
        @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            Uri uri = request.getUrl();
            if (!request.isForMainFrame() || !local(uri)) return true;
            String path = uri.getPath();
            if (path == null || !path.matches("/action/[a-z]+")) return true;
            try {
                String raw = uri.getQueryParameter("value");
                if (raw == null || !raw.matches("[0-9]{1,6}")) return true;
                action(path.substring("/action/".length()), Integer.parseInt(raw));
            } catch (IllegalArgumentException ignored) { }
            return true;
        }

        @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
            Uri uri = request.getUrl();
            if (!local(uri) || !"GET".equals(request.getMethod())) return denied();
            String path = uri.getPath();
            if (path == null || !path.startsWith("/assets/")) return denied();
            String file = path.substring("/assets/".length());
            String mime;
            switch (file) {
                case "bootstrap.min.css": case "app.css": mime = "text/css"; break;
                case "facebook.png": case "instagram.png": mime = "image/png"; break;
                default: return denied();
            }
            try {
                return new WebResourceResponse(mime, "text/css".equals(mime) ? "UTF-8" : null,
                        getAssets().open("bible-ui/" + file));
            } catch (IOException e) { return denied(); }
        }

        @Override public void onPageStarted(WebView view, String url, Bitmap favicon) { }

        @Override public void onPageFinished(WebView view, String url) {
            if (pendingScroll < 0) return;
            int position = pendingScroll;
            pendingScroll = -1;
            view.post(() -> view.scrollTo(0, position));
        }
    }

    @Override protected void onDestroy() {
        if (web != null) {
            if (web.getParent() instanceof ViewGroup) ((ViewGroup) web.getParent()).removeView(web);
            web.stopLoading();
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        if (web != null) state.putInt("bible_scroll", pendingScroll >= 0 ? pendingScroll : web.getScrollY());
    }
}
