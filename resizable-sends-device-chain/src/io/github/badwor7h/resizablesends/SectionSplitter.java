package io.github.badwor7h.resizablesends;

import bitwig.obf.HLP; // a size rule: Gef = minimum, beI = preferred, sCA = maximum, in pixels
import bitwig.obf.dAc; // a widget, as containers take it
import bitwig.obf.dLf; // a mouse press; Gef() is its click count
import bitwig.obf.dLg; // a mouse release
import bitwig.obf.dLk; // a mouse drag step
import bitwig.obf.dXL; // a row or column of widgets
import bitwig.obf.dXg; // which part of a splitter its position sizes; Gef = the second part's size
import bitwig.obf.dXi; // Bitwig's splitter
import bitwig.obf.dXk; // the splitter's drag handler
import bitwig.obf.doV; // a widget with margins around it
import bitwig.obf.dtt; // a mouse handler
import bitwig.obf.dwF; // a widget
import bitwig.obf.eqw; // modifier keys
import bitwig.obf.eqx; // a mouse button
import bitwig.obf.wQ1; // a widget's natural sizes for a size rule: beI = minimum, sCA = maximum; beI(long) = units to pixels
import com.bitwig.base.geom.mLC; // an orientation; Gef = vertical

/**
 * Bitwig's splitter between the upper part of the Track Inspector (device chain, input and output) and the
 * lower part (sends and channel strip). Its position is the lower part's height, the same for every track.
 * Until it's dragged, the lower part has the height Bitwig gives it without the mod.
 */
final class SectionSplitter extends dXi {
    /** The gap Bitwig leaves between the parts of this column. */
    private static final int GAP = 2;
    /** The heights Bitwig holds the lower part between. */
    private static final long STOCK_MIN = 120, STOCK_MAX = 248;
    /** The channel strip's height from which Bitwig shows the volume in dB, in units (bEQ, where it's laid out). */
    private static final long STRIP_WITH_VOLUME = 166;
    /** How far below the line it can still be grabbed. Above it's Bitwig's 6; below are the record, solo and mute buttons. */
    private static final long GRAB_BELOW = 2;

    /** The lower part's height rule: Bitwig's own, without its upper limit. */
    private static final HLP LOWER_HEIGHT = new LowerHeight();

    private final dXL upper;
    private final dwF lower;
    private boolean dragging;
    private double dragStart;
    private boolean reset;

    SectionSplitter(dXL upper, dwF lower) {
        this.upper = upper;
        this.lower = lower;
        Anf(false);  // top and bottom parts, not left and right
        H_();        // Bitwig's initialisation
        lower.Gef(LOWER_HEIGHT); // its height rule
        beI((dAc) upper); // the first part
        Gef((dAc) lower); // the second part
        beI((int) GAP);   // the line's thickness
        beI(dXg.Gef);     // the position is the second part's size
    }

    /** Lays out the two parts. */
    @Override
    public void iK_() {
        if (!dragging) {
            try {
                int saved = ResizableSends.savedHeight();
                scr = saved >= 0 ? Math.max(saved, lowest()) : stockHeight(); // the position; Bitwig keeps it within both parts' limits
            } catch (Throwable t) {
                scr = STOCK_MAX;
                ResizableSends.log("could not work out the height", t);
            }
        }
        super.iK_();
    }

    /** A new position while dragging: no lower than where the volume in dB would disappear. */
    @Override
    public void beI(double position) {
        super.beI(dragging ? Math.max(position, lowest()) : position);
    }

    /**
     * The smallest height of the lower part that still shows the volume in dB, in units. Worked out in pixels with
     * Bitwig's own rounding, from the strip's margins, so it's exact at every zoom and on every display.
     */
    private double lowest() {
        long pixels = wGt(STRIP_WITH_VOLUME); // units to pixels
        if (((dXL) lower).n_(1) instanceof doV strip) { // the strip in its margins (sends are the first part)
            pixels += strip.Anf((long) strip.bqN()) + strip.Anf((long) strip.zNO()); // top and bottom, in pixels
        }
        return pixels / Lna(); // pixels per unit
    }

    /** What Bitwig's column gives the lower part: half of what the fixed rows leave, from 120 to 248 units. */
    private double stockHeight() {
        long fixed = 0;
        for (int i = 0; i < upper.KkD(); i++) { // KkD(): number of children
            dwF child = upper.n_(i);
            if (!child.KrW()) continue; // not shown
            long min = child.Heb(mLC.Gef), max = child.PJ3(mLC.Gef); // its smallest and largest height
            if (min == max) fixed += min;
            fixed += wGt((long) GAP); // units to pixels
        }
        double half = (cBV() - fixed) / 2.0 / Lna(); // height in pixels; pixels per unit
        return Math.rint(Math.max(STOCK_MIN, Math.min(STOCK_MAX, half)));
    }

    /** Whether the line can be grabbed at this point. */
    @Override
    public boolean BBg(double x, double y) {
        return super.BBg(x, y) && y <= wGt + wGt(GAP + GRAB_BELOW); // wGt: the line's place; wGt(units): pixels
    }

    /** The handler for the mouse at a point: Bitwig's, but our drag where it gives its splitter drag. */
    @Override
    public dtt Gef(eqx button, double x, double y, eqw modifiers, int clicks) {
        dtt handler = super.Gef(button, x, y, modifiers, clicks);
        return handler instanceof dXk ? new Drag(this) : handler;
    }

    /** A drag starts. */
    @Override
    public void YfP() {
        dragging = true;
        dragStart = VsA(); // the position
        super.YfP();
    }

    /** A drag ends. */
    @Override
    public void EVg() {
        super.EVg();
        if (dragging && !reset && VsA() != dragStart) {
            ResizableSends.saveHeight((int) Math.max(0, Math.round(VsA())));
        }
        dragging = false;
    }

    /** Back to Bitwig's own height. */
    private void reset() {
        ResizableSends.saveHeight(-1);
        eAJ(); // lay out again
    }

    /** Bitwig's splitter drag, with a double-click that goes back to Bitwig's own height. */
    private static final class Drag extends dXk {
        private final SectionSplitter splitter;

        Drag(SectionSplitter splitter) {
            super(splitter);
            this.splitter = splitter;
        }

        /** The status bar's text for a double-click. */
        @Override
        public String unz(double x, double y, eqw modifiers) {
            return "Reset to default";
        }

        @Override
        public void beI(dLf press) {
            splitter.reset = press.Gef() == 2;
            if (splitter.reset) splitter.reset();
            else super.beI(press);
        }

        @Override
        public void beI(dLk step) {
            if (!splitter.reset) super.beI(step);
        }

        @Override
        public void beI(dLg release) {
            super.beI(release);
            splitter.reset = false;
        }
    }

    private static final class LowerHeight implements HLP {
        @Override
        public long Gef(wQ1 natural) {
            return Math.max(natural.beI(), Math.min(natural.beI(STOCK_MIN), natural.sCA()));
        }

        @Override
        public long beI(wQ1 natural) {
            return Math.max(natural.beI(), Math.min(natural.beI(STOCK_MAX), natural.sCA()));
        }

        @Override
        public long sCA(wQ1 natural) {
            return natural.sCA();
        }
    }
}
