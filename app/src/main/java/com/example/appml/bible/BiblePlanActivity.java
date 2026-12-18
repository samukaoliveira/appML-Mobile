package com.example.appml.bible;

import android.content.Intent;
import android.os.Bundle;
import java.io.IOException;
import java.util.Calendar;

public final class BiblePlanActivity extends BiblePageActivity {
    private BiblePlan plan;
    private BibleProgressStore progress;
    private boolean displayed;
    private String notice;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        try {
            progress = new BibleProgressStore(this, getIntent().getBooleanExtra("guest", false));
            plan = new BibleRepository(this).plan();
            if (state != null) notice = state.getString("notice");
        } catch (IOException | RuntimeException e) {
            failure("Não foi possível abrir o plano. Volte e tente novamente.");
        }
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putString("notice", notice);
    }

    @Override protected void onResume() {
        super.onResume();
        if (plan == null || progress == null) return;
        if (!progress.belongsToCurrentUser(this)) { finish(); return; }
        render(displayed);
    }

    private void render(boolean keepScroll) {
        showPage("Leitura anual da Bíblia", BibleHtml.plan(plan, progress, notice), keepScroll);
        displayed = true;
    }

    private void open(int day) {
        if (day < 1 || day > plan.dayCount()) return;
        if (!progress.belongsToCurrentUser(this)) { finish(); return; }
        Intent intent = new Intent(this, BibleReaderActivity.class).putExtra("day", day)
                .putExtra("guest", getIntent().getBooleanExtra("guest", false));
        copyMenuTo(intent);
        startActivity(intent);
    }

    @Override protected void handlePageAction(String action, int value) {
        if (plan == null || progress == null) return;
        if (!progress.belongsToCurrentUser(this)) { finish(); return; }
        notice = null;
        switch (action) {
            case "day": case "jump": open(value); break;
            case "today":
                Calendar now = Calendar.getInstance();
                int day = BiblePlan.calendarDay(now.get(Calendar.MONTH) + 1, now.get(Calendar.DAY_OF_MONTH));
                if (day == 0) {
                    notice = "29 de fevereiro é um dia livre para revisão.";
                    render(false);
                } else open(day);
                break;
            case "resume": open(plan.nextIncompleteDay(progress)); break;
            case "plan": render(false); break;
            default: break;
        }
    }
}
