package com.arismggr.pomodorofocus.timer;

import android.content.Context;

import com.arismggr.pomodorofocus.data.Category;
import com.arismggr.pomodorofocus.data.FocusDatabase;
import com.arismggr.pomodorofocus.data.Prefs;

/**
 * The count-up timer. Only the start time is stored, so the timer keeps counting while the app is
 * closed; the elapsed time is always "now - start".
 */
public final class FocusTimer {

    /** Sessions shorter than this are treated as accidental taps and not saved. */
    public static final long MIN_SESSION_MS = 60_000;

    private FocusTimer() {
    }

    public static boolean isRunning(Context c) {
        return Prefs.getRunStart(c) > 0;
    }

    public static long getStartMs(Context c) {
        return Prefs.getRunStart(c);
    }

    public static long getCategoryId(Context c) {
        return Prefs.getRunCategory(c);
    }

    public static long getElapsedMs(Context c) {
        long start = Prefs.getRunStart(c);
        return start > 0 ? System.currentTimeMillis() - start : 0;
    }

    public static void start(Context c, Category category) {
        if (isRunning(c)) {
            return;
        }
        long now = System.currentTimeMillis();
        Prefs.setRunning(c, now, category.id);
        TimerNotification.show(c, category, now);
    }

    /**
     * Stops the timer and saves the session if it is long enough.
     *
     * @return the session length in milliseconds, or -1 if no timer was running
     */
    public static long stop(Context c) {
        long start = Prefs.getRunStart(c);
        if (start <= 0) {
            // A leftover notification can outlive its timer; its Stop button must still clear it.
            TimerNotification.cancel(c);
            return -1;
        }
        long categoryId = Prefs.getRunCategory(c);
        long end = System.currentTimeMillis();
        Prefs.clearRunning(c);
        TimerNotification.cancel(c);
        if (end - start >= MIN_SESSION_MS) {
            FocusDatabase.get(c).addSession(categoryId, start, end);
        }
        return end - start;
    }
}
