package io.github.badwor7h.exportsections;

import bitwig.obf.HLP; // Bitwig's size rule, in pixels: Gef = min, beI = preferred, sCA = max (as lW stores them)
import bitwig.obf.wQ1; // the widget's own sizes; beI(long) turns layout units into pixels

import java.util.function.LongSupplier;

/** Size rules Bitwig's own lW / NKg / zfc don't cover. */
final class Size implements HLP {
    private final long minUnits;
    private final LongSupplier content; // pixels; null: the widget's own preferred size

    private Size(long minUnits, LongSupplier content) {
        this.minUnits = minUnits;
        this.content = content;
    }

    /** As wide as its text, shrinking down to minUnits (then the text is cut with "..."); never wider. */
    static Size fitShrinking(long minUnits) {
        return new Size(minUnits, null);
    }

    /** As tall as the content, shrinking down to minUnits when the dialog has no more room. */
    static Size content(long minUnits, LongSupplier content) {
        return new Size(minUnits, content);
    }

    private long natural(wQ1 c) {
        if (content == null) return c.Gef();
        try {
            return content.getAsLong();
        } catch (Throwable t) {
            ExportSections.log("size: could not measure", t);
            return c.beI(minUnits);
        }
    }

    @Override public long Gef(wQ1 c) { return Math.min(c.beI(minUnits), natural(c)); }
    @Override public long beI(wQ1 c) { return natural(c); }
    @Override public long sCA(wQ1 c) { return natural(c); }
}
