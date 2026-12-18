package com.example.appml.bible;

import java.util.List;

/** Bootstrap markup shared by the offline plan and reader. */
public final class BibleHtml {
    static final String ORIGIN = "https://bible.appml.invalid";

    private BibleHtml() { }

    public static String escape(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    static String url(String action, int value) {
        return ORIGIN + "/action/" + action + "?value=" + value;
    }

    static String link(String action, int value, String label, String css) {
        return "<a class=\"" + css + "\" href=\"" + url(action, value) + "\">" + escape(label) + "</a>";
    }

    static String button(String action, int value, String label, String css, boolean enabled) {
        return enabled ? link(action, value, label, "btn " + css)
                : "<button type=\"button\" class=\"btn " + css + "\" disabled>" + escape(label) + "</button>";
    }

    private static String menuLinks(BibleMenu menu) {
        StringBuilder out = new StringBuilder("<ul class=\"navbar-nav\">");
        for (BibleMenu.Item item : menu.items()) {
            if (item == BibleMenu.Item.SWITCH) continue;
            out.append("<li class=\"nav-item\">");
            if (item == BibleMenu.Item.BIBLE)
                out.append("<a class=\"nav-link active\" aria-current=\"page\" href=\"")
                        .append(url("bible", 0)).append("\">").append(escape(item.label)).append("</a>");
            else out.append(link("web", item.ordinal(), item.label, "nav-link"));
            out.append("</li>");
        }
        return out.append("</ul>").toString();
    }

    private static String context(BibleMenu menu, String ministry) {
        StringBuilder out = new StringBuilder();
        if (ministry != null && !ministry.isEmpty()) {
            out.append("<div class=\"bible-ministry\"><p>").append(escape(ministry)).append("</p>");
            if (menu.item(BibleMenu.Item.SWITCH.ordinal()) != null)
                out.append(link("web", BibleMenu.Item.SWITCH.ordinal(), "Trocar", "nav-link"));
            out.append("</div>");
        }
        return out.toString();
    }

    static String page(String title, String content, BibleMenu menu, String ministry, String version) {
        String links = menuLinks(menu);
        String context = context(menu, ministry);
        return "<!doctype html><html lang=\"pt-BR\"><head><meta charset=\"utf-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">"
                + "<meta name=\"color-scheme\" content=\"light\"><title>" + escape(title) + "</title>"
                + "<link rel=\"stylesheet\" href=\"" + ORIGIN + "/assets/bootstrap.min.css\">"
                + "<link rel=\"stylesheet\" href=\"" + ORIGIN + "/assets/app.css\"></head><body>"
                + "<header class=\"app-header text-center\"><h1>Ministério de Louvor - IEC</h1></header>"
                + "<nav class=\"navbar navbar-expand-lg navbar-light bg-light\" aria-label=\"Navegação\">"
                + "<div class=\"container-fluid\">"
                + link("home", 0, "Home", "navbar-brand")
                + "<details class=\"bible-menu d-lg-none\"><summary class=\"navbar-toggler\" aria-label=\"Abrir navegação\">"
                + "<span class=\"navbar-toggler-icon\"></span></summary><div class=\"bible-menu-panel\">"
                + links + context + "</div></details>"
                + "<div class=\"collapse navbar-collapse d-none d-lg-flex\">" + links + "</div>"
                + "<div class=\"d-none d-lg-block\">" + context + "</div></div></nav>"
                + "<main>" + content + "</main>"
                + "<footer class=\"container-fluid bg-secondary\"><div class=\"row mt-3 shadow\">"
                + "<div class=\"justify-content-center mt-2\"><div class=\"text-center text-light mt-3\">"
                + "<a class=\"text-decoration-none me-2\" href=\"" + url("social", 0)
                + "\"><img src=\"" + ORIGIN + "/assets/facebook.png\" width=\"50\" height=\"50\" alt=\"Facebook\"></a>"
                + "<a class=\"text-decoration-none ms-2\" href=\"" + url("social", 1)
                + "\"><img src=\"" + ORIGIN + "/assets/instagram.png\" width=\"50\" height=\"50\" alt=\"Instagram\"></a>"
                + "</div><p class=\"text-center text-light mt-3\">Igreja do Evangelho de Cristo</p></div>"
                + "<div class=\"justify-content-center\"><p class=\"text-center text-light m-2 nome-dev\">"
                + "&reg; Desenvolvido por Samuel Oliveira</p><p class=\"text-center text-light m-2 nome-dev\">Versão "
                + escape(version) + "</p></div></div></footer></body></html>";
    }

    static String plan(BiblePlan plan, BiblePlan.ReadState progress, String notice) {
        int total = plan.dayCount(), completed = plan.completedDays(progress);
        StringBuilder out = new StringBuilder("<h1 class=\"text-center m-4\">Leitura anual da Bíblia</h1>")
                .append("<div class=\"container rounded shadow p-3 mb-4\">")
                .append("<h2 class=\"h4 text-center\">Plano M’Cheyne</h2>")
                .append("<p class=\"text-center text-muted\">Almeida Revista e Corrigida (1911)</p>");
        if (notice != null) out.append("<div class=\"alert alert-info\" role=\"status\">")
                .append(escape(notice)).append("</div>");
        out.append("<p class=\"mb-2\" role=\"status\">").append(completed).append(" de ")
                .append(total).append(" dias concluídos</p>")
                .append("<div class=\"progress mb-3\" role=\"progressbar\" aria-label=\"Dias concluídos\" aria-valuemin=\"0\" aria-valuemax=\"")
                .append(total).append("\" aria-valuenow=\"").append(completed)
                .append("\"><div class=\"progress-bar\" style=\"width:")
                .append(completed * 100 / total).append("%\"></div></div>")
                .append("<div class=\"d-flex flex-wrap gap-2 mb-3\">")
                .append(button("today", 0, "Leitura de hoje", "btn-primary", true))
                .append(button("resume", 0, "Continuar leitura", "btn-outline-primary", completed < total))
                .append("</div><form class=\"row g-2 align-items-end mb-4\" method=\"get\" action=\"")
                .append(ORIGIN).append("/action/jump\"><div class=\"col-8 col-sm-4\">")
                .append("<label for=\"day\" class=\"form-label\">Dia da leitura</label>")
                .append("<input class=\"form-control\" id=\"day\" name=\"value\" type=\"number\" inputmode=\"numeric\" min=\"1\" max=\"")
                .append(total).append("\" required placeholder=\"1–").append(total).append("\"></div>")
                .append("<div class=\"col-auto\"><button class=\"btn btn-primary\" type=\"submit\">Ir ao dia</button></div></form>")
                .append("<div class=\"table-responsive\"><table class=\"table table-striped table-hover align-middle\">")
                .append("<thead><tr><th scope=\"col\" class=\"bg-dark text-light\">Dia</th>")
                .append("<th scope=\"col\" class=\"bg-dark text-light\">Passagens</th>")
                .append("<th scope=\"col\" class=\"bg-dark text-light\">Progresso</th></tr></thead><tbody>");
        for (int day = 1; day <= total; day++) {
            List<BiblePlan.Passage> passages = plan.day(day);
            int count = plan.readCount(day, progress);
            out.append("<tr><th scope=\"row\">").append(link("day", day, "Dia " + day, "btn btn-sm btn-outline-primary"))
                    .append("</th><td>");
            for (BiblePlan.Passage passage : passages)
                out.append("<div>").append(escape(plan.label(passage))).append("</div>");
            out.append("</td><td><span class=\"badge ").append(count == passages.size() ? "text-bg-success" : "text-bg-secondary")
                    .append("\">").append(count).append("/").append(passages.size()).append("</span></td></tr>");
        }
        return out.append("</tbody></table></div></div>").toString();
    }

    static String reader(BiblePlan plan, BiblePlan.ReadState progress, int day, int index, List<String> verses) {
        List<BiblePlan.Passage> passages = plan.day(day);
        BiblePlan.Passage passage = passages.get(index);
        StringBuilder out = new StringBuilder("<h1 class=\"text-center m-4\">Dia ")
                .append(day).append(" de ").append(plan.dayCount()).append("</h1>")
                .append("<div class=\"container rounded shadow p-3 mb-4\">")
                .append(link("plan", 0, "Voltar ao plano", "btn btn-outline-secondary mb-3"))
                .append("<h2 class=\"h4\">").append(escape(plan.label(passage))).append("</h2>")
                .append("<p class=\"text-muted\">Passagem ").append(index + 1).append(" de ")
                .append(passages.size()).append(" · Almeida Revista e Corrigida (1911)</p>")
                .append("<form class=\"row g-2 align-items-end mb-3\" method=\"get\" action=\"")
                .append(ORIGIN).append("/action/passage\"><div class=\"col-8 col-sm-6\">")
                .append("<label class=\"form-label\" for=\"passage\">Passagem do dia</label>")
                .append("<select class=\"form-select\" id=\"passage\" name=\"value\">");
        for (int i = 0; i < passages.size(); i++)
            out.append("<option value=\"").append(i).append("\"").append(i == index ? " selected" : "")
                    .append(">").append(progress.isRead(day, i) ? "✓ " : "")
                    .append(escape(plan.label(passages.get(i)))).append("</option>");
        out.append("</select></div><div class=\"col-auto\"><button type=\"submit\" class=\"btn btn-primary\">Abrir</button></div></form>")
                .append("<article class=\"bible-text border rounded p-3 mb-3\" aria-label=\"Texto bíblico\">");
        if (verses == null) out.append("<p class=\"text-danger\" role=\"alert\">Falha ao carregar a passagem.</p>");
        else for (int i = 0; i < verses.size(); i++)
            out.append("<p><strong>").append(passage.first() + i).append("</strong> ")
                    .append(escape(verses.get(i))).append("</p>");
        out.append("</article><div class=\"d-flex flex-wrap gap-2 mb-3\">")
                .append(button("mark", 0, progress.isRead(day, index) ? "Marcar como não lida" : "Marcar como lida",
                        "btn-success", verses != null))
                .append("</div><div class=\"d-flex flex-wrap gap-2 mb-2\">")
                .append(button("passage", index - 1, "Passagem anterior", "btn-outline-primary", index > 0))
                .append(button("passage", index + 1, "Próxima passagem", "btn-outline-primary", index + 1 < passages.size()))
                .append("</div><div class=\"d-flex flex-wrap gap-2\">")
                .append(button("day", day - 1, "Dia anterior", "btn-outline-secondary", day > 1))
                .append(button("day", day + 1, "Próximo dia", "btn-outline-secondary", day < plan.dayCount()))
                .append("</div></div>");
        return out.toString();
    }
}
