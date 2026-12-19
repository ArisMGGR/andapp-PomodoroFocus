package com.arismggr.pomodorofocus.data;

import android.content.Context;
import android.content.SharedPreferences;

import java.time.LocalDate;
import java.util.Map;
import java.util.TreeMap;

/** Small settings and the running-timer state, kept in SharedPreferences so they survive the app being closed. */
public final class Prefs {

    private static final String FILE = "pomodoro_focus";
    /**
     * State that belongs to this installation lives in its own file, which is excluded from backup
     * (res/xml/backup_rules.xml, data_extraction_rules.xml): restoring it would revive a timer that
     * has been "running" since the backup, and skip asking for the notification permission.
     */
    private static final String RUN_FILE = "pomodoro_run";
    private static final String KEY_TOTAL_TARGET = "total_target_min";
    private static final String KEY_GOAL_HISTORY = "goal_history";
    private static final String KEY_RUN_START = "run_start_ms";
    private static final String KEY_RUN_CATEGORY = "run_category_id";
    private static final String KEY_ASKED_NOTIFICATIONS = "asked_notifications";

    public static final int DEFAULT_TOTAL_TARGET_MIN = 240;

    private Prefs() {
    }

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    private static SharedPreferences run(Context c) {
        return c.getApplicationContext().getSharedPreferences(RUN_FILE, Context.MODE_PRIVATE);
    }

    public static int getTotalTargetMinutes(Context c) {
        return sp(c).getInt(KEY_TOTAL_TARGET, DEFAULT_TOTAL_TARGET_MIN);
    }

    public static void setTotalTargetMinutes(Context c, int minutes) {
        TreeMap<LocalDate, Integer> goals = getGoalHistory(c);
        LocalDate today = LocalDate.now();
        goals.put(today, minutes);
        sp(c).edit().putInt(KEY_TOTAL_TARGET, minutes).putString(KEY_GOAL_HISTORY, formatGoals(goals)).apply();
    }

    /**
     * The daily goal in minutes, by the day it was set; each applies until the next one. Never empty:
     * the first call records the current goal as of today, which is also where bonuses start counting.
     */
    static TreeMap<LocalDate, Integer> getGoalHistory(Context c) {
        TreeMap<LocalDate, Integer> goals = parseGoals(sp(c).getString(KEY_GOAL_HISTORY, ""));
        if (goals.isEmpty()) {
            goals.put(LocalDate.now(), getTotalTargetMinutes(c));
            sp(c).edit().putString(KEY_GOAL_HISTORY, formatGoals(goals)).apply();
        } else if (moveLaterGoalsToToday(goals, LocalDate.now())) {
            sp(c).edit().putString(KEY_GOAL_HISTORY, formatGoals(goals)).apply();
        }
        return goals;
    }

    /**
     * Days after today only exist if the phone's date moved back, e.g. by flying west. The goal set
     * last is the current one, so it applies from today.
     *
     * @return whether anything changed
     */
    static boolean moveLaterGoalsToToday(TreeMap<LocalDate, Integer> goals, LocalDate today) {
        Map<LocalDate, Integer> later = goals.tailMap(today, false);
        if (later.isEmpty()) {
            return false;
        }
        int current = goals.lastEntry().getValue();
        later.clear();
        goals.put(today, current);
        return true;
    }

    /** "2026-12-18=240,2026-12-20=120" */
    static String formatGoals(Map<LocalDate, Integer> goals) {
        StringBuilder out = new StringBuilder();
        for (Map.Entry<LocalDate, Integer> e : goals.entrySet()) {
            out.append(out.length() > 0 ? "," : "").append(e.getKey()).append('=').append(e.getValue());
        }
        return out.toString();
    }

    static TreeMap<LocalDate, Integer> parseGoals(String saved) {
        TreeMap<LocalDate, Integer> goals = new TreeMap<>();
        if (!saved.isEmpty()) {
            for (String entry : saved.split(",")) {
                String[] parts = entry.split("=");
                goals.put(LocalDate.parse(parts[0]), Integer.parseInt(parts[1]));
            }
        }
        return goals;
    }

    /** Start time of the running timer, or 0 if no timer is running. */
    public static long getRunStart(Context c) {
        return run(c).getLong(KEY_RUN_START, 0);
    }

    public static long getRunCategory(Context c) {
        return run(c).getLong(KEY_RUN_CATEGORY, -1);
    }

    /** Written synchronously: losing a running session's start time would lose the session. */
    public static void setRunning(Context c, long startMs, long categoryId) {
        run(c).edit().putLong(KEY_RUN_START, startMs).putLong(KEY_RUN_CATEGORY, categoryId).commit();
    }

    public static void clearRunning(Context c) {
        run(c).edit().remove(KEY_RUN_START).remove(KEY_RUN_CATEGORY).commit();
    }

    public static boolean askedNotifications(Context c) {
        return run(c).getBoolean(KEY_ASKED_NOTIFICATIONS, false);
    }

    public static void setAskedNotifications(Context c) {
        run(c).edit().putBoolean(KEY_ASKED_NOTIFICATIONS, true).apply();
    }
}
