package com.arismggr.pomodorofocus.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;

import androidx.appcompat.app.AlertDialog;

import com.arismggr.pomodorofocus.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.slider.Slider;

import java.util.Locale;
import java.util.function.IntConsumer;

/** Lets the user pick any category colour with hue/saturation/brightness sliders or a hex code. */
final class ColorPickerDialog {

    private ColorPickerDialog() {
    }

    static void show(Context context, int initialColor, IntConsumer onPicked) {
        View content = LayoutInflater.from(context).inflate(R.layout.dialog_color_picker, null);
        View preview = content.findViewById(R.id.preview);
        EditText hex = content.findViewById(R.id.input_hex);
        // Strip other characters before limiting the length, so a pasted "#FF8800" keeps all six digits.
        hex.setFilters(new InputFilter[]{
                (source, start, end, dest, dstart, dend) -> {
                    String digits = hexDigits(source.subSequence(start, end));
                    return digits.length() == end - start ? null : digits;
                },
                new InputFilter.LengthFilter(6)});
        Slider hue = content.findViewById(R.id.slider_hue);
        Slider sat = content.findViewById(R.id.slider_saturation);
        Slider val = content.findViewById(R.id.slider_brightness);

        int[] color = {0xFF000000 | initialColor};
        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.custom_colour)
                .setView(content)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.ok, (d, w) -> onPicked.accept(color[0]))
                .show();
        Button ok = dialog.getButton(AlertDialog.BUTTON_POSITIVE);

        // Set while one control updates the others, so their listeners don't feed back into each other.
        boolean[] syncing = {false};

        Runnable applyPreview = () -> {
            ColorStateList tint = ColorStateList.valueOf(color[0]);
            Ui.tint(preview, color[0]);
            for (Slider s : new Slider[]{hue, sat, val}) {
                s.setTrackActiveTintList(tint);
                s.setThumbTintList(tint);
            }
        };
        Runnable fromSliders = () -> {
            color[0] = Color.HSVToColor(new float[]{
                    hue.getValue(), sat.getValue() / 100f, val.getValue() / 100f});
            syncing[0] = true;
            hex.setText(toHex(color[0]));
            syncing[0] = false;
            applyPreview.run();
        };
        Runnable toSliders = () -> {
            float[] hsv = new float[3];
            Color.colorToHSV(color[0], hsv);
            syncing[0] = true;
            hue.setValue(Math.min(359, Math.round(hsv[0])));
            sat.setValue(Math.round(hsv[1] * 100));
            val.setValue(Math.round(hsv[2] * 100));
            syncing[0] = false;
            applyPreview.run();
        };

        Slider.OnChangeListener sliderListener = (s, v, fromUser) -> {
            if (!syncing[0]) {
                fromSliders.run();
            }
        };
        hue.addOnChangeListener(sliderListener);
        sat.addOnChangeListener(sliderListener);
        val.addOnChangeListener(sliderListener);

        hex.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                // With fewer digits OK would save the previous colour, not the typed one.
                ok.setEnabled(s.length() == 6);
                if (syncing[0] || s.length() != 6) {
                    return;
                }
                color[0] = parseHex(s.toString());
                toSliders.run();
            }
        });

        syncing[0] = true;
        hex.setText(toHex(color[0]));
        syncing[0] = false;
        toSliders.run();
    }

    /** The characters of s that are hex digits, in order. */
    static String hexDigits(CharSequence s) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if ((c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F')) {
                out.append(c);
            }
        }
        return out.toString();
    }

    /** Opaque colour for a six-digit hex code. */
    static int parseHex(String sixDigits) {
        return 0xFF000000 | Integer.parseInt(sixDigits, 16);
    }

    static String toHex(int color) {
        return String.format(Locale.ROOT, "%06X", color & 0xFFFFFF);
    }
}
