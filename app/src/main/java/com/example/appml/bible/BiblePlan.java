package com.example.appml.bible;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Day numbers are 1-based. Passage indexes within a day are 0-based. */
public final class BiblePlan {
    private List<Book> books;
    private List<List<Passage>> days;
    private transient Map<String, Book> byId;

    public interface ReadState {
        boolean isRead(int day, int index);
    }

    public static final class Book {
        private String id;
        private String name;
        private int[] verses;
        public Book(String id, String name, int[] verses) {
            this.id = id;
            this.name = name;
            this.verses = verses.clone();
        }
        public String id() { return id; }
        public String name() { return name; }
        public int chapters() { return verses.length; }
        public int verseCount(int chapter) {
            if (chapter < 1 || chapter > verses.length) throw new IllegalArgumentException("Capítulo inválido");
            return verses[chapter - 1];
        }
    }

    public static final class Passage {
        private String book;
        private int chapter, first, last;
        public Passage(String book, int chapter, int first, int last) {
            this.book = book;
            this.chapter = chapter;
            this.first = first;
            this.last = last;
        }
        public String book() { return book; }
        public int chapter() { return chapter; }
        public int first() { return first; }
        public int last() { return last; }
    }

    public BiblePlan(List<Book> books, List<List<Passage>> days) {
        this.books = books;
        this.days = days;
        validate();
    }

    /** Also called after Gson deserialization. */
    public void validate() {
        if (books == null || books.isEmpty() || days == null || days.isEmpty())
            throw new IllegalStateException("Plano incompleto");
        Map<String, Book> index = new HashMap<>();
        for (Book book : books) {
            if (book == null || book.id == null || !book.id.matches("[A-Z0-9]+") ||
                    book.name == null || book.name.isEmpty() || book.verses == null ||
                    book.verses.length == 0 || index.put(book.id, book) != null)
                throw new IllegalStateException("Livro inválido");
            for (int count : book.verses)
                if (count < 1) throw new IllegalStateException("Versificação inválida");
        }
        for (List<Passage> day : days) {
            if (day == null || day.isEmpty()) throw new IllegalStateException("Dia vazio");
            for (Passage p : day) {
                Book book = p == null ? null : index.get(p.book);
                if (book == null || p.chapter < 1 || p.chapter > book.chapters() ||
                        p.first < 1 || p.last < p.first || p.last > book.verseCount(p.chapter))
                    throw new IllegalStateException("Passagem inválida");
            }
        }
        byId = index;
    }

    public int dayCount() { return days.size(); }
    public List<Book> books() { return Collections.unmodifiableList(books); }
    public Book book(String id) {
        Book book = byId.get(id);
        if (book == null) throw new IllegalArgumentException("Livro desconhecido");
        return book;
    }
    public List<Passage> day(int day) {
        if (day < 1 || day > dayCount()) throw new IllegalArgumentException("Dia inválido");
        return Collections.unmodifiableList(days.get(day - 1));
    }
    public String label(Passage p) {
        Book book = book(p.book);
        String base = book.name() + " " + p.chapter;
        if (p.first == 1 && p.last == book.verseCount(p.chapter)) return base;
        return base + ":" + p.first + (p.first == p.last ? "" : "–" + p.last);
    }
    public int firstUnread(int day, ReadState state) {
        List<Passage> passages = day(day);
        for (int i = 0; i < passages.size(); i++) if (!state.isRead(day, i)) return i;
        return -1;
    }
    public int readCount(int day, ReadState state) {
        int count = 0;
        for (int i = 0; i < day(day).size(); i++) if (state.isRead(day, i)) count++;
        return count;
    }
    public int completedDays(ReadState state) {
        int count = 0;
        for (int day = 1; day <= dayCount(); day++) if (firstUnread(day, state) < 0) count++;
        return count;
    }
    public int nextIncompleteDay(ReadState state) {
        for (int day = 1; day <= dayCount(); day++) if (firstUnread(day, state) >= 0) return day;
        return -1;
    }
    /** Calendar day in a 365-day cycle. February 29 is a free review day. */
    public static int calendarDay(int month, int day) {
        int[] lengths = {31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31};
        if (month == 2 && day == 29) return 0;
        if (month < 1 || month > 12 || day < 1 || day > lengths[month - 1])
            throw new IllegalArgumentException("Data inválida");
        int result = day;
        for (int i = 0; i < month - 1; i++) result += lengths[i];
        return result;
    }
    public static String progressKey(String userId, int day, int index) {
        if (userId == null || !userId.matches("0|[1-9][0-9]*") || day < 1 || index < 0)
            throw new IllegalArgumentException("Progresso inválido");
        return "mcheyne-1842-arc1911-v1:" + userId + ":" + day + ":" + index;
    }
}
