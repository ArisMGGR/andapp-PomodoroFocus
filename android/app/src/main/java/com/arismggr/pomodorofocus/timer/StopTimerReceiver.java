package com.arismggr.pomodorofocus.timer;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

import com.arismggr.pomodorofocus.R;
import com.arismggr.pomodorofocus.util.TimeFormat;

/** Handles the "Stop" button in the timer notification. */
public final class StopTimerReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        long length = FocusTimer.stop(context);
        if (length < 0) {
            return;
        }
        String msg = length >= FocusTimer.MIN_SESSION_MS
                ? context.getString(R.string.session_saved, TimeFormat.duration(length))
                : context.getString(R.string.session_too_short);
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show();
    }
}
