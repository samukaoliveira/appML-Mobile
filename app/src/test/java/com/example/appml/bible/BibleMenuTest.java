package com.example.appml.bible;

import com.example.appml.web.WebOrigin;
import java.util.Arrays;
import org.junit.Test;
import static org.junit.Assert.*;

public class BibleMenuTest {
    @Test public void onlyKnownLinksFromTheRailsOriginAreRetained() {
        WebOrigin origin = new WebOrigin("https://example.test/");
        String[] names = BibleMenu.fromLinks(origin, Arrays.asList(
                "https://example.test/escalas", "https://other.test/ministerios",
                "https://example.test/musicas?search=a", "https://example.test/escalas",
                "appml-bible://open", "https://example.test/usuarios/sign_out",
                "https://example.test.evil.test/tipo_skills", "https://example.test/unknown"));
        assertArrayEquals(new String[]{"SCALES", "SONGS", "BIBLE", "LOGOUT"}, names);
        BibleMenu menu = new BibleMenu(names);
        assertNull(menu.item(BibleMenu.Item.MINISTRIES.ordinal()));
        assertEquals("escalas", menu.item(BibleMenu.Item.SCALES.ordinal()).path);
        assertNull(menu.item(-1));
        assertFalse(BibleMenu.isWebPath("https://other.test/"));
        assertFalse(BibleMenu.isWebPath("../admin"));
        assertTrue(BibleMenu.isWebPath("home"));
    }

    @Test public void offlineMenuHasBibleAndIgnoresInvalidOrDuplicateEntries() {
        BibleMenu menu = new BibleMenu(new String[]{"bad", null, "BIBLE", "BIBLE"});
        assertArrayEquals(new String[]{"BIBLE"}, menu.names());
        assertArrayEquals(new String[]{"BIBLE"}, new BibleMenu(null).names());
    }
}
