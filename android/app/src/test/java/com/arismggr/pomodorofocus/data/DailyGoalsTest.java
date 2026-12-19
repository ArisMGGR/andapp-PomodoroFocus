package com.arismggr.pomodorofocus.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

import org.junit.Test;

public class DailyGoalsTest {

    private static final long HOUR = 3_600_000L;
    private static final LocalDate MON = LocalDate.of(2026, 12, 14);

    private final TreeMap<LocalDate, Integer> goals = new TreeMap<>(Map.of(MON, 240));
    private final Map<LocalDate, Long> totals = new HashMap<>();

    /** Focus hours for Monday, Tuesday... */
    private void focus(long... hours) {
        for (int i = 0; i < hours.length; i++) {
            totals.put(MON.plusDays(i), hours[i] * HOUR);
        }
    }

    private DailyGoals upTo(int day) {
        return new DailyGoals(goals, totals, MON.plusDays(day));
    }

    @Test
    public void extraTimeBecomesNextDaysBonus() {
        focus(5, 3);
        DailyGoals g = upTo(2);
        assertEquals(0, g.bonusFor(MON));
        assertEquals(HOUR, g.bonusFor(MON.plusDays(1)));
        assertTrue(g.isReached(MON.plusDays(1), 3 * HOUR));
        assertFalse(g.isReached(MON.plusDays(1), 3 * HOUR - 1));
        assertEquals(0, g.bonusFor(MON.plusDays(2)));
    }

    @Test
    public void missingTheGoalNeverGivesANegativeBonus() {
        focus(1, 5);
        assertEquals(0, upTo(2).bonusFor(MON.plusDays(1)));
        assertEquals(HOUR, upTo(2).bonusFor(MON.plusDays(2)));
    }

    @Test
    public void unusedBonusKeepsRollingOver() {
        focus(10);
        DailyGoals g = upTo(3);
        assertEquals(6 * HOUR, g.bonusFor(MON.plusDays(1)));
        assertTrue(g.isReached(MON.plusDays(1), 0));
        assertEquals(2 * HOUR, g.bonusFor(MON.plusDays(2)));
        assertFalse(g.isReached(MON.plusDays(2), 0));
        assertEquals(0, g.bonusFor(MON.plusDays(3)));
    }

    @Test
    public void changingTheGoalLeavesEarlierDaysAlone() {
        focus(4, 4);
        goals.put(MON.plusDays(1), 120);
        DailyGoals g = upTo(2);
        assertEquals(240, g.minutesFor(MON));
        assertEquals(0, g.bonusFor(MON.plusDays(1)));
        assertEquals(2 * HOUR, g.bonusFor(MON.plusDays(2)));
    }

    @Test
    public void historyBeforeTheFirstGoalIsIgnored() {
        totals.put(MON.minusDays(1), 10 * HOUR);
        assertEquals(0, upTo(1).bonusFor(MON));
        assertEquals(240, upTo(1).minutesFor(MON.minusDays(1)));
        assertTrue(upTo(1).isReached(MON.minusDays(1), 4 * HOUR));
    }

    @Test
    public void futureDaysHaveNoBonusAndAreNeverReached() {
        focus(20);
        DailyGoals g = upTo(0);
        assertEquals(0, g.bonusFor(MON.plusDays(1)));
        assertFalse(g.isReached(MON.plusDays(1), 5 * HOUR));
    }

    @Test
    public void bonusPassesThroughDaysWithoutAGoal() {
        focus(5, 3);
        goals.put(MON.plusDays(1), 0);
        goals.put(MON.plusDays(2), 240);
        DailyGoals g = upTo(2);
        assertEquals(0, g.bonusFor(MON.plusDays(1)));
        assertFalse(g.isReached(MON.plusDays(1), 3 * HOUR));
        assertEquals(HOUR, g.bonusFor(MON.plusDays(2)));
    }

    @Test
    public void goalHistorySurvivesSaving() {
        goals.put(MON.plusDays(3), 90);
        assertEquals(goals, Prefs.parseGoals(Prefs.formatGoals(goals)));
        assertTrue(Prefs.parseGoals("").isEmpty());
    }

    @Test
    public void goalSetOnALaterDateAppliesFromToday() {
        // The phone's date can move back, e.g. when flying west.
        goals.put(MON.plusDays(2), 120);
        assertTrue(Prefs.moveLaterGoalsToToday(goals, MON.plusDays(1)));
        assertEquals(Map.of(MON, 240, MON.plusDays(1), 120), goals);
        assertFalse(Prefs.moveLaterGoalsToToday(goals, MON.plusDays(1)));
    }
}
