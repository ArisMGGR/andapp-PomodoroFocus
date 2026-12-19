package com.arismggr.pomodorofocus.ui;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.arismggr.pomodorofocus.R;
import com.arismggr.pomodorofocus.data.Category;
import com.arismggr.pomodorofocus.data.FocusDatabase;
import com.arismggr.pomodorofocus.data.Prefs;
import com.arismggr.pomodorofocus.timer.FocusTimer;
import com.arismggr.pomodorofocus.timer.TimerNotification;
import com.arismggr.pomodorofocus.util.TimeFormat;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;

/** Daily goal plus adding, editing and deleting categories with their own targets. */
public class TargetsFragment extends Fragment {


    private TextView totalTarget;
    private LinearLayout categoryList;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_targets, container, false);
        totalTarget = v.findViewById(R.id.total_target);
        categoryList = v.findViewById(R.id.category_list);
        v.findViewById(R.id.total_card).setOnClickListener(x -> editTotal());
        v.findViewById(R.id.edit_total).setOnClickListener(x -> editTotal());
        v.findViewById(R.id.add_category).setOnClickListener(x -> editCategory(null));
        return v;
    }

    @Override
    public void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        int total = Prefs.getTotalTargetMinutes(requireContext());
        totalTarget.setText(total > 0 ? TimeFormat.minutes(total) : getString(R.string.no_target));

        categoryList.removeAllViews();
        LayoutInflater inflater = getLayoutInflater();
        for (Category c : FocusDatabase.get(requireContext()).getActiveCategories()) {
            View card = inflater.inflate(R.layout.item_category, categoryList, false);
            Ui.tint(card.findViewById(R.id.dot), c.color);
            ((TextView) card.findViewById(R.id.name)).setText(c.name);
            ((TextView) card.findViewById(R.id.target)).setText(c.targetMinutes > 0
                    ? getString(R.string.target_label, TimeFormat.minutes(c.targetMinutes))
                    : getString(R.string.no_target));
            card.setOnClickListener(x -> editCategory(c));
            categoryList.addView(card);
        }
    }

    // ---- Daily goal ----

    private void editTotal() {
        View content = getLayoutInflater().inflate(R.layout.dialog_duration, null);
        View duration = content.findViewById(R.id.duration);
        Ui.setDuration(duration, Prefs.getTotalTargetMinutes(requireContext()));
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.daily_goal)
                .setView(content)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, (d, w) -> {
                    Prefs.setTotalTargetMinutes(requireContext(), Ui.readDuration(duration));
                    render();
                })
                .show();
    }

    // ---- Categories ----

    /** Opens the add/edit dialog. Pass null to add a new category. */
    private void editCategory(@Nullable Category existing) {
        View content = getLayoutInflater().inflate(R.layout.dialog_category, null);
        TextInputLayout nameLayout = content.findViewById(R.id.name_layout);
        EditText name = content.findViewById(R.id.input_name);
        View duration = content.findViewById(R.id.duration);
        ChipGroup colorRow = content.findViewById(R.id.color_row);

        int[] chosen = {existing != null ? existing.color : Ui.PALETTE[categoryList.getChildCount() % Ui.PALETTE.length]};
        if (existing != null) {
            name.setText(existing.name);
            Ui.setDuration(duration, existing.targetMinutes);
        }
        buildColorRow(colorRow, chosen);

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(existing == null ? R.string.add_category : R.string.edit_category)
                .setView(content)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null);
        if (existing != null) {
            builder.setNeutralButton(R.string.delete, (d, w) -> confirmDelete(existing));
        }
        AlertDialog dialog = builder.show();

        // Override the Save button so an empty name keeps the dialog open.
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(x -> {
            String n = name.getText().toString().trim();
            if (TextUtils.isEmpty(n)) {
                nameLayout.setError(getString(R.string.name_required));
                return;
            }
            int target = Ui.readDuration(duration);
            FocusDatabase db = FocusDatabase.get(requireContext());
            if (existing == null) {
                db.addCategory(n, chosen[0], target);
            } else {
                existing.name = n;
                existing.color = chosen[0];
                existing.targetMinutes = target;
                db.updateCategory(existing);
                // Keep the running timer's notification in step with the new name and colour.
                if (FocusTimer.isRunning(requireContext())
                        && FocusTimer.getCategoryId(requireContext()) == existing.id) {
                    TimerNotification.show(requireContext(), existing, FocusTimer.getStartMs(requireContext()));
                }
            }
            dialog.dismiss();
            render();
        });
    }

    private void buildColorRow(ChipGroup row, int[] chosen) {
        int size = dp(36);
        row.removeAllViews();
        for (int color : Ui.PALETTE) {
            // A coloured dot, with a white ring around the selected one.
            FrameLayout swatch = new FrameLayout(requireContext());
            swatch.setContentDescription(getString(R.string.colour_value, ColorPickerDialog.toHex(color)));
            View dot = new View(requireContext());
            dot.setBackgroundResource(R.drawable.bg_dot);
            Ui.tint(dot, color);
            FrameLayout.LayoutParams dotParams = new FrameLayout.LayoutParams(size - dp(10), size - dp(10));
            dotParams.gravity = android.view.Gravity.CENTER;
            swatch.addView(dot, dotParams);
            if (color == chosen[0]) {
                swatch.setBackgroundResource(R.drawable.bg_swatch_selected);
            }
            swatch.setOnClickListener(x -> {
                chosen[0] = color;
                buildColorRow(row, chosen);
            });
            row.addView(swatch, new ChipGroup.LayoutParams(size, size));
        }

        // Last swatch opens the full colour picker. It shows the chosen colour when that is not
        // one of the palette colours, and a "+" otherwise.
        boolean isCustom = true;
        for (int color : Ui.PALETTE) {
            if (color == chosen[0]) {
                isCustom = false;
                break;
            }
        }
        FrameLayout custom = new FrameLayout(requireContext());
        custom.setContentDescription(getString(R.string.custom_colour));
        ImageView dot = new ImageView(requireContext());
        dot.setBackgroundResource(R.drawable.bg_dot);
        if (isCustom) {
            Ui.tint(dot, chosen[0]);
            custom.setBackgroundResource(R.drawable.bg_swatch_selected);
        } else {
            Ui.tint(dot, ContextCompat.getColor(requireContext(), R.color.surface_high));
            dot.setImageResource(R.drawable.ic_add);
            dot.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            dot.setPadding(dp(4), dp(4), dp(4), dp(4));
            dot.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.text)));
        }
        FrameLayout.LayoutParams dotParams = new FrameLayout.LayoutParams(size - dp(10), size - dp(10));
        dotParams.gravity = android.view.Gravity.CENTER;
        custom.addView(dot, dotParams);
        custom.setOnClickListener(x -> ColorPickerDialog.show(requireContext(), chosen[0], picked -> {
            chosen[0] = picked;
            buildColorRow(row, chosen);
        }));
        row.addView(custom, new ChipGroup.LayoutParams(size, size));
    }

    private void confirmDelete(Category c) {
        if (FocusTimer.isRunning(requireContext()) && FocusTimer.getCategoryId(requireContext()) == c.id) {
            Toast.makeText(requireContext(), R.string.cannot_delete_running, Toast.LENGTH_SHORT).show();
            return;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(getString(R.string.delete_category_title, c.name))
                .setMessage(R.string.delete_category_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (d, w) -> {
                    FocusDatabase.get(requireContext()).deleteCategory(c.id);
                    render();
                })
                .show();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
