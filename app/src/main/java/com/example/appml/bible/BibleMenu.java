package com.example.appml.bible;

import com.example.appml.web.WebOrigin;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Routes shown by the Rails navigation, in the order returned by the page. */
public final class BibleMenu {
    public enum Item {
        SCALES("escalas", "Escalas"), SONGS("musicas", "Músicas"),
        MEMBERS("membros", "Membros"), MINISTRIES("ministerios", "Ministérios"),
        ROLES("tipo_skills", "Funções"), FEES("mensalidades", "Mensalidades"),
        REPORTS("relatorios", "Relatórios"), PROFILE("usuarios/edit", "Meu perfil"),
        LOGIN("usuarios/sign_in", "Login"), LOGOUT("usuarios/sign_out", "Logout"),
        SWITCH("ministerios_escolhe", "Trocar"), BIBLE(null, "Leitura anual da Bíblia");

        public final String path;
        public final String label;
        Item(String path, String label) { this.path = path; this.label = label; }
    }

    private final List<Item> items = new ArrayList<>();

    public BibleMenu(String[] names) {
        Set<Item> unique = new LinkedHashSet<>();
        if (names != null) {
            for (String name : names) {
                try { unique.add(Item.valueOf(name)); }
                catch (IllegalArgumentException | NullPointerException ignored) { }
            }
        }
        unique.add(Item.BIBLE);
        items.addAll(unique);
    }

    public static String[] fromLinks(WebOrigin origin, List<String> links) {
        Set<String> names = new LinkedHashSet<>();
        for (String link : links) {
            if ("appml-bible://open".equals(link)) {
                names.add(Item.BIBLE.name());
                continue;
            }
            for (Item item : Item.values()) {
                if (item.path != null && origin.isPath(link, item.path)) {
                    names.add(item.name());
                    break;
                }
            }
        }
        return names.toArray(new String[0]);
    }

    public String[] names() {
        String[] names = new String[items.size()];
        for (int i = 0; i < items.size(); i++) names[i] = items.get(i).name();
        return names;
    }

    public List<Item> items() { return new ArrayList<>(items); }

    public Item item(int ordinal) {
        if (ordinal < 0 || ordinal >= Item.values().length) return null;
        Item item = Item.values()[ordinal];
        return items.contains(item) ? item : null;
    }

    /** Restrict WebView navigation to known Rails routes. */
    public static boolean isWebPath(String path) {
        if ("home".equals(path)) return true;
        for (Item item : Item.values())
            if (item.path != null && item.path.equals(path)) return true;
        return false;
    }
}
