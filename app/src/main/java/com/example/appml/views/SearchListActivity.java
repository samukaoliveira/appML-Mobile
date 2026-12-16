package com.example.appml.views;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.appml.BaseActivity;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Search with cancellation, local compatibility filtering and cursor pagination. */
public abstract class SearchListActivity<T> extends BaseActivity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable scheduled;
    private Call<List<T>> active;
    private final List<T> items = new ArrayList<>();
    private final Set<String> cursors = new HashSet<>();
    private RecyclerView list;
    private ProgressBar progress;
    private TextView message;
    private Button retry;
    private LinearLayout actions;
    private EditText search;
    protected abstract String title();
    protected abstract Call<List<T>> request(String query, String cursor);
    protected abstract String searchable(T item);
    protected abstract RecyclerView.Adapter<?> adapter(List<T> items);
    protected void addActions(LinearLayout actions) {}
    protected int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(12), dp(12), dp(12), dp(8));
        Button back = new Button(this);
        back.setText("Voltar · " + title()); back.setOnClickListener(v -> finish()); root.addView(back);
        actions = new LinearLayout(this); root.addView(actions); addActions(actions);
        search = new EditText(this);
        search.setSingleLine(true); search.setHint("Buscar"); search.setContentDescription("Buscar em " + title());
        root.addView(search);
        progress = new ProgressBar(this); root.addView(progress);
        message = new TextView(this); message.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE); root.addView(message);
        retry = new Button(this); retry.setText("Tentar novamente"); retry.setOnClickListener(v -> load()); root.addView(retry);
        list = new RecyclerView(this); list.setLayoutManager(new LinearLayoutManager(this));
        root.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (scheduled != null) handler.removeCallbacks(scheduled);
                if (active != null) active.cancel();
                scheduled = () -> load();
                handler.postDelayed(scheduled, 350);
            }
            public void afterTextChanged(Editable e) {}
        });
        load();
    }
    protected void load() {
        if (active != null) active.cancel();
        items.clear(); cursors.clear();
        progress.setVisibility(View.VISIBLE); retry.setVisibility(View.GONE); message.setText("");
        list.setAdapter(null);
        fetch(search.getText().toString().trim(), null);
    }
    private void fetch(String query, String cursor) {
        Call<List<T>> call = request(query.isEmpty() ? null : query, cursor);
        active = call;
        call.enqueue(new Callback<List<T>>() {
            public void onResponse(Call<List<T>> c, Response<List<T>> r) {
                if (c != active || c.isCanceled()) return;
                if (!r.isSuccessful() || r.body() == null) { failed(r.code() == 403 ? "Acesso negado." : "Falha ao carregar dados."); return; }
                for (T item : r.body()) if (item != null && normalize(searchable(item)).contains(normalize(query))) items.add(item);
                String next = r.headers().get("X-Next-Cursor");
                if (next != null && !next.isEmpty() && cursors.add(next)) { fetch(query, next); return; }
                progress.setVisibility(View.GONE);
                message.setText(items.isEmpty() ? "Nenhum resultado encontrado." : "");
                list.setAdapter(adapter(new ArrayList<>(items)));
            }
            public void onFailure(Call<List<T>> c, Throwable error) {
                if (c == active && !c.isCanceled()) failed("Falha de conexão.");
            }
        });
    }
    private void failed(String text) {
        progress.setVisibility(View.GONE); message.setText(text); retry.setVisibility(View.VISIBLE);
    }
    private static String normalize(String s) {
        if (s == null) return "";
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }
    @Override protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (active != null) active.cancel();
        super.onDestroy();
    }
}
