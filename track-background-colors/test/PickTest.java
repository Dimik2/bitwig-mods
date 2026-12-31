package io.github.badwor7h.trackbackgroundcolors;

import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** solo; A { a1, B { b1, C { c1 } } } */
public final class PickTest {
    public static void main(String[] args) {
        Map<String, String> in = Map.of("a1", "A", "B", "A", "b1", "B", "C", "B", "c1", "C");
        Pick.Tracks<String> tracks = new Pick.Tracks<>() {
            public String group(String t) { return in.get(t); }
            public boolean isGroup(String t) { return Set.of("A", "B", "C").contains(t); }
        };
        String[] names = {"solo", "A", "a1", "B", "b1", "C", "c1"};
        check(tracks, names, Pick.PARENT, false, "-", "-", "A", "A", "B", "B", "C");
        check(tracks, names, Pick.PARENT, true, "-", "A", "A", "B", "B", "C", "C");
        check(tracks, names, Pick.TOP, false, "-", "-", "A", "A", "A", "A", "A");
        check(tracks, names, Pick.TOP, true, "-", "A", "A", "A", "A", "A", "A");
        for (boolean groups : new boolean[] {false, true}) {
            check(tracks, names, Pick.OWN, groups, names);
            check(tracks, names, Pick.GROUPS_ONLY, groups, "-", "A", "-", "B", "-", "C", "-");
            check(tracks, names, Pick.NONE, groups, "-", "-", "-", "-", "-", "-", "-");
        }
        System.out.println("PickTest ok");
    }

    private static void check(Pick.Tracks<String> tracks, String[] names, int mode, boolean groups, String... wanted) {
        for (int i = 0; i < names.length; i++) {
            String got = Objects.requireNonNullElse(Pick.source(mode, groups, names[i], tracks), "-");
            if (!got.equals(wanted[i])) throw new AssertionError("mode " + mode + ", " + groups + ", " + names[i] + ": " + got + ", wanted " + wanted[i]);
        }
    }
}
