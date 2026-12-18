package com.arismggr.pomodorofocus;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.arismggr.pomodorofocus.data.Category;
import com.arismggr.pomodorofocus.data.FocusDatabase;
import com.arismggr.pomodorofocus.data.Prefs;
import com.arismggr.pomodorofocus.timer.FocusTimer;
import com.arismggr.pomodorofocus.timer.TimerNotification;
import com.arismggr.pomodorofocus.ui.CalendarFragment;
import com.arismggr.pomodorofocus.ui.TargetsFragment;
import com.arismggr.pomodorofocus.ui.TimerFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {

    private final ActivityResultLauncher<String> notificationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                // The timer works either way; without permission there is just no notification.
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Android 15+ draws behind the system bars; pad the content so nothing sits underneath them.
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.root), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });

        BottomNavigationView nav = findViewById(R.id.bottom_nav);
        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_calendar) {
                show(new CalendarFragment());
            } else if (id == R.id.nav_targets) {
                show(new TargetsFragment());
            } else {
                show(new TimerFragment());
            }
            return true;
        });
        nav.setOnItemReselectedListener(item -> { });

        if (savedInstanceState == null) {
            show(new TimerFragment());
        }
        askForNotifications();
    }

    @Override
    protected void onStart() {
        super.onStart();
        // Android clears notifications when the app is updated or force-stopped, and on
        // Android 14+ the user can swipe the ongoing one away; put the running timer's
        // notification back whenever the app comes to the front.
        if (FocusTimer.isRunning(this)) {
            Category running = FocusDatabase.get(this).getCategory(FocusTimer.getCategoryId(this));
            if (running != null) {
                TimerNotification.show(this, running, FocusTimer.getStartMs(this));
            }
        } else {
            // Clear a leftover notification from a timer that is no longer running.
            TimerNotification.cancel(this);
        }
    }

    private void show(Fragment fragment) {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.container, fragment)
                .commit();
    }

    /** Asked once, so the running timer can show a notification with a Stop button. */
    private void askForNotifications() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || Prefs.askedNotifications(this)) {
            return;
        }
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            Prefs.setAskedNotifications(this);
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }
}
