package com.example.appml.bible;

import android.content.Context;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Reads the bundled ARC 1911 edition. No network access is required. */
public final class BibleRepository {
    private static final Gson GSON = new Gson();
    private static final Type CHAPTERS = new TypeToken<List<List<String>>>() {}.getType();
    private static BiblePlan cachedPlan;
    private final Context context;
    private String cachedBookId;
    private List<List<String>> cachedBook;

    public BibleRepository(Context context) { this.context = context.getApplicationContext(); }
    private Reader open(String path) throws IOException {
        return new InputStreamReader(context.getAssets().open(path), StandardCharsets.UTF_8);
    }
    public synchronized BiblePlan plan() throws IOException {
        synchronized (BibleRepository.class) {
            if (cachedPlan == null) {
                try (Reader reader = open("bible/plan.json")) {
                    BiblePlan plan = GSON.fromJson(reader, BiblePlan.class);
                    if (plan == null) throw new IOException("Plano vazio");
                    plan.validate();
                    if (plan.dayCount() != 365 || plan.books().size() != 66)
                        throw new IOException("Plano incompleto");
                    cachedPlan = plan;
                }
            }
            return cachedPlan;
        }
    }
    public synchronized List<String> verses(BiblePlan.Passage passage) throws IOException {
        BiblePlan.Book book = plan().book(passage.book());
        if (!book.id().equals(cachedBookId)) {
            try (Reader reader = open("bible/arc1911/" + book.id() + ".json")) {
                List<List<String>> chapters = GSON.fromJson(reader, CHAPTERS);
                if (chapters == null || chapters.size() != book.chapters())
                    throw new IOException("Livro incompleto");
                for (int i = 0; i < chapters.size(); i++) {
                    if (chapters.get(i) == null || chapters.get(i).size() != book.verseCount(i + 1))
                        throw new IOException("Capítulo incompleto");
                }
                cachedBook = chapters;
                cachedBookId = book.id();
            }
        }
        return cachedBook.get(passage.chapter() - 1).subList(passage.first() - 1, passage.last());
    }
}
