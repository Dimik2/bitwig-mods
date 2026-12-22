package io.github.badwor7h.metronomesound;

import bitwig.obf.HLP; // a size rule, in pixels: Gef = min, beI = preferred, sCA = max
import bitwig.obf.SZB; // a colour
import bitwig.obf.dLf; // a mouse press
import bitwig.obf.dLg; // a mouse release
import bitwig.obf.dLk; // a mouse move while a gesture is held
import bitwig.obf.doV; // a box around a widget
import bitwig.obf.doI; // a widget, as Bitwig types it
import bitwig.obf.dtt; // a mouse gesture (press, drag, release)
import bitwig.obf.dwF; // a widget
import bitwig.obf.egG; // a theme colour
import bitwig.obf.eqw; // held modifier keys
import bitwig.obf.eqx; // a mouse button; beI is the main one
import bitwig.obf.wQ1; // the widget's own sizes; beI(long) turns layout units into pixels
import com.bitwig.graphics.ijY; // Bitwig's drawing surface

/**
 * An XY pad in Settings: drag to change two values at once, double-click to reset both, Escape while
 * dragging to undo. Its two kinds are {@link Range} for Filtered and {@link Ping} for Resonant Ping.
 */
abstract class Pad extends dwF {
    static final long WIDTH = 200, HEIGHT = 84; // layout units
    private boolean logged;

    /** Where the values are on the pad, 0 to 1 from the left and from the bottom. */
    abstract double[] at();
    /** Sets the values from a place on the pad, which may lie outside it. */
    abstract void to(double x, double y);
    abstract void reset();
    /** Keeps the values, once a gesture is over. */
    abstract void save();
    /** The faint vertical lines, 0 to 1 from the left. */
    abstract double[] grid();
    /** The values in words. */
    abstract String text();
    /** Draws what the values look like; returns the dot's place from the left, in pixels. */
    abstract double shape(ijY g, SZB accent, double w, double h, double dotY);

    static double log(double v, double low, double high) { return Math.log(v / low) / Math.log(high / low); }
    static double exp(double t, double low, double high) { return low * Math.pow(high / low, t); }

    private static Pad ready(Pad p) {
        p.H_(); // Bitwig's initialisation
        p.a_(size(WIDTH, true));
        p.Gef(size(HEIGHT, false));
        return p;
    }

    /** The pad in one of Bitwig's boxes: a row gives a bare custom widget no place at all (size 0). */
    static doV boxed(Pad p) {
        return doV.beI(ready(p), 0, 0, 0, 0);
    }

    private static HLP size(long units, boolean grows) {
        return new HLP() {
            @Override public long Gef(wQ1 c) { return c.beI(units); }
            @Override public long beI(wQ1 c) { return c.beI(units); }
            @Override public long sCA(wQ1 c) { return grows ? Long.MAX_VALUE / 4 : c.beI(units); }
        };
    }

    @Override public dwF neH() { return this; } // Bitwig's typed self
    @Override public doI BZt() { return this; } // Bitwig's typed self

    // ---------------------------------------------------------------- drawing

    @Override
    public void beI(ijY g) {
        try {
            paint(g);
        } catch (Throwable t) {
            if (!logged) MetronomeSound.log("drawing the pad failed", t);
            logged = true;
        }
    }

    private SZB theme(String name, SZB otherwise) {
        try {
            egG c = jl_().Q1().beI(name); // the theme's colours, by name
            if (c != null) return c.beI(this);
        } catch (Throwable ignored) { }
        return otherwise;
    }

    private void paint(ijY g) {
        double w = rtK(), h = cBV(), r = wGt(3L); // width, height
        SZB text = mWG().beI(this); // the theme's text colour
        SZB accent = theme("Accent (default)", SZB.beI(239, 128, 51));
        g.ZRB(); // save
        g.beI(kI_().beI(fxI(), this)); // the widget's own font
        g.sCA(0d, 0d, w, h, r); // a rounded rectangle
        g.sCA(theme("Grey 0", SZB.beI(24, 24, 24)));
        g.scr(); // fill
        for (double x : grid()) {
            g.Gef(Math.floor(x * w), 0d, 1d, h); // a rectangle
            g.sCA(text.beI(0.08F));
            g.scr();
        }
        double dot = wGt(4L), edge = wGt(8L), cy = h - edge - at()[1] * (h - 2 * edge); // wGt(units): pixels
        double cx = shape(g, accent, w, h, cy);
        g.sCA(cx - dot, cy - dot, 2 * dot, 2 * dot, dot);
        g.sCA(accent);
        g.scr();
        double ascent = g.PJ3().beI();
        // The text is at the top, or at the bottom while the dot is up there
        double top = ascent + wGt(4L);
        double baseline = cy - dot > top + wGt(5L) ? top : h - wGt(7L);
        g.beI((double) wGt(6L), baseline, text(), text.beI(0.7F));
        g.jTs(); // restore
    }

    private static void bar(ijY g, SZB colour, double x, double y, double w, double h) {
        g.Gef(x, y, w, h);
        g.sCA(colour);
        g.scr();
    }

    static String hz(double f) {
        return f < 1000 ? Math.round(f) + " Hz" : String.format(java.util.Locale.ROOT, f < 10000 ? "%.2f kHz" : "%.1f kHz", f / 1000);
    }

    // ---------------------------------------------------------------- mouse

    @Override
    public dtt beI(eqx button, double x, double y, eqw keys, int clicks) {
        if (button != eqx.beI) return super.beI(button, x, y, keys, clicks);
        return new Drag(x, y, clicks == 2);
    }

    /** Bitwig also makes these just to ask what a press would do, so nothing changes before the press. */
    private final class Drag extends dtt {
        private final double startX, startY;
        private final boolean reset;
        private double[] from;

        Drag(double x, double y, boolean reset) {
            startX = x;
            startY = y;
            this.reset = reset;
        }

        @Override
        public void beI(dLf press) {
            if (from != null) return;
            from = at();
            if (reset) {
                reset();
                OCx(); // repaint
            }
        }

        @Override
        public void beI(dLk move) {
            if (from == null || reset) return;
            to(from[0] + (move.wLf() - startX) / Math.max(1, rtK()),
                from[1] + (startY - move.dvk()) / Math.max(1, cBV() - 2 * wGt(8L)));
            OCx();
        }

        @Override
        public void beI(dLg release) {
            if (from != null) save();
            super.beI(release); // ends the gesture
        }

        /** Cancelled (Escape): the values as they were. */
        @Override
        public void MgQ() {
            if (from != null) {
                to(from[0], from[1]);
                save();
            }
            OCx();
            super.MgQ();
        }

        /** Asks for the mouse moves while held. */
        @Override
        public boolean jC_() { return true; }
    }

    // ---------------------------------------------------------------- the two pads

    /** Filtered: left or right moves the range that stays, up widens it, down narrows it. */
    static final class Range extends Pad {
        private static double x(double hz) { return log(hz, Zone.MIN, Zone.MAX); }

        @Override double[] at() {
            Zone z = MetronomeSound.zone();
            return new double[] {x(z.centre), (z.octaves - Zone.NARROW) / (Zone.WIDE - Zone.NARROW)};
        }
        @Override void to(double x, double y) {
            MetronomeSound.setZone(Zone.of(exp(x, Zone.MIN, Zone.MAX), Zone.NARROW + y * (Zone.WIDE - Zone.NARROW)));
        }
        @Override void reset() { MetronomeSound.setZone(Zone.DEFAULT); }
        @Override void save() { MetronomeSound.saveZone(); }
        @Override double[] grid() { return new double[] {x(100), x(1000), x(10000)}; }
        @Override String text() {
            Zone z = MetronomeSound.zone();
            return hz(z.low()) + " - " + hz(z.high());
        }
        @Override double shape(ijY g, SZB accent, double w, double h, double dotY) {
            Zone z = MetronomeSound.zone();
            double x1 = w * x(z.low()), x2 = w * x(z.high());
            bar(g, accent.beI(0.28F), x1, 0, Math.max(1, x2 - x1), h);
            bar(g, accent.beI(0.9F), x1, 0, 1, h);
            bar(g, accent.beI(0.9F), x2 - 1, 0, 1, h);
            return (x1 + x2) / 2;
        }
    }

    /** Resonant Ping: left or right changes the pitch, up or down the length. */
    static final class Ping extends Pad {
        @Override double[] at() { return MetronomeSound.ping().at(); }
        @Override void to(double x, double y) { MetronomeSound.setPing(Tone.at(x, y)); }
        @Override void reset() { MetronomeSound.setPing(Tone.DEFAULT); }
        @Override void save() { MetronomeSound.savePing(); }
        @Override double[] grid() { return Tone.octaves(); }
        @Override String text() { return MetronomeSound.ping().text(); }
        @Override double shape(ijY g, SZB accent, double w, double h, double dotY) {
            double x = w * at()[0];
            bar(g, accent.beI(0.28F), x - 1, 0, 2, h);
            bar(g, accent.beI(0.9F), x - 1, dotY, 2, h - dotY); // the longer the ring, the taller
            return x;
        }
    }
}
