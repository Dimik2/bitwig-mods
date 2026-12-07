package io.github.badwor7h.exportfilenames;

import bitwig.obf.HLP; // Bitwig's size rule, in pixels: Gef = min, beI = preferred, sCA = max
import bitwig.obf.wQ1; // the widget's own sizes; beI(long) turns layout units into pixels

/** A fixed size in layout units (1 unit is about 2.3 px on a Retina screen). */
final class Units implements HLP {
    private final long units, max;

    private Units(long units, long max) {
        this.units = units;
        this.max = max;
    }

    static Units fixed(long units) {
        return new Units(units, units);
    }

    /** At least {@code units}, and wider when there is room. */
    static Units atLeast(long units) {
        return new Units(units, -1);
    }

    /** At least {@code min}, preferably and at most {@code max}. */
    static Units upTo(long min, long max) {
        return new Units(min, Math.max(min, max));
    }

    /** At least {@code min}, preferably {@code preferred}, and free to grow. */
    static HLP prefer(long min, long preferred) {
        return new HLP() {
            @Override public long Gef(wQ1 c) { return Math.max(c.beI(), c.beI(min)); } // never below what the content needs
            @Override public long beI(wQ1 c) { return Math.max(c.beI(), c.beI(preferred)); } // not the content's natural size: a list's is all its rows
            @Override public long sCA(wQ1 c) { return Long.MAX_VALUE / 4; }
        };
    }

    // An unbounded (at-least) rule never goes below the content's own minimum (wQ1.beI()): with only
    // the given units, the popup could shrink until the settings and OK were cut off (0.9.4)
    @Override public long Gef(wQ1 c) { return max < 0 ? Math.max(c.beI(), c.beI(units)) : c.beI(units); }
    @Override public long beI(wQ1 c) { return max < 0 ? Math.max(c.beI(), c.beI(units)) : c.beI(max); }
    @Override public long sCA(wQ1 c) { return max < 0 ? Long.MAX_VALUE / 4 : c.beI(max); }
}
