package com.arismggr.pomodorofocus.ui;

import android.content.res.ColorStateList;
import android.text.format.DateFormat;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.arismggr.pomodorofocus.R;
import com.arismggr.pomodorofocus.data.Category;
import com.arismggr.pomodorofocus.data.FocusDatabase;
import com.arismggr.pomodorofocus.util.TimeFormat;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointBackward;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.timepicker.MaterialTimePicker;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.List;

/** "+" on the Timer screen: log focus time that was done without the timer. */
final class ManualEntryDialog {

    private static final int DEFAULT_MINUTES = 60;

    private final Fragment host;
    private final Runnable onSaved;

    private LocalDate date;
    /** Null when the user didn't pick one; see {@link #placeWithoutStart}. */
    private LocalTime startTime;

    private ManualEntryDialog(Fragment host, Runnable onSaved) {
        this.host = host;
        this.onSaved = onSaved;
    }

    static void show(Fragment host, Runnable onSaved) {
        new ManualEntryDialog(host, onSaved).show();
    }

    private void show() {
        List<Category> categories = FocusDatabase.get(host.requireContext()).getActiveCategories();
        if (categories.isEmpty()) {
            Toast.makeText(host.requireContext(), R.string.no_categories, Toast.LENGTH_SHORT).show();
            return;
        }

        View content = LayoutInflater.from(host.requireContext()).inflate(R.layout.dialog_manual_session, null);
        ChipGroup chips = content.findViewById(R.id.category_chips);
        MaterialButton dateButton = content.findViewById(R.id.pick_date);
        MaterialButton timeButton = content.findViewById(R.id.pick_time);
        View duration = content.findViewById(R.id.duration);
        TextView error = content.findViewById(R.id.error);

        for (Category c : categories) {
            Chip chip = new Chip(host.requireContext());
            chip.setId(View.generateViewId());
            chip.setTag(c);
            chip.setText(c.name);
            chip.setCheckable(true);
            chip.setCheckedIconVisible(false);
            chip.setChipIconResource(R.drawable.bg_dot);
            chip.setChipIconTint(ColorStateList.valueOf(c.color));
            chip.setChipIconSize(dp(12));
            chip.setChipIconVisible(true);
            chips.addView(chip);
        }
        chips.check(chips.getChildAt(0).getId());

        // Default: 1 hour today, start time not set.
        date = LocalDate.now();
        startTime = null;
        Ui.setDuration(duration, DEFAULT_MINUTES);
        showDate(dateButton);
        showTime(timeButton);

        dateButton.setOnClickListener(x -> pickDate(dateButton));
        timeButton.setOnClickListener(x -> pickTime(timeButton));

        AlertDialog dialog = new MaterialAlertDialogBuilder(host.requireContext())
                .setTitle(R.string.add_time)
                .setView(content)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.add, null)
                .show();

        // Validate before closing.
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(x -> {
            int minutes = Ui.readDuration(duration);
            Category category = (Category) content.findViewById(chips.getCheckedChipId()).getTag();
            if (minutes <= 0) {
                showError(error, R.string.error_no_duration);
                return;
            }
            long start;
            if (startTime != null) {
                start = LocalDateTime.of(date, startTime).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
            } else {
                start = placeWithoutStart(minutes);
            }
            long end = start + minutes * 60_000L;
            // Without a start time the session is placed for the user, so only a chosen time
            // can put it in the future.
            if (startTime != null && end > System.currentTimeMillis() + 60_000) {
                showError(error, R.string.error_in_future);
                return;
            }
            FocusDatabase.get(host.requireContext()).addSession(category.id, start, end);
            Toast.makeText(host.requireContext(), host.getString(R.string.manual_added,
                    TimeFormat.minutes(minutes), category.name), Toast.LENGTH_SHORT).show();
            dialog.dismiss();
            onSaved.run();
        });
    }

    private long placeWithoutStart(int minutes) {
        return placeWithoutStart(date, minutes, System.currentTimeMillis(), ZoneId.systemDefault());
    }

    /**
     * Picks a start when none was given, so the session never ends in the future:
     * today it ends now (starting the day before if it's longer than the day so far;
     * addSession splits it at midnight); on a past day it ends at midnight.
     */
    static long placeWithoutStart(LocalDate date, int minutes, long nowMs, ZoneId zone) {
        long dayEnd = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli();
        long end = date.equals(Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()) ? nowMs : dayEnd;
        end -= end % 60_000;
        return end - minutes * 60_000L;
    }

    private void pickDate(MaterialButton button) {
        // MaterialDatePicker works in UTC midnight milliseconds,
        // so "today" must be the local date expressed that way, not System.currentTimeMillis()
        // (east of UTC just after midnight, the UTC clock is still on yesterday).
        long selection = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
        long today = LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText(R.string.date)
                .setSelection(selection)
                .setCalendarConstraints(new CalendarConstraints.Builder()
                        .setValidator(DateValidatorPointBackward.before(today))
                        .setEnd(today)
                        .setOpenAt(selection)
                        .build())
                .build();
        picker.addOnPositiveButtonClickListener(ms -> {
            date = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate();
            showDate(button);
        });
        picker.show(host.getChildFragmentManager(), "manual_date");
    }

    private void pickTime(MaterialButton button) {
        LocalTime initial = startTime != null ? startTime : LocalTime.now().minusMinutes(DEFAULT_MINUTES);
        MaterialTimePicker picker = new MaterialTimePicker.Builder()
                .setTimeFormat(DateFormat.is24HourFormat(host.requireContext())
                        ? com.google.android.material.timepicker.TimeFormat.CLOCK_24H
                        : com.google.android.material.timepicker.TimeFormat.CLOCK_12H)
                .setHour(initial.getHour())
                .setMinute(initial.getMinute())
                .setTitleText(R.string.start_time)
                .setNegativeButtonText(R.string.clear)
                .build();
        picker.addOnPositiveButtonClickListener(x -> {
            startTime = LocalTime.of(picker.getHour(), picker.getMinute());
            showTime(button);
        });
        picker.addOnNegativeButtonClickListener(x -> {
            startTime = null;
            showTime(button);
        });
        picker.show(host.getChildFragmentManager(), "manual_time");
    }

    private void showDate(MaterialButton button) {
        button.setText(date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)));
    }

    private void showTime(MaterialButton button) {
        button.setTextColor(ContextCompat.getColor(button.getContext(),
                startTime == null ? R.color.text_muted : R.color.text));
        if (startTime == null) {
            button.setText(R.string.any_time);
            return;
        }
        button.setText(DateFormat.getTimeFormat(host.requireContext()).format(
                java.util.Date.from(LocalDateTime.of(date, startTime).atZone(ZoneId.systemDefault()).toInstant())));
    }

    private static void showError(TextView error, int message) {
        error.setText(message);
        error.setVisibility(View.VISIBLE);
    }

    private float dp(int value) {
        return value * host.getResources().getDisplayMetrics().density;
    }
}
