package com.arismggr.pomodorofocus.data;

/** A kind of productive time, e.g. Uni, Job or Learning. */
public final class Category {
    public long id;
    public String name;
    public int color;
    /** Daily target in minutes; 0 means no target. */
    public int targetMinutes;
    /** Deleted categories that still have history are archived instead of removed. */
    public boolean archived;

    public Category(long id, String name, int color, int targetMinutes, boolean archived) {
        this.id = id;
        this.name = name;
        this.color = color;
        this.targetMinutes = targetMinutes;
        this.archived = archived;
    }
}
