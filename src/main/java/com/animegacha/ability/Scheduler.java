package com.animegacha.ability;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Tiny bounded server-side scheduler for multi-hit abilities. Never grows unbounded. */
public final class Scheduler {
    private static final int MAX_TASKS = 512;
    private record Task(long at, Runnable run) {}

    private static final List<Task> TASKS = new ArrayList<>();
    private static long tick;

    private Scheduler() {}

    public static synchronized void schedule(int delay, Runnable r) {
        if (TASKS.size() >= MAX_TASKS) return;
        TASKS.add(new Task(tick + Math.max(1, delay), r));
    }

    public static void tick() {
        List<Task> due = new ArrayList<>();
        synchronized (Scheduler.class) {
            tick++;
            Iterator<Task> it = TASKS.iterator();
            while (it.hasNext()) {
                Task t = it.next();
                if (t.at <= tick) {
                    due.add(t);
                    it.remove();
                }
            }
        }
        for (Task t : due) {
            try {
                t.run.run();
            } catch (Exception e) {
                com.animegacha.AnimeGacha.LOGGER.error("Ability task failed", e);
            }
        }
    }

    public static synchronized void clear() {
        TASKS.clear();
    }

    public static synchronized int size() {
        return TASKS.size();
    }
}
