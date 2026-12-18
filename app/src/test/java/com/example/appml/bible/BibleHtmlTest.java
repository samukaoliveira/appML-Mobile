package com.example.appml.bible;

import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;
import static org.junit.Assert.*;

public class BibleHtmlTest {
    private BiblePlan plan() {
        return new BiblePlan(Collections.singletonList(new BiblePlan.Book("GEN", "Gênesis", new int[]{3, 2})),
                Arrays.asList(Arrays.asList(new BiblePlan.Passage("GEN", 1, 1, 3),
                                new BiblePlan.Passage("GEN", 2, 1, 2)),
                        Collections.singletonList(new BiblePlan.Passage("GEN", 1, 2, 3))));
    }

    @Test public void pageUsesRailsChromeAndOfflineAssets() {
        BibleMenu menu = new BibleMenu(new String[]{"SCALES", "MINISTRIES", "BIBLE", "LOGOUT"});
        String page = BibleHtml.page("<title>", "<p>Texto</p>", menu, "Equipe <A>", "2.0.3");
        assertTrue(page.contains("app-header text-center"));
        assertTrue(page.contains("Ministério de Louvor - IEC"));
        assertTrue(page.contains("navbar navbar-expand-lg navbar-light bg-light"));
        assertTrue(page.contains("/assets/bootstrap.min.css"));
        assertTrue(page.contains("/assets/app.css"));
        assertTrue(page.contains("Igreja do Evangelho de Cristo"));
        assertTrue(page.contains("Equipe &lt;A&gt;"));
        assertTrue(page.contains("&lt;title&gt;"));
        assertTrue(page.contains("aria-current=\"page\""));
        assertTrue(page.contains("Ministérios"));
    }

    @Test public void planAndReaderShowProgressAndEscapeBibleText() {
        BiblePlan plan = plan();
        BiblePlan.ReadState progress = (day, index) -> day == 1 && index == 0;
        String list = BibleHtml.plan(plan, progress, "Aviso <livre>");
        assertTrue(list.contains("0 de 2 dias concluídos"));
        assertTrue(list.contains("Aviso &lt;livre&gt;"));
        assertTrue(list.contains("/action/jump"));
        assertTrue(list.contains("1/2"));
        assertTrue(list.contains("/action/day?value=2"));
        String reader = BibleHtml.reader(plan, progress, 1, 0, Arrays.asList("A & B", "<script>", "\"fim\""));
        assertTrue(reader.contains("A &amp; B"));
        assertTrue(reader.contains("&lt;script&gt;"));
        assertFalse(reader.contains("<script>"));
        assertTrue(reader.contains("Marcar como não lida"));
        assertTrue(reader.contains("Próxima passagem"));
        assertTrue(reader.contains("Passagem anterior</button>"));
        String failed = BibleHtml.reader(plan, progress, 1, 0, null);
        assertTrue(failed.contains("Falha ao carregar"));
        assertTrue(failed.contains("btn btn-success\" disabled"));
    }
}
