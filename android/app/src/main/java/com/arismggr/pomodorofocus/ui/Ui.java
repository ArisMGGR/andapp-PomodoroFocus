package com.arismggr.pomodorofocus.ui;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import com.arismggr.pomodorofocus.R;
import com.arismggr.pomodorofocus.util.TimeFormat;
import com.google.android.material.progressindicator.LinearProgressIndicator;

/** Small view helpers shared by the screens. */
final class Ui {

    /** Colours offered for categories. */
    static final int[] PALETTE = {
            0xFFD32F2F, 0xFFFF7043, 0xFFFFB300, 0xFF43A047,
            0xFF00ACC1, 0xFF1E88E5, 0xFF8E24AA, 0xFFEC407A,
    };

    private Ui() {
    }

    static void tint(View dot, int color) {
        dot.setBackgroundTintList(ColorStateList.valueOf(color));
    }

    /** Sets a progress bar to value/target (0..1000). A missing target shows an empty bar. */
    static void setProgress(LinearProgressIndicator bar, long valueMs, long targetMs) {
        int p = targetMs > 0 ? (int) Math.min(1000, valueMs * 1000 / targetMs) : 0;
        bar.setProgressCompat(p, false);
    }

    /** Shows the bonus as a green segment at the start of the day's bar, with a label naming it. */
    static void showBonus(LinearProgressIndicator bar, TextView label, long bonusMs, long targetMs) {
        // Under a minute would read "+0m".
        int visibility = bonusMs >= 60_000 ? View.VISIBLE : View.GONE;
        bar.setVisibility(visibility);
        label.setVisibility(visibility);
        setProgress(bar, bonusMs, targetMs);
        label.setText(label.getContext().getString(R.string.previous_day_bonus, TimeFormat.duration(bonusMs)));
    }

    /** "1h 20m of 2h", or "1h 20m (no target)". */
    static String ofTarget(View v, long valueMs, int targetMinutes) {
        String value = TimeFormat.duration(valueMs);
        if (targetMinutes <= 0) {
            return v.getContext().getString(R.string.no_target_value, value);
        }
        return v.getContext().getString(R.string.of_target, value, TimeFormat.minutes(targetMinutes));
    }

    // ---- Hours + minutes fields (view_duration_input.xml) ----

    static final int MAX_MINUTES = 24 * 60;

    static void setDuration(View duration, int minutes) {
        ((EditText) duration.findViewById(R.id.input_hours)).setText(String.valueOf(minutes / 60));
        ((EditText) duration.findViewById(R.id.input_minutes)).setText(String.valueOf(minutes % 60));
    }

    /** Reads hours + minutes, treating blanks as 0 and capping at 24 hours. */
    static int readDuration(View duration) {
        return toMinutes(((EditText) duration.findViewById(R.id.input_hours)).getText().toString(),
                ((EditText) duration.findViewById(R.id.input_minutes)).getText().toString());
    }

    /** "1" + "30" → 90. Minutes over 59 carry into hours ("0" + "90" → 90); the total is capped at 24 hours. */
    static int toMinutes(String hours, String minutes) {
        return Math.min(MAX_MINUTES, parse(hours) * 60 + parse(minutes));
    }

    private static int parse(String s) {
        try {
            return Math.max(0, Integer.parseInt(s.trim()));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** Adds an item_progress row for one category to the given list. */
    static void addProgressRow(LayoutInflater inflater, ViewGroup list, String name, int color,
                               long valueMs, int targetMinutes) {
        View row = inflater.inflate(R.layout.item_progress, list, false);
        tint(row.findViewById(R.id.dot), color);
        ((TextView) row.findViewById(R.id.name)).setText(name);
        ((TextView) row.findViewById(R.id.value)).setText(ofTarget(row, valueMs, targetMinutes));
        LinearProgressIndicator bar = row.findViewById(R.id.progress);
        bar.setIndicatorColor(color);
        if (targetMinutes > 0) {
            setProgress(bar, valueMs, targetMinutes * 60_000L);
        } else {
            bar.setVisibility(View.GONE);
        }
        list.addView(row);
    }
}
