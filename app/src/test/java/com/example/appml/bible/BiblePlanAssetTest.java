package com.example.appml.bible;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.File;
import java.io.Reader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class BiblePlanAssetTest {
    @Test public void bundledPlanAndEditionDeserialise() throws Exception {
        File assets = new File("src/main/assets/bible");
        if (!assets.isDirectory()) assets = new File("app/src/main/assets/bible");
        Gson gson = new Gson();
        BiblePlan plan;
        try (Reader reader = Files.newBufferedReader(new File(assets, "plan.json").toPath(), StandardCharsets.UTF_8)) {
            plan = gson.fromJson(reader, BiblePlan.class);
        }
        assertNotNull(plan);
        plan.validate();
        assertEquals(365, plan.dayCount());
        assertEquals(66, plan.books().size());
        assertEquals("Gênesis 1", plan.label(plan.day(1).get(0)));
        List<BiblePlan.Passage> last = plan.day(365);
        assertEquals("Salmos 150", plan.label(last.get(last.size() - 1)));

        Type chaptersType = new TypeToken<List<List<String>>>() {}.getType();
        try (Reader reader = Files.newBufferedReader(new File(assets, "arc1911/GEN.json").toPath(), StandardCharsets.UTF_8)) {
            List<List<String>> chapters = gson.fromJson(reader, chaptersType);
            assertEquals(50, chapters.size());
            assertEquals(31, chapters.get(0).size());
            assertFalse(chapters.get(0).get(0).isEmpty());
        }
    }
}
