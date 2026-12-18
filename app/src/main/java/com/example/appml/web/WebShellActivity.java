package com.example.appml.web;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.webkit.CookieManager;
import android.webkit.JsPromptResult;
import android.webkit.JsResult;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.example.appml.bible.BiblePlanActivity;
import com.example.appml.bible.BibleMenu;
import com.example.appml.bible.BiblePageActivity;
import com.example.appml.services.SessionStore;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONTokener;

/** Displays the Rails application using its own HTML, CSS, session and permissions. */
public final class WebShellActivity extends AppCompatActivity {
    public static final String EXTRA_BIBLE_WEB_PATH = "bible_web_path";
    private static final int FILE_REQUEST = 42;
    private WebOrigin origin;
    private WebView web, probe;
    private LinearLayout error;
    private ProgressBar progress;
    private ValueCallback<Uri[]> fileCallback;
    private String enhancement;
    private boolean loggedIn, verified, loggingOut, showingSetup;
    private int generation;
    private long lastTouch;

    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        String endpoint = WebEndpointStore.get(this);
        if (endpoint == null) { showSetup(); return; }
        origin = new WebOrigin(endpoint);
        // The old native client used a different session. Never poll it after switching accounts.
        if (SessionStore.get(this) != null) SessionStore.clear(this);
        getWindow().setStatusBarColor(0xff007bff);
        FrameLayout root = new FrameLayout(this);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            androidx.core.graphics.Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        web = new WebView(this);
        configure(web);
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, false);
        web.setOnTouchListener((v, event) -> { lastTouch = SystemClock.elapsedRealtime(); return false; });
        root.addView(web, new FrameLayout.LayoutParams(-1, -1));
        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        root.addView(progress, new FrameLayout.LayoutParams(-1, dp(3)));
        error = new LinearLayout(this);
        error.setOrientation(LinearLayout.VERTICAL);
        error.setGravity(android.view.Gravity.CENTER);
        error.setPadding(dp(24), dp(24), dp(24), dp(24));
        error.setBackgroundColor(Color.WHITE);
        TextView message = new TextView(this);
        message.setText("Não foi possível acessar o AppML. Verifique a conexão e tente novamente.");
        message.setTextSize(18);
        error.addView(message);
        Button retry = new Button(this);
        retry.setText("Tentar novamente");
        retry.setOnClickListener(v -> { error.setVisibility(View.GONE); web.loadUrl(origin.url("")); });
        error.addView(retry);
        Button configure = new Button(this);
        configure.setText("Alterar endereço do site");
        configure.setOnClickListener(v -> showSetup());
        error.addView(configure);
        Button bible = new Button(this);
        bible.setText("Leitura anual da Bíblia");
        bible.setOnClickListener(v -> startActivity(new Intent(this, BiblePlanActivity.class)));
        bible.setTag("offlineBible");
        error.addView(bible);
        error.setVisibility(View.GONE);
        root.addView(error, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
        enhancement = readEnhancement();
        web.setWebViewClient(new Client());
        web.setWebChromeClient(new Chrome());
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() {
                if (error.getVisibility() != View.VISIBLE && web.canGoBack()) web.goBack();
                else finish();
            }
        });
        if (state == null || web.restoreState(state) == null) web.loadUrl(origin.url(requestedPath(getIntent())));
    }

    private String requestedPath(Intent intent) {
        String path = intent == null ? null : intent.getStringExtra(EXTRA_BIBLE_WEB_PATH);
        return BibleMenu.isWebPath(path) ? path : "";
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (!showingSetup && web != null && origin != null) {
            if (error != null) error.setVisibility(View.GONE);
            web.loadUrl(origin.url(requestedPath(intent)));
        }
    }

    private void showSetup() {
        showingSetup = true;
        if (web != null) { web.stopLoading(); cancelProbe(); }
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(24), dp(32), dp(24), dp(24));
        TextView title = new TextView(this);
        title.setText("Conectar ao AppML");
        title.setTextSize(24);
        form.addView(title);
        TextView help = new TextView(this);
        help.setText("Informe o endereço HTTPS da versão web.");
        form.addView(help);
        android.widget.EditText url = new android.widget.EditText(this);
        url.setSingleLine(true);
        url.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        url.setHint("https://seu-dominio/");
        String current = WebEndpointStore.get(this);
        if (current != null) url.setText(current);
        form.addView(url);
        Button save = new Button(this);
        save.setText("Conectar");
        save.setOnClickListener(v -> {
            if (!WebEndpointStore.save(this, url.getText().toString())) {
                url.setError("Informe uma URL HTTPS válida."); return;
            }
            CookieManager.getInstance().removeAllCookies(ignored -> {
                Intent restart = new Intent(this, WebShellActivity.class);
                restart.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(restart);
            });
        });
        form.addView(save);
        Button bible = new Button(this);
        bible.setText("Leitura anual da Bíblia");
        bible.setOnClickListener(v -> startActivity(new Intent(this, BiblePlanActivity.class)));
        form.addView(bible);
        if (web != null) {
            Button cancel = new Button(this);
            cancel.setText("Cancelar");
            cancel.setOnClickListener(v -> {
                startActivity(new Intent(this, WebShellActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
            });
            form.addView(cancel);
        }
        setContentView(form);
    }

    private static void configure(WebView view) {
        WebSettings s = view.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(true);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setSupportMultipleWindows(false);
    }

    private String readEnhancement() {
        try (BufferedReader in = new BufferedReader(new InputStreamReader(
                getAssets().open("mobile-web.js"), StandardCharsets.UTF_8))) {
            StringBuilder script = new StringBuilder();
            String line;
            while ((line = in.readLine()) != null) script.append(line).append('\n');
            return script.toString().replace("__PROFILE_URL__", JSONObject.quote(origin.url("usuarios/edit")));
        } catch (Exception e) { throw new IllegalStateException("Interface indisponível", e); }
    }

    private void enhance() {
        if (web == null || !origin.contains(web.getUrl())) return;
        final int current = generation;
        web.evaluateJavascript(enhancement, value -> {
            if (current != generation || !origin.contains(web.getUrl())) return;
            if ("0".equals(value)) {
                loggedIn = false; verified = false;
                cancelProbe(); WebAccountStore.clear(this);
                if (loggingOut) { loggingOut = false; web.clearHistory(); }
            } else if ("1".equals(value)) {
                loggedIn = true;
                if (!verified && probe == null) probeAccount();
            }
        });
    }

    private void probeAccount() {
        if (!loggedIn || probe != null || isFinishing()) return;
        // The Rails edit form identifies the signed-in account through its session cookie.
        WebView candidate = new WebView(this);
        probe = candidate;
        configure(candidate);
        candidate.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest request) {
                return !origin.contains(request.getUrl().toString());
            }
            @Override public void onReceivedError(WebView v, WebResourceRequest request, WebResourceError e) {
                if (request.isForMainFrame()) finishProbe(v, null);
            }
            @Override public void onPageFinished(WebView v, String url) {
                if (probe != v) return;
                if (!origin.isPath(url, "usuarios/edit")) { finishProbe(v, null); return; }
                String script = "(function(){var p=document.querySelector('input[name=\"usuario[current_password]\"]');"
                        + "var e=p&&p.form&&p.form.querySelector('input[name=\"usuario[email]\"]');"
                        + "return e?e.value:null;})()";
                v.evaluateJavascript(script, result -> {
                    String email = null;
                    try {
                        Object parsed = new JSONTokener(result).nextValue();
                        if (parsed instanceof String) email = (String) parsed;
                    } catch (Exception ignored) {}
                    finishProbe(v, email);
                });
            }
        });
        candidate.loadUrl(origin.url("usuarios/edit"));
    }

    private void finishProbe(WebView candidate, String email) {
        if (probe != candidate) return;
        cancelProbe();
        if (loggedIn && email != null && email.contains("@")) {
            WebAccountStore.save(this, email);
            verified = WebAccountStore.get(this) != null;
        } else {
            verified = false;
            WebAccountStore.clear(this);
        }
    }

    private void cancelProbe() {
        if (probe == null) return;
        WebView old = probe; probe = null;
        old.stopLoading(); old.destroy();
    }

    private void beginLogout() {
        loggingOut = true; loggedIn = false; verified = false;
        cancelProbe(); WebAccountStore.clear(this);
    }

    private void openBible(WebView view) {
        final boolean guest = loggedIn && !verified;
        if (guest) Toast.makeText(this, "Leitura disponível no perfil de visitante.", Toast.LENGTH_SHORT).show();
        // Keep the menu and ministry text from the current Rails page. Routes are allowlisted.
        String script = "(function(){var n=document.querySelector('nav.navbar');if(!n)return null;"
                + "var a=Array.from(n.querySelectorAll('a')).map(function(x){return x.href;});"
                + "var p=n.querySelector('.container-fluid > div:not(.navbar-collapse) > p');"
                + "return {links:a,ministry:p?(p.textContent||'').trim().replace(/\\s+/g,' '):''};})()";
        view.evaluateJavascript(script, result -> {
            if (isFinishing() || isDestroyed() || !origin.contains(view.getUrl())) return;
            Intent intent = new Intent(this, BiblePlanActivity.class).putExtra("guest", guest);
            try {
                JSONObject snapshot = new JSONObject(result);
                JSONArray links = snapshot.optJSONArray("links");
                List<String> urls = new ArrayList<>();
                if (links != null) for (int i = 0; i < links.length(); i++) urls.add(links.optString(i));
                intent.putExtra(BiblePageActivity.EXTRA_MENU, BibleMenu.fromLinks(origin, urls));
                String ministry = snapshot.optString("ministry", "");
                if (ministry.length() <= 250) intent.putExtra(BiblePageActivity.EXTRA_MINISTRY, ministry);
            } catch (Exception ignored) { }
            startActivity(intent);
        });
    }

    private final class Client extends WebViewClient {
        @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            if (!request.isForMainFrame()) return false;
            String url = request.getUrl().toString();
            if ("appml-bible://open".equals(url)) {
                if (request.hasGesture() && origin.contains(view.getUrl())) {
                    openBible(view);
                }
                return true;
            }
            if (origin.contains(url)) {
                if (origin.isPath(url, "usuarios/sign_out")) beginLogout();
                return false;
            }
            if (request.hasGesture()) openExternal(request.getUrl());
            return true;
        }
        @Override public void onPageStarted(WebView view, String url, android.graphics.Bitmap icon) {
            generation++;
            if (origin.isPath(url, "usuarios/sign_out")) beginLogout();
            if (origin.isPath(url, "usuarios/edit")) { verified = false; cancelProbe(); }
            error.setVisibility(View.GONE);
        }
        @Override public void doUpdateVisitedHistory(WebView view, String url, boolean reload) {
            view.removeCallbacks(refresh);
            view.postDelayed(refresh, 350);
        }
        @Override public void onPageFinished(WebView view, String url) {
            CookieManager.getInstance().flush();
            enhance();
        }
        @Override public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError e) {
            if (request.isForMainFrame()) {
                if (loggingOut) {
                    CookieManager.getInstance().removeAllCookies(null);
                    loggingOut = false;
                }
                showError();
            }
        }
        @Override public void onReceivedHttpError(WebView view, WebResourceRequest request,
                                                   android.webkit.WebResourceResponse response) {
            if (request.isForMainFrame() && response.getStatusCode() >= 500) showError();
        }
    }

    private final Runnable refresh = () -> enhance();

    private void showError() {
        if (error == null) return;
        error.setVisibility(View.VISIBLE);
        progress.setVisibility(View.GONE);
    }

    private void openExternal(Uri uri) {
        String scheme = uri.getScheme();
        if (!"https".equalsIgnoreCase(scheme) && !"mailto".equalsIgnoreCase(scheme) && !"tel".equalsIgnoreCase(scheme)) return;
        try { startActivity(new Intent(Intent.ACTION_VIEW, uri)); }
        catch (android.content.ActivityNotFoundException e) {
            Toast.makeText(this, "Nenhum aplicativo disponível para este link.", Toast.LENGTH_SHORT).show();
        }
    }

    private final class Chrome extends WebChromeClient {
        @Override public void onProgressChanged(WebView view, int value) {
            progress.setProgress(value);
            progress.setVisibility(value >= 100 ? View.GONE : View.VISIBLE);
        }
        @Override public boolean onJsPrompt(WebView view, String url, String message, String value,
                                             JsPromptResult result) {
            if (!"appml-copy-v1".equals(message)) return super.onJsPrompt(view, url, message, value, result);
            if (origin.contains(url) && origin.contains(view.getUrl()) && loggedIn && value != null
                    && value.length() <= 4096 && SystemClock.elapsedRealtime() - lastTouch < 2000) {
                ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                clipboard.setPrimaryClip(ClipData.newPlainText("PIX", value));
                result.confirm("");
                Toast.makeText(WebShellActivity.this, "Código Pix copiado!", Toast.LENGTH_SHORT).show();
            } else result.cancel();
            return true;
        }
        @Override public boolean onJsAlert(WebView v, String url, String message, JsResult result) {
            if (!origin.contains(url)) { result.cancel(); return true; }
            new AlertDialog.Builder(WebShellActivity.this).setMessage(message)
                    .setPositiveButton(android.R.string.ok, (d,w) -> result.confirm())
                    .setOnCancelListener(d -> result.cancel()).show();
            return true;
        }
        @Override public boolean onJsConfirm(WebView v, String url, String message, JsResult result) {
            if (!origin.contains(url)) { result.cancel(); return true; }
            new AlertDialog.Builder(WebShellActivity.this).setMessage(message)
                    .setPositiveButton(android.R.string.ok, (d,w) -> result.confirm())
                    .setNegativeButton(android.R.string.cancel, (d,w) -> result.cancel())
                    .setOnCancelListener(d -> result.cancel()).show();
            return true;
        }
        @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> callback,
                                                    FileChooserParams params) {
            if (fileCallback != null) fileCallback.onReceiveValue(null);
            fileCallback = callback;
            try { startActivityForResult(params.createIntent(), FILE_REQUEST); }
            catch (Exception e) { fileCallback.onReceiveValue(null); fileCallback = null; }
            return true;
        }
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != FILE_REQUEST || fileCallback == null) return;
        Uri[] files = result == Activity.RESULT_OK ? WebChromeClient.FileChooserParams.parseResult(result, data) : null;
        if (files != null) for (Uri file : files) {
            if (file == null || !"content".equals(file.getScheme())) { files = null; break; }
        }
        fileCallback.onReceiveValue(files); fileCallback = null;
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        if (web != null) web.saveState(state);
    }

    @Override protected void onDestroy() {
        generation++;
        cancelProbe();
        if (fileCallback != null) { fileCallback.onReceiveValue(null); fileCallback = null; }
        if (web != null) {
            web.removeCallbacks(refresh);
            if (web.getParent() instanceof android.view.ViewGroup)
                ((android.view.ViewGroup) web.getParent()).removeView(web);
            web.stopLoading(); web.destroy(); web = null;
        }
        super.onDestroy();
    }
}
