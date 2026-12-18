package com.example.appml.bible;

import org.junit.Test;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import static org.junit.Assert.*;

public class BiblePlanTest {
    private BiblePlan fixture() {
        BiblePlan.Book book = new BiblePlan.Book("GEN", "Gênesis", new int[]{3, 2});
        return new BiblePlan(Collections.singletonList(book), Arrays.asList(
                Arrays.asList(new BiblePlan.Passage("GEN", 1, 1, 3),
                        new BiblePlan.Passage("GEN", 2, 1, 2)),
                Collections.singletonList(new BiblePlan.Passage("GEN", 1, 2, 3))));
    }

    @Test public void progressIsPerDayAndPassage() {
        BiblePlan plan = fixture();
        Set<String> read = new HashSet<>();
        BiblePlan.ReadState state = (day, index) -> read.contains(day + ":" + index);
        assertEquals(1, plan.nextIncompleteDay(state));
        read.add("1:0");
        assertEquals(1, plan.readCount(1, state));
        assertEquals(1, plan.firstUnread(1, state));
        read.add("1:1");
        assertEquals(1, plan.completedDays(state));
        assertEquals(2, plan.nextIncompleteDay(state));
        read.add("2:0");
        assertEquals(-1, plan.nextIncompleteDay(state));
        assertEquals(2, plan.completedDays(state));
        assertEquals("mcheyne-1842-arc1911-v1:42:2:0", BiblePlan.progressKey("42", 2, 0));
        assertEquals("mcheyne-1842-arc1911-v1:0:2:0", BiblePlan.progressKey("0", 2, 0));
    }

    @Test public void labelsAndBounds() {
        BiblePlan plan = fixture();
        assertEquals("Gênesis 1", plan.label(plan.day(1).get(0)));
        assertEquals("Gênesis 1:2–3", plan.label(plan.day(2).get(0)));
        try { plan.day(0); fail("Invalid day accepted"); }
        catch (IllegalArgumentException expected) { }
        try {
            new BiblePlan(Collections.singletonList(new BiblePlan.Book("GEN", "Gênesis", new int[]{3})),
                    Collections.singletonList(Collections.singletonList(new BiblePlan.Passage("GEN", 1, 1, 4))));
            fail("Invalid verse accepted");
        } catch (IllegalStateException expected) { }
    }

    @Test public void calendarHandlesLeapDayWithoutMovingMarch() {
        assertEquals(1, BiblePlan.calendarDay(1, 1));
        assertEquals(59, BiblePlan.calendarDay(2, 28));
        assertEquals(0, BiblePlan.calendarDay(2, 29));
        assertEquals(60, BiblePlan.calendarDay(3, 1));
        assertEquals(365, BiblePlan.calendarDay(12, 31));
        try { BiblePlan.calendarDay(4, 31); fail("Invalid date accepted"); }
        catch (IllegalArgumentException expected) { }
    }
}
