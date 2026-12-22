package io.github.badwor7h.muteonintimeselection;

import java.util.ArrayList;
import java.util.List;

/**
 * What to change in a Mute automation curve so that it is on from start to end and as it was everywhere else.
 * Mute points hold their value until the next point; before the first point, the first point's value counts.
 * No Bitwig classes here, so it can be tested on its own (test/MutePlanTest).
 */
record MutePlan(List<Integer> remove, List<Point> insert) {
    static final double EPS = 1e-9;

    record Point(double time, boolean muted) {
    }

    boolean nothingToDo() {
        return remove.isEmpty() && insert.isEmpty();
    }

    /** {@code points} in curve order; {@code base} is the value while there are none. */
    static MutePlan of(List<Point> points, boolean base, double start, double end) {
        boolean first = points.isEmpty() ? base : points.get(0).muted();
        boolean before = first; // just before start
        boolean at = first;     // from start on
        boolean after = first;  // from end on
        boolean earlier = false; // a point before start holds its value up to it
        boolean alreadyOn = true;
        List<Integer> remove = new ArrayList<>();
        for (int i = 0; i < points.size(); i++) {
            Point p = points.get(i);
            if (p.time() < start - EPS) {
                before = p.muted();
                earlier = true;
            }
            if (p.time() <= start + EPS) at = p.muted();
            if (p.time() <= end + EPS) after = p.muted();
            if (p.time() > start + EPS && p.time() < end - EPS && !p.muted()) alreadyOn = false;
            if (p.time() >= start - EPS && p.time() <= end + EPS) remove.add(i);
        }
        if (at && alreadyOn) return new MutePlan(List.of(), List.of());

        List<Point> insert = new ArrayList<>();
        // Nothing holds the unmuted value before the range: give it a point at the very beginning,
        // where Bitwig puts a new lane's first point.
        if (!before && !earlier && Math.abs(start) > EPS) insert.add(new Point(Math.min(0, start), false));
        if (!before || !earlier) insert.add(new Point(start, true));
        if (!after) insert.add(new Point(end, false));
        return new MutePlan(remove, insert);
    }
}
