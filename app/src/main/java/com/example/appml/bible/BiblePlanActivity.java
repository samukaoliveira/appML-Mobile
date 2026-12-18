package com.example.appml.bible;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import com.example.appml.BaseActivity;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Calendar;
import androidx.appcompat.app.AlertDialog;
import java.util.List;

public final class BiblePlanActivity extends BaseActivity {
    private BiblePlan plan;
    private BibleProgressStore progress;
    private ListView list;
    private TextView status;
    private ProgressBar bar;
    private final List<String> rows = new ArrayList<>();
    private ArrayAdapter<String> adapter;

    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        try {
            progress = new BibleProgressStore(this, getIntent().getBooleanExtra("guest", false));
            plan = new BibleRepository(this).plan();
        } catch (IOException | RuntimeException e) {
            showFailure();
            return;
        }
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(12), dp(16), dp(8));
        setContentView(root);
        Button back = new Button(this);
        back.setText("Voltar");
        back.setOnClickListener(v -> finish());
        root.addView(back);
        TextView title = new TextView(this);
        title.setText("Leitura anual da Bíblia");
        title.setTextSize(24);
        root.addView(title);
        TextView detail = new TextView(this);
        detail.setText("Plano M’Cheyne · Almeida Revista e Corrigida (1911)");
        root.addView(detail);
        status = new TextView(this);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        root.addView(status);
        bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(plan.dayCount());
        root.addView(bar);
        Button today = new Button(this);
        today.setText("Leitura de hoje");
        today.setOnClickListener(v -> {
            Calendar now = Calendar.getInstance();
            int day = BiblePlan.calendarDay(now.get(Calendar.MONTH) + 1, now.get(Calendar.DAY_OF_MONTH));
            if (day == 0) {
                new AlertDialog.Builder(this).setMessage("29 de fevereiro é um dia livre para revisão.")
                        .setPositiveButton("Continuar plano", (d, w) -> {
                            int next = plan.nextIncompleteDay(progress);
                            if (next > 0) open(next);
                        }).setNegativeButton("Fechar", null).show();
            } else open(day);
        });
        root.addView(today);
        Button resume = new Button(this);
        resume.setText("Continuar leitura");
        resume.setOnClickListener(v -> {
            int day = plan.nextIncompleteDay(progress);
            if (day > 0) open(day);
        });
        root.addView(resume);
        LinearLayout jump = new LinearLayout(this);
        jump.setGravity(Gravity.CENTER_VERTICAL);
        EditText number = new EditText(this);
        number.setHint("Dia (1–365)");
        number.setContentDescription("Número do dia da leitura");
        number.setInputType(InputType.TYPE_CLASS_NUMBER);
        jump.addView(number, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        Button go = new Button(this);
        go.setText("Ir ao dia");
        go.setOnClickListener(v -> {
            try {
                int day = Integer.parseInt(number.getText().toString());
                if (day < 1 || day > plan.dayCount()) throw new NumberFormatException();
                open(day);
            } catch (NumberFormatException e) {
                number.setError("Informe um dia entre 1 e " + plan.dayCount());
            }
        });
        jump.addView(go);
        root.addView(jump);
        list = new ListView(this);
        adapter = new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, rows) {
            @Override public View getView(int position, View convertView, ViewGroup parent) {
                TextView item = (TextView) super.getView(position, convertView, parent);
                item.setSingleLine(false);
                item.setPadding(dp(16), dp(10), dp(16), dp(10));
                return item;
            }
        };
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, id) -> open(position + 1));
        root.addView(list, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
    }

    private void showFailure() {
        TextView message = new TextView(this);
        message.setText("Não foi possível abrir o plano. Entre novamente e tente outra vez.");
        message.setPadding(dp(16), dp(24), dp(16), dp(16));
        message.setTextSize(18);
        message.setOnClickListener(v -> finish());
        setContentView(message);
    }

    private void open(int day) {
        if (!progress.belongsToCurrentUser(this)) { finish(); return; }
        startActivity(new Intent(this, BibleReaderActivity.class).putExtra("day", day).putExtra("guest", getIntent().getBooleanExtra("guest", false)));
    }

    @Override protected void onResume() {
        super.onResume();
        if (plan == null || progress == null || adapter == null) return;
        if (!progress.belongsToCurrentUser(this)) { finish(); return; }
        int complete = plan.completedDays(progress);
        status.setText(complete + " de " + plan.dayCount() + " dias concluídos");
        bar.setProgress(complete);
        rows.clear();
        for (int day = 1; day <= plan.dayCount(); day++) {
            List<BiblePlan.Passage> passages = plan.day(day);
            int count = plan.readCount(day, progress);
            StringBuilder row = new StringBuilder("Dia ").append(day).append(" · ")
                    .append(count).append("/").append(passages.size()).append(" passagens");
            for (BiblePlan.Passage passage : passages)
                row.append("\n").append(plan.label(passage));
            rows.add(row.toString());
        }
        adapter.notifyDataSetChanged();
    }
}
