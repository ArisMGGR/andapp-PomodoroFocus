package com.arismggr.pomodorofocus.ui;

import android.graphics.Typeface;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.arismggr.pomodorofocus.R;
import com.arismggr.pomodorofocus.data.Category;
import com.arismggr.pomodorofocus.data.DailyGoals;
import com.arismggr.pomodorofocus.data.FocusDatabase;
import com.arismggr.pomodorofocus.data.Session;
import com.arismggr.pomodorofocus.timer.FocusTimer;
import com.arismggr.pomodorofocus.util.Days;
import com.arismggr.pomodorofocus.util.TimeFormat;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Month grid showing which days hit the daily goal, and the details of the selected day. */
public class CalendarFragment extends Fragment {

    private static final String KEY_MONTH = "month";
    private static final String KEY_SELECTED = "selected";

    private YearMonth month = YearMonth.now();
    private LocalDate selected = LocalDate.now();

    private TextView monthTitle;
    private GridLayout grid;
    private TextView dayTitle;
    private TextView dayTotal;
    private LinearProgressIndicator dayProgress;
    private LinearProgressIndicator dayBonusProgress;
    private TextView dayBonus;
    private LinearLayout dayCategories;
    private LinearLayout daySessions;
    private TextView sessionsHint;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        if (savedInstanceState != null) {
            month = YearMonth.parse(savedInstanceState.getString(KEY_MONTH, month.toString()));
            selected = LocalDate.parse(savedInstanceState.getString(KEY_SELECTED, selected.toString()));
        }
        View v = inflater.inflate(R.layout.fragment_calendar, container, false);
        monthTitle = v.findViewById(R.id.month_title);
        grid = v.findViewById(R.id.calendar_grid);
        dayTitle = v.findViewById(R.id.day_title);
        dayTotal = v.findViewById(R.id.day_total);
        dayProgress = v.findViewById(R.id.day_progress);
        dayBonusProgress = v.findViewById(R.id.day_bonus_progress);
        dayBonus = v.findViewById(R.id.day_bonus);
        dayCategories = v.findViewById(R.id.day_categories);
        daySessions = v.findViewById(R.id.day_sessions);
        sessionsHint = v.findViewById(R.id.sessions_hint);

        v.findViewById(R.id.prev_month).setOnClickListener(x -> {
            month = month.minusMonths(1);
            renderMonth();
        });
        v.findViewById(R.id.next_month).setOnClickListener(x -> {
            month = month.plusMonths(1);
            renderMonth();
        });
        buildWeekdayRow(v.findViewById(R.id.weekday_row));
        return v;
    }

    @Override
    public void onResume() {
        super.onResume();
        renderMonth();
        renderDay();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        out.putString(KEY_MONTH, month.toString());
        out.putString(KEY_SELECTED, selected.toString());
    }

    /** Weeks start on Monday. */
    private void buildWeekdayRow(LinearLayout row) {
        for (int i = 0; i < 7; i++) {
            TextView t = new TextView(requireContext());
            t.setTextAppearance(R.style.Text_Muted);
            t.setGravity(Gravity.CENTER);
            t.setText(DayOfWeek.MONDAY.plus(i).getDisplayName(TextStyle.SHORT, Locale.getDefault()));
            row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
    }

    private void renderMonth() {
        monthTitle.setText(month.format(DateTimeFormatter.ofPattern("LLLL yyyy", Locale.getDefault())));
        LocalDate first = month.atDay(1);
        LocalDate last = month.atEndOfMonth();
        Map<LocalDate, Long> totals = FocusDatabase.get(requireContext()).getDailyTotals(first, last);
        DailyGoals goals = DailyGoals.load(requireContext());
        LocalDate today = LocalDate.now();

        grid.removeAllViews();
        LayoutInflater inflater = getLayoutInflater();
        int offset = first.getDayOfWeek().getValue() - 1;
        for (int i = 0; i < offset; i++) {
            View blank = new View(requireContext());
            grid.addView(blank, cellParams());
        }
        for (int d = 1; d <= month.lengthOfMonth(); d++) {
            LocalDate date = month.atDay(d);
            View cell = inflater.inflate(R.layout.item_calendar_day, grid, false);
            TextView number = cell.findViewById(R.id.day_number);
            number.setText(String.valueOf(d));

            long ms = totals.getOrDefault(date, 0L) + runningMs(date);
            // With no daily goal there is nothing to reach, so focus days only get the ring.
            // A bonus from the day before can reach the goal without any focus that day.
            if (goals.isReached(date, ms)) {
                number.setBackgroundResource(R.drawable.bg_day_met);
            } else if (ms > 0) {
                number.setBackgroundResource(R.drawable.bg_day_partial);
            }
            if (date.equals(today)) {
                number.setTypeface(Typeface.DEFAULT_BOLD);
            }
            if (date.isAfter(today)) {
                number.setTextColor(requireContext().getColor(R.color.text_muted));
            }
            if (date.equals(selected)) {
                cell.setBackgroundResource(R.drawable.bg_day_selected);
            }
            cell.setOnClickListener(x -> {
                selected = date;
                renderMonth();
                renderDay();
            });
            grid.addView(cell, cellParams());
        }
    }

    private static GridLayout.LayoutParams cellParams() {
        GridLayout.LayoutParams p = new GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED), GridLayout.spec(GridLayout.UNDEFINED, 1f));
        p.width = 0;
        return p;
    }

    private void renderDay() {
        FocusDatabase db = FocusDatabase.get(requireContext());
        dayTitle.setText(selected.format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.getDefault())));

        List<Session> sessions = db.getSessions(selected);
        long total = 0;
        // Per-category totals in the order the categories were first used that day.
        Map<Long, Long> byCategory = new LinkedHashMap<>();
        Map<Long, Session> sample = new LinkedHashMap<>();
        for (Session s : sessions) {
            total += s.durationMs();
            byCategory.merge(s.categoryId, s.durationMs(), Long::sum);
            sample.putIfAbsent(s.categoryId, s);
        }
        // Count the running session too, matching the Timer screen.
        long live = runningMs(selected);
        if (live > 0) {
            total += live;
            byCategory.merge(FocusTimer.getCategoryId(requireContext()), live, Long::sum);
        }

        DailyGoals goals = DailyGoals.load(requireContext());
        long bonus = goals.bonusFor(selected);
        total += bonus;
        int targetMin = goals.minutesFor(selected);
        dayTotal.setText(Ui.ofTarget(dayTotal, total, targetMin));
        Ui.setProgress(dayProgress, total, targetMin * 60_000L);
        Ui.showBonus(dayBonusProgress, dayBonus, bonus, targetMin * 60_000L);

        LayoutInflater inflater = getLayoutInflater();
        dayCategories.removeAllViews();
        for (Map.Entry<Long, Long> e : byCategory.entrySet()) {
            Session s = sample.get(e.getKey());
            Category c = db.getCategory(e.getKey());
            int target = c != null && !c.archived ? c.targetMinutes : 0;
            // A category with only the running session that day has no saved Session to sample.
            String name = s != null ? s.categoryName : c != null ? c.name : "";
            int color = s != null ? s.color : c != null ? c.color : 0;
            Ui.addProgressRow(inflater, dayCategories, name, color, e.getValue(), target);
        }

        daySessions.removeAllViews();
        sessionsHint.setVisibility(sessions.isEmpty() ? View.GONE : View.VISIBLE);
        if (sessions.isEmpty()) {
            TextView empty = new TextView(requireContext());
            empty.setTextAppearance(R.style.Text_Muted);
            empty.setText(R.string.no_sessions);
            daySessions.addView(empty);
            return;
        }
        java.text.DateFormat timeFormat = DateFormat.getTimeFormat(requireContext());
        for (Session s : sessions) {
            View row = inflater.inflate(R.layout.item_session, daySessions, false);
            Ui.tint(row.findViewById(R.id.dot), s.color);
            ((TextView) row.findViewById(R.id.name)).setText(s.categoryName);
            ((TextView) row.findViewById(R.id.time_range)).setText(
                    timeFormat.format(new Date(s.startMs)) + " – " + timeFormat.format(new Date(s.endMs)));
            ((TextView) row.findViewById(R.id.duration)).setText(
                    TimeFormat.duration(s.durationMs()));
            row.setOnLongClickListener(x -> {
                confirmDelete(s);
                return true;
            });
            daySessions.addView(row);
        }
    }

    /** The part of the running (not yet saved) session that falls on the given day. */
    private long runningMs(LocalDate day) {
        if (!FocusTimer.isRunning(requireContext())) {
            return 0;
        }
        return Days.overlapWithDay(FocusTimer.getStartMs(requireContext()), System.currentTimeMillis(), day);
    }

    private void confirmDelete(Session s) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.delete_session_title)
                .setMessage(s.categoryName + " · " + TimeFormat.duration(s.durationMs()))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (d, w) -> {
                    FocusDatabase.get(requireContext()).deleteSession(s.id);
                    renderMonth();
                    renderDay();
                })
                .show();
    }
}
