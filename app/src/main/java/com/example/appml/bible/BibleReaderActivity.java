package com.example.appml.bible;

import android.os.Bundle;
import java.io.IOException;
import java.util.List;

public final class BibleReaderActivity extends BiblePageActivity {
    private BiblePlan plan;
    private BibleRepository repository;
    private BibleProgressStore progress;
    private int day, index;
    private boolean loaded;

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
            render(false);
        } catch (IOException | RuntimeException e) {
            failure("Não foi possível abrir esta passagem. Volte e tente novamente.");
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

    private void render(boolean keepScroll) {
        if (!progress.belongsToCurrentUser(this)) { finish(); return; }
        BiblePlan.Passage passage = plan.day(day).get(index);
        List<String> verses = null;
        try { verses = repository.verses(passage); }
        catch (IOException | RuntimeException ignored) { }
        loaded = verses != null;
        showPage("Dia " + day, BibleHtml.reader(plan, progress, day, index, verses), keepScroll);
    }

    @Override protected void handlePageAction(String action, int value) {
        if (plan == null || progress == null) return;
        if (!progress.belongsToCurrentUser(this)) { finish(); return; }
        switch (action) {
            case "plan": finish(); break;
            case "mark":
                if (loaded) {
                    progress.setRead(day, index, !progress.isRead(day, index));
                    render(true);
                }
                break;
            case "passage":
                if (value >= 0 && value < plan.day(day).size()) {
                    index = value;
                    render(false);
                }
                break;
            case "day":
                if (value >= 1 && value <= plan.dayCount()) {
                    day = value;
                    index = Math.max(0, plan.firstUnread(day, progress));
                    render(false);
                }
                break;
            default: break;
        }
    }
}
