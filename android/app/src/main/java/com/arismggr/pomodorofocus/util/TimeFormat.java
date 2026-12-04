package com.arismggr.pomodorofocus.util;

import java.util.Locale;

public final class TimeFormat {
    private TimeFormat() {
    }

    /** 01:02:03 */
    public static String clock(long ms) {
        long s = Math.max(0, ms) / 1000;
        return String.format(Locale.US, "%02d:%02d:%02d", s / 3600, (s / 60) % 60, s % 60);
    }

    /** "1h 20m", "45m", "0m" */
    public static String duration(long ms) {
        return minutes(Math.max(0, ms) / 60000);
    }

    public static String minutes(long totalMinutes) {
        long h = totalMinutes / 60;
        long m = totalMinutes % 60;
        if (h == 0) {
            return m + "m";
        }
        return m == 0 ? h + "h" : h + "h " + m + "m";
    }
}
