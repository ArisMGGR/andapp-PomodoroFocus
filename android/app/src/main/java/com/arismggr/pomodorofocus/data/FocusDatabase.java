package com.arismggr.pomodorofocus.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.arismggr.pomodorofocus.util.Days;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Local SQLite storage for categories and focus sessions. The data set is tiny, so queries run inline. */
public final class FocusDatabase extends SQLiteOpenHelper {

    private static final String NAME = "focus.db";
    private static final int VERSION = 1;

    private static FocusDatabase instance;

    public static synchronized FocusDatabase get(Context context) {
        if (instance == null) {
            instance = new FocusDatabase(context.getApplicationContext());
        }
        return instance;
    }

    private FocusDatabase(Context context) {
        super(context, NAME, null, VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE categories ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "name TEXT NOT NULL,"
                + "color INTEGER NOT NULL,"
                + "target_min INTEGER NOT NULL DEFAULT 0,"
                + "archived INTEGER NOT NULL DEFAULT 0)");
        db.execSQL("CREATE TABLE sessions ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "category_id INTEGER NOT NULL REFERENCES categories(id),"
                + "start_ms INTEGER NOT NULL,"
                + "end_ms INTEGER NOT NULL)");
        db.execSQL("CREATE INDEX idx_sessions_start ON sessions(start_ms)");

        insertCategory(db, "Uni", 0xFFD32F2F, 120);
        insertCategory(db, "Job", 0xFF1E88E5, 0);
        insertCategory(db, "Learning", 0xFF43A047, 60);
        insertCategory(db, "Other", 0xFFFFB300, 0);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Version 1 is the first schema; add migrations here when it changes.
    }

    // ---- Categories ----

    private static long insertCategory(SQLiteDatabase db, String name, int color, int targetMinutes) {
        ContentValues v = new ContentValues();
        v.put("name", name);
        v.put("color", color);
        v.put("target_min", targetMinutes);
        return db.insert("categories", null, v);
    }

    public long addCategory(String name, int color, int targetMinutes) {
        return insertCategory(getWritableDatabase(), name, color, targetMinutes);
    }

    public void updateCategory(Category c) {
        ContentValues v = new ContentValues();
        v.put("name", c.name);
        v.put("color", c.color);
        v.put("target_min", c.targetMinutes);
        getWritableDatabase().update("categories", v, "id = ?", args(c.id));
    }

    /** Removes a category. If it has saved sessions it is archived so the history keeps its name. */
    public void deleteCategory(long id) {
        SQLiteDatabase db = getWritableDatabase();
        long used;
        try (Cursor c = db.rawQuery("SELECT COUNT(*) FROM sessions WHERE category_id = ?", args(id))) {
            used = c.moveToFirst() ? c.getLong(0) : 0;
        }
        if (used > 0) {
            ContentValues v = new ContentValues();
            v.put("archived", 1);
            db.update("categories", v, "id = ?", args(id));
        } else {
            db.delete("categories", "id = ?", args(id));
        }
    }

    public List<Category> getActiveCategories() {
        List<Category> list = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, name, color, target_min, archived FROM categories WHERE archived = 0 ORDER BY id", null)) {
            while (c.moveToNext()) {
                list.add(readCategory(c));
            }
        }
        return list;
    }

    /** Returns the category even if it is archived, or null if it does not exist. */
    public Category getCategory(long id) {
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, name, color, target_min, archived FROM categories WHERE id = ?", args(id))) {
            return c.moveToFirst() ? readCategory(c) : null;
        }
    }

    private static Category readCategory(Cursor c) {
        return new Category(c.getLong(0), c.getString(1), c.getInt(2), c.getInt(3), c.getInt(4) != 0);
    }

    // ---- Sessions ----

    /** Saves a session, splitting it at midnight so each stored row belongs to one day. */
    public void addSession(long categoryId, long startMs, long endMs) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            long from = startMs;
            while (from < endMs) {
                long dayEnd = Days.startOfDay(Days.dateOf(from).plusDays(1));
                long to = Math.min(endMs, dayEnd);
                ContentValues v = new ContentValues();
                v.put("category_id", categoryId);
                v.put("start_ms", from);
                v.put("end_ms", to);
                db.insert("sessions", null, v);
                from = to;
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public void deleteSession(long id) {
        getWritableDatabase().delete("sessions", "id = ?", args(id));
    }

    /** Sessions that start within the given day, oldest first. */
    public List<Session> getSessions(LocalDate day) {
        List<Session> list = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT s.id, s.category_id, c.name, c.color, s.start_ms, s.end_ms "
                        + "FROM sessions s JOIN categories c ON c.id = s.category_id "
                        + "WHERE s.start_ms >= ? AND s.start_ms < ? ORDER BY s.start_ms",
                args(Days.startOfDay(day), Days.startOfDay(day.plusDays(1))))) {
            while (c.moveToNext()) {
                list.add(new Session(c.getLong(0), c.getLong(1), c.getString(2), c.getInt(3),
                        c.getLong(4), c.getLong(5)));
            }
        }
        return list;
    }

    /** Focus time per category id for one day, in milliseconds. */
    public Map<Long, Long> getTotalsByCategory(LocalDate day) {
        Map<Long, Long> totals = new HashMap<>();
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT category_id, SUM(end_ms - start_ms) FROM sessions "
                        + "WHERE start_ms >= ? AND start_ms < ? GROUP BY category_id",
                args(Days.startOfDay(day), Days.startOfDay(day.plusDays(1))))) {
            while (c.moveToNext()) {
                totals.put(c.getLong(0), c.getLong(1));
            }
        }
        return totals;
    }

    /** Total focus time per day between first and last (inclusive), in milliseconds. */
    public Map<LocalDate, Long> getDailyTotals(LocalDate first, LocalDate last) {
        Map<LocalDate, Long> totals = new HashMap<>();
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT start_ms, end_ms FROM sessions WHERE start_ms >= ? AND start_ms < ?",
                args(Days.startOfDay(first), Days.startOfDay(last.plusDays(1))))) {
            while (c.moveToNext()) {
                LocalDate day = Days.dateOf(c.getLong(0));
                totals.merge(day, c.getLong(1) - c.getLong(0), Long::sum);
            }
        }
        return totals;
    }

    private static String[] args(long... values) {
        String[] out = new String[values.length];
        for (int i = 0; i < values.length; i++) {
            out[i] = Long.toString(values[i]);
        }
        return out;
    }
}
