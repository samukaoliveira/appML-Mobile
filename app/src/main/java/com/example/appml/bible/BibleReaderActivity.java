package com.example.appml.bible;

import android.graphics.Typeface;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.StyleSpan;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import com.example.appml.BaseActivity;
import java.io.IOException;
import java.util.List;

public final class BibleReaderActivity extends BaseActivity {
    private BiblePlan plan;
    private BibleRepository repository;
    private BibleProgressStore progress;
    private int day, index;
    private LinearLayout root;
    private ScrollView scroll;

    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        repository = new BibleRepository(this);
        try {
            progress = new BibleProgressStore(this, getIntent().getBooleanExtra("guest", false));
            plan = repository.plan();
            day = state == null ? getIntent().getIntExtra("day", 1) : state.getInt("day", 1);
            List<BiblePlan.Passage> passages = plan.day(day);
            index = state == null ? Math.max(0, plan.firstUnread(day, progress)) : state.getInt("index", 0);
            if (index < 0 || index >= passages.size()) index = 0;
            render();
        } catch (IOException | RuntimeException e) {
            showFailure();
        }
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt("day", day);
        state.putInt("index", index);
    }

    @Override protected void onResume() {
        super.onResume();
        if (progress != null && !progress.belongsToCurrentUser(this)) finish();
    }

    private void showFailure() {
        TextView message = new TextView(this);
        message.setText("Não foi possível abrir esta passagem. Volte e tente novamente.");
        message.setPadding(dp(16), dp(24), dp(16), dp(16));
        setContentView(message);
    }

    private Button button(LinearLayout parent, String text, Runnable action) {
        Button b = new Button(this);
        b.setText(text);
        b.setOnClickListener(v -> action.run());
        parent.addView(b);
        return b;
    }

    private void render() {
        if (!progress.belongsToCurrentUser(this)) { finish(); return; }
        List<BiblePlan.Passage> passages = plan.day(day);
        BiblePlan.Passage passage = passages.get(index);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(8), dp(16), dp(8));
        setContentView(root);

        button(root, "Voltar ao plano", this::finish);
        TextView heading = new TextView(this);
        heading.setText("Dia " + day + " de " + plan.dayCount());
        heading.setTextSize(22);
        heading.setTypeface(null, Typeface.BOLD);
        root.addView(heading);
        TextView reference = new TextView(this);
        reference.setText(plan.label(passage) + " · passagem " + (index + 1) + "/" + passages.size());
        reference.setTextSize(17);
        root.addView(reference);
        button(root, "Escolher passagem", this::choosePassage);

        scroll = new ScrollView(this);
        TextView text = new TextView(this);
        text.setTextSize(19);
        text.setLineSpacing(dp(3), 1f);
        text.setTextIsSelectable(true);
        text.setPadding(0, dp(12), 0, dp(12));
        boolean loaded = false;
        try {
            List<String> verses = repository.verses(passage);
            SpannableStringBuilder content = new SpannableStringBuilder();
            for (int i = 0; i < verses.size(); i++) {
                int start = content.length();
                content.append(String.valueOf(passage.first() + i)).append("  ");
                content.setSpan(new StyleSpan(Typeface.BOLD), start, content.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                content.append(verses.get(i)).append("\n\n");
            }
            text.setText(content);
            loaded = true;
        } catch (IOException | RuntimeException e) {
            text.setText("Falha ao carregar a passagem.");
        }
        scroll.addView(text);
        root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        Button mark = button(root, progress.isRead(day, index) ? "Marcar como não lida" : "Marcar como lida", () -> {
            if (!progress.belongsToCurrentUser(this)) { finish(); return; }
            progress.setRead(day, index, !progress.isRead(day, index));
            render();
        });
        mark.setEnabled(loaded);
        LinearLayout passageNav = new LinearLayout(this);
        Button prev = button(passageNav, "Passagem anterior", () -> { index--; render(); });
        Button next = button(passageNav, "Próxima passagem", () -> { index++; render(); });
        equalWidth(prev); equalWidth(next);
        prev.setEnabled(index > 0);
        next.setEnabled(index + 1 < passages.size());
        root.addView(passageNav);
        LinearLayout dayNav = new LinearLayout(this);
        Button prevDay = button(dayNav, "Dia anterior", () -> { day--; selectFirstUnread(); });
        Button nextDay = button(dayNav, "Próximo dia", () -> { day++; selectFirstUnread(); });
        equalWidth(prevDay); equalWidth(nextDay);
        prevDay.setEnabled(day > 1);
        nextDay.setEnabled(day < plan.dayCount());
        root.addView(dayNav);
    }

    private void equalWidth(Button button) {
        button.setTextSize(13);
        button.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
    }

    private void selectFirstUnread() {
        index = Math.max(0, plan.firstUnread(day, progress));
        render();
    }

    private void choosePassage() {
        List<BiblePlan.Passage> passages = plan.day(day);
        String[] labels = new String[passages.size()];
        for (int i = 0; i < labels.length; i++)
            labels[i] = (progress.isRead(day, i) ? "✓ " : "") + plan.label(passages.get(i));
        new AlertDialog.Builder(this).setTitle("Passagens do dia")
                .setSingleChoiceItems(labels, index, (dialog, which) -> {
                    index = which; dialog.dismiss(); render();
                }).setNegativeButton("Cancelar", null).show();
    }
}
