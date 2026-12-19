package com.arismggr.pomodorofocus.ui;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.arismggr.pomodorofocus.R;
import com.arismggr.pomodorofocus.data.Category;
import com.arismggr.pomodorofocus.data.DailyGoals;
import com.arismggr.pomodorofocus.data.FocusDatabase;
import com.arismggr.pomodorofocus.timer.FocusTimer;
import com.arismggr.pomodorofocus.util.Days;
import com.arismggr.pomodorofocus.util.TimeFormat;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Main screen: the count-up timer and today's progress. */
public class TimerFragment extends Fragment {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            render();
            handler.postDelayed(this, 1000);
        }
    };

    private View ring;
    private View timerDot;
    private TextView timerText;
    private TextView timerLabel;
    private MaterialButton startStop;
    private TextView todayTotal;
    private TextView goalReached;
    private TextView goalEta;
    private LinearProgressIndicator todayProgress;
    private LinearProgressIndicator todayBonusProgress;
    private TextView todayBonus;
    private LinearLayout categoryList;

    private boolean wasRunning;
    private int lastRenderedMinute = -1;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_timer, container, false);
        ring = v.findViewById(R.id.timer_ring);
        timerDot = v.findViewById(R.id.timer_dot);
        timerText = v.findViewById(R.id.timer_text);
        timerLabel = v.findViewById(R.id.timer_label);
        startStop = v.findViewById(R.id.start_stop);
        todayTotal = v.findViewById(R.id.today_total);
        goalReached = v.findViewById(R.id.today_goal_reached);
        goalEta = v.findViewById(R.id.today_goal_eta);
        todayProgress = v.findViewById(R.id.today_progress);
        todayBonusProgress = v.findViewById(R.id.today_bonus_progress);
        todayBonus = v.findViewById(R.id.today_bonus);
        categoryList = v.findViewById(R.id.category_progress_list);

        // Tapping the ring only starts a session; stopping needs the button, so a stray tap
        // on the screen can't end a session by accident.
        ring.setOnClickListener(x -> {
            if (!FocusTimer.isRunning(requireContext())) {
                showCategoryPicker();
            }
        });
        startStop.setOnClickListener(x -> toggle());
        v.findViewById(R.id.add_manual).setOnClickListener(x -> ManualEntryDialog.show(this, () -> {
            lastRenderedMinute = -1;
            render();
        }));
        return v;
    }

    @Override
    public void onResume() {
        super.onResume();
        lastRenderedMinute = -1;
        handler.post(tick);
    }

    @Override
    public void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);
    }

    private void toggle() {
        if (FocusTimer.isRunning(requireContext())) {
            long length = FocusTimer.stop(requireContext());
            Toast.makeText(requireContext(), length >= FocusTimer.MIN_SESSION_MS
                    ? getString(R.string.session_saved, TimeFormat.duration(length))
                    : getString(R.string.session_too_short), Toast.LENGTH_SHORT).show();
            lastRenderedMinute = -1;
            render();
        } else {
            showCategoryPicker();
        }
    }

    /** "When pressing the phone you can choose Uni, Job, Learning..." */
    private void showCategoryPicker() {
        List<Category> categories = FocusDatabase.get(requireContext()).getActiveCategories();
        if (categories.isEmpty()) {
            Toast.makeText(requireContext(), R.string.no_categories, Toast.LENGTH_SHORT).show();
            return;
        }
        Map<Long, Long> today = FocusDatabase.get(requireContext()).getTotalsByCategory(LocalDate.now());

        BottomSheetDialog sheet = new BottomSheetDialog(requireContext());
        LayoutInflater inflater = getLayoutInflater();
        View content = inflater.inflate(R.layout.sheet_category_picker, null);
        LinearLayout list = content.findViewById(R.id.list);
        for (Category c : categories) {
            View row = inflater.inflate(R.layout.item_category_pick, list, false);
            Ui.tint(row.findViewById(R.id.dot), c.color);
            ((TextView) row.findViewById(R.id.name)).setText(c.name);
            long done = today.getOrDefault(c.id, 0L);
            ((TextView) row.findViewById(R.id.value)).setText(Ui.ofTarget(row, done, c.targetMinutes));
            row.setOnClickListener(x -> {
                sheet.dismiss();
                FocusTimer.start(requireContext(), c);
                lastRenderedMinute = -1;
                render();
            });
            list.addView(row);
        }
        sheet.setContentView(content);
        sheet.show();
    }

    private void render() {
        if (!isAdded()) {
            return;
        }
        boolean running = FocusTimer.isRunning(requireContext());
        if (running) {
            Category c = FocusDatabase.get(requireContext()).getCategory(FocusTimer.getCategoryId(requireContext()));
            timerText.setText(TimeFormat.clock(FocusTimer.getElapsedMs(requireContext())));
            timerLabel.setText(c != null ? c.name : "");
            timerDot.setVisibility(c != null ? View.VISIBLE : View.GONE);
            if (c != null) {
                Ui.tint(timerDot, c.color);
            }
            startStop.setText(R.string.stop);
            ring.setBackgroundResource(R.drawable.bg_ring_running);
        } else {
            timerText.setText(TimeFormat.clock(0));
            timerLabel.setText(R.string.tap_to_start);
            timerDot.setVisibility(View.GONE);
            startStop.setText(R.string.start);
            ring.setBackgroundResource(R.drawable.bg_ring_idle);
        }

        // Today's totals only change once a minute (or when the timer starts/stops), so skip the
        // database work on the other ticks.
        int minute = (int) (System.currentTimeMillis() / 60_000);
        if (running != wasRunning || minute != lastRenderedMinute) {
            wasRunning = running;
            lastRenderedMinute = minute;
            renderToday();
        }
    }

    /**
     * "If every minute from now on is focus, when is the daily goal reached?"
     * Hidden when there is no goal or it's already met.
     */
    private void renderGoalEta(long doneMs, long targetMs) {
        long remaining = targetMs - doneMs;
        if (targetMs <= 0 || remaining <= 0) {
            goalEta.setVisibility(View.GONE);
            return;
        }
        long now = System.currentTimeMillis();
        // Round up so "at 18:00" never shows while 30 seconds are still missing.
        long eta = now + remaining + 59_999;
        eta -= eta % 60_000;
        long midnight = Days.startOfDay(LocalDate.now().plusDays(1));
        if (eta > midnight) {
            goalEta.setText(getString(R.string.goal_eta_too_late, TimeFormat.duration(remaining)));
        } else {
            goalEta.setText(getString(R.string.goal_eta,
                    android.text.format.DateFormat.getTimeFormat(requireContext()).format(new java.util.Date(eta))));
        }
        goalEta.setVisibility(View.VISIBLE);
    }

    private void renderToday() {
        LocalDate today = LocalDate.now();
        FocusDatabase db = FocusDatabase.get(requireContext());
        Map<Long, Long> totals = db.getTotalsByCategory(today);

        // Count the running session too, so progress moves while you work.
        if (FocusTimer.isRunning(requireContext())) {
            long live = Days.overlapWithDay(FocusTimer.getStartMs(requireContext()), System.currentTimeMillis(), today);
            totals.merge(FocusTimer.getCategoryId(requireContext()), live, Long::sum);
        }

        DailyGoals goals = DailyGoals.load(requireContext());
        long focused = 0;
        for (long ms : totals.values()) {
            focused += ms;
        }
        long bonus = goals.bonusFor(today);
        long total = focused + bonus;
        int targetMin = goals.minutesFor(today);
        todayTotal.setText(Ui.ofTarget(todayTotal, total, targetMin));
        Ui.setProgress(todayProgress, total, targetMin * 60_000L);
        Ui.showBonus(todayBonusProgress, todayBonus, bonus, targetMin * 60_000L);
        goalReached.setVisibility(goals.isReached(today, focused) ? View.VISIBLE : View.GONE);
        renderGoalEta(total, targetMin * 60_000L);

        categoryList.removeAllViews();
        LayoutInflater inflater = getLayoutInflater();
        java.util.Set<Long> shown = new java.util.HashSet<>();
        for (Category c : db.getActiveCategories()) {
            shown.add(c.id);
            long done = totals.getOrDefault(c.id, 0L);
            if (c.targetMinutes > 0 || done > 0) {
                Ui.addProgressRow(inflater, categoryList, c.name, c.color, done, c.targetMinutes);
            }
        }
        // Time logged today to a category deleted since then still counts in the total, so show
        // it too (without a target), as the Calendar's day view does.
        for (Map.Entry<Long, Long> e : totals.entrySet()) {
            Category c = shown.contains(e.getKey()) ? null : db.getCategory(e.getKey());
            if (c != null && e.getValue() > 0) {
                Ui.addProgressRow(inflater, categoryList, c.name, c.color, e.getValue(), 0);
            }
        }
        if (categoryList.getChildCount() == 0) {
            TextView empty = new TextView(requireContext());
            empty.setTextAppearance(R.style.Text_Muted);
            empty.setText(R.string.nothing_yet);
            empty.setPadding(0, 16, 0, 0);
            categoryList.addView(empty);
        }
    }
}
