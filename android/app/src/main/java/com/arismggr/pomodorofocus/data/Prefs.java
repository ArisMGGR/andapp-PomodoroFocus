package com.arismggr.pomodorofocus.data;

import android.content.Context;
import android.content.SharedPreferences;

/** Small settings and the running-timer state, kept in SharedPreferences so they survive the app being closed. */
public final class Prefs {

    private static final String FILE = "pomodoro_focus";
    /**
     * The running-timer state lives in its own file, which is excluded from backup
     * (res/xml/backup_rules.xml, data_extraction_rules.xml): restoring it on another phone
     * would revive a timer that has been "running" since the backup.
     */
    private static final String RUN_FILE = "pomodoro_run";
    private static final String KEY_TOTAL_TARGET = "total_target_min";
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
        sp(c).edit().putInt(KEY_TOTAL_TARGET, minutes).apply();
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
        return sp(c).getBoolean(KEY_ASKED_NOTIFICATIONS, false);
    }

    public static void setAskedNotifications(Context c) {
        sp(c).edit().putBoolean(KEY_ASKED_NOTIFICATIONS, true).apply();
    }
}
