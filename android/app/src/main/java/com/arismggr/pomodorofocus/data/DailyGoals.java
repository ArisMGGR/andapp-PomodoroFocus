package com.arismggr.pomodorofocus.data;

import android.content.Context;

import com.arismggr.pomodorofocus.util.Days;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * The overall daily goal of each day, and the bonus each day starts with: focus beyond the goal is
 * carried to the next day, and whatever that day doesn't need keeps rolling over.
 */
public final class DailyGoals {

    private final TreeMap<LocalDate, Integer> goals;
    private final Map<LocalDate, Long> bonuses = new HashMap<>();
    private final LocalDate today;

    /**
     * @param goals  goal in minutes by the day it was set; never empty. Bonuses are counted from the first day.
     * @param totals real focus time per day, in milliseconds
     */
    DailyGoals(TreeMap<LocalDate, Integer> goals, Map<LocalDate, Long> totals, LocalDate today) {
        this.goals = goals;
        this.today = today;
        long carry = 0;
        for (LocalDate day = goals.firstKey(); !day.isAfter(today); day = day.plusDays(1)) {
            bonuses.put(day, carry);
            long goalMs = minutesFor(day) * 60_000L;
            // A day without a goal has nothing to exceed or to fill, so the bonus passes through it.
            if (goalMs > 0) {
                carry = Math.max(0, carry + totals.getOrDefault(day, 0L) - goalMs);
            }
        }
    }

    /** Worked out from the saved sessions each time, so adding or deleting past ones corrects the bonus. */
    public static DailyGoals load(Context c) {
        LocalDate today = LocalDate.now();
        TreeMap<LocalDate, Integer> goals = Prefs.getGoalHistory(c);
        LocalDate first = goals.firstKey();
        Map<LocalDate, Long> totals = FocusDatabase.get(c).getDailyTotals(first, today);
        // Count the running session too: after midnight, its first part belongs to yesterday.
        long runStart = Prefs.getRunStart(c);
        if (runStart > 0) {
            long now = System.currentTimeMillis();
            LocalDate from = Days.dateOf(runStart);
            for (LocalDate day = from.isBefore(first) ? first : from; !day.isAfter(today); day = day.plusDays(1)) {
                totals.merge(day, Days.overlapWithDay(runStart, now, day), Long::sum);
            }
        }
        return new DailyGoals(goals, totals, today);
    }

    /** The goal that applied on the given day, in minutes; 0 means no goal. */
    public int minutesFor(LocalDate day) {
        Map.Entry<LocalDate, Integer> e = goals.floorEntry(day);
        return (e != null ? e : goals.firstEntry()).getValue();
    }

    /** Extra time carried into the given day, in milliseconds. 0 on future days and days without a goal. */
    public long bonusFor(LocalDate day) {
        return minutesFor(day) > 0 ? bonuses.getOrDefault(day, 0L) : 0;
    }

    /** Whether the day's focus time plus its bonus reaches the goal. */
    public boolean isReached(LocalDate day, long focusMs) {
        int goal = minutesFor(day);
        return goal > 0 && !day.isAfter(today) && focusMs + bonusFor(day) >= goal * 60_000L;
    }
}
