package com.arismggr.pomodorofocus.data;

/** One saved focus session. Sessions never cross midnight; longer ones are split per day. */
public final class Session {
    public final long id;
    public final long categoryId;
    public final String categoryName;
    public final int color;
    public final long startMs;
    public final long endMs;

    public Session(long id, long categoryId, String categoryName, int color, long startMs, long endMs) {
        this.id = id;
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.color = color;
        this.startMs = startMs;
        this.endMs = endMs;
    }

    public long durationMs() {
        return endMs - startMs;
    }
}
