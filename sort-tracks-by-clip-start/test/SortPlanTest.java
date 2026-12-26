package io.github.badwor7h.sorttracksbyclipstart;

import java.util.*;

final class SortPlanTest {
    record T(String name, double start) { }

    static void check(String want, List<T> all, List<T> selected) {
        StringBuilder got = new StringBuilder();
        for (T t : SortPlan.<T>order(all, selected, T::start)) got.append(t.name);
        if (!got.toString().equals(want)) throw new AssertionError("want " + want + ", got " + got);
    }

    public static void main(String[] args) {
        double none = Double.POSITIVE_INFINITY;
        T a = new T("a", 16), b = new T("b", 0), c = new T("c", none), d = new T("d", 8), e = new T("e", 8.0000000001), f = new T("f", 4);
        check("bfdeac", List.of(a, b, c, d, e, f), List.of(f, e, d, c, b, a)); // selection order doesn't matter
        check("bfedac", List.of(a, b, c, e, d, f), List.of(a, b, c, d, e, f)); // ties keep the list's order
        check("dbcaef", List.of(a, b, c, d, e, f), List.of(a, d));             // others stay put
        check("bdc", List.of(b, d, c), List.of(b, d, c));                      // already sorted
        check("cb", List.of(c, b), List.of(c));
        Random r = new Random(1);
        for (int n = 0; n < 20000; n++) {
            List<T> all = new ArrayList<>(), sel = new ArrayList<>();
            for (int i = 0; i < r.nextInt(12); i++) {
                T t = new T("" + i, r.nextInt(5) == 0 ? none : r.nextInt(6));
                all.add(t);
                if (r.nextBoolean()) sel.add(t);
            }
            List<T> out = SortPlan.<T>order(all, sel, T::start);
            if (out.size() != all.size() || !new HashSet<>(out).equals(new HashSet<>(all))) throw new AssertionError("lost a track");
            T last = null;
            for (int i = 0; i < out.size(); i++) {
                T t = out.get(i);
                if (!sel.contains(t)) { if (all.get(i) != t) throw new AssertionError("moved an unselected track"); continue; }
                if (last != null && (last.start > t.start || last.start == t.start && all.indexOf(last) > all.indexOf(t))) throw new AssertionError("order");
                last = t;
            }
        }
        System.out.println("SortPlanTest OK");
    }
}
