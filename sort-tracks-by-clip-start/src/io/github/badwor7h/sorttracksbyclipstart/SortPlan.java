package io.github.badwor7h.sorttracksbyclipstart;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;

/** The new order of one track list. No Bitwig classes, so it can be tested on its own. */
final class SortPlan {
    /** Starts closer than this (in beats) count as the same time. */
    static final double EPS = 1.0e-6;

    private SortPlan() {
    }

    /**
     * The whole list with the selected items sorted by start among the places they hold now; everything
     * else stays put. Equal starts keep their order; an infinite start (no clips) goes last.
     */
    static <T> List<T> order(List<? extends T> all, List<? extends T> selected, ToDoubleFunction<T> start) {
        Map<T, Double> starts = new IdentityHashMap<>();
        for (T item : selected) starts.put(item, snap(start.applyAsDouble(item)));
        List<T> sorted = new ArrayList<>();
        for (T item : all) if (starts.containsKey(item)) sorted.add(item);
        sorted.sort(Comparator.comparingDouble(starts::get)); // stable
        List<T> result = new ArrayList<>(all.size());
        int next = 0;
        for (T item : all) result.add(starts.containsKey(item) ? sorted.get(next++) : item);
        return result;
    }

    /** Rounded to EPS, so that comparing stays consistent for the sort. */
    private static double snap(double start) {
        return Double.isInfinite(start) ? start : Math.rint(start / EPS);
    }
}
