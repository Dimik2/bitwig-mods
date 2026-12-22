package io.github.badwor7h.muteonintimeselection;

import java.util.*;

/** Random curves: inside the range always on, outside never changed, as Bitwig reads held values. */
public final class MutePlanTest {
    static boolean value(List<MutePlan.Point> c, boolean base, double t) {
        if (c.isEmpty()) return base;
        boolean v = c.get(0).muted();
        for (MutePlan.Point p : c) if (p.time() <= t) v = p.muted();
        return v;
    }
    public static void main(String[] a) {
        Random r = new Random(1);
        for (int n = 0; n < 300000; n++) {
            boolean base = r.nextBoolean();
            List<MutePlan.Point> c = new ArrayList<>();
            for (int i = r.nextInt(6); i > 0; i--) c.add(new MutePlan.Point(r.nextInt(10), r.nextBoolean()));
            c.sort(Comparator.comparingDouble(MutePlan.Point::time));
            int s = r.nextInt(10), e = s + 1 + r.nextInt(5);
            MutePlan plan = MutePlan.of(c, base, s, e);
            List<MutePlan.Point> d = new ArrayList<>();
            for (int i = 0; i < c.size(); i++) if (!plan.remove().contains(i)) d.add(c.get(i));
            for (MutePlan.Point p : plan.insert()) {
                int i = 0; while (i < d.size() && d.get(i).time() <= p.time()) i++;
                d.add(i, p);
            }
            for (double t = 0.5; t < 16; t++) {
                boolean want = t > s && t < e || value(c, base, t);
                if (value(d, base, t) != want) throw new AssertionError(c + " " + base + " " + s + ".." + e + " -> " + d + " at " + t);
            }
            if (!MutePlan.of(d, base, s, e).nothingToDo()) throw new AssertionError("second run changes something: " + d);
        }
        System.out.println("MUTE_PLAN_OK");
    }
}
