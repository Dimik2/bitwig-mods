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
 * The Filtered sound's frequency zone. Dragging left or right moves the zone, up widens it, down narrows
 * it; everything below and above the zone is cut. Double-click resets it.
 */
final class Pad extends dwF {
    static final long WIDTH = 200, HEIGHT = 84; // layout units
    private static final double LOW = Zone.MIN, HIGH = Zone.MAX;
    private boolean logged;

    private Pad() { }

    static Pad create() {
        Pad p = new Pad();
        p.H_(); // Bitwig's initialisation
        p.a_(size(WIDTH, true));
        p.Gef(size(HEIGHT, false));
        return p;
    }

    /** The pad in one of Bitwig's boxes: a row gives a bare custom widget no place at all (size 0). */
    static doV boxed() {
        return doV.beI(create(), 0, 0, 0, 0);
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

    private double x(double hz) {
        return rtK() * Math.log(hz / LOW) / Math.log(HIGH / LOW); // rtK(): width
    }

    /** The height of the pad's middle point for a width in octaves. */
    private double y(double octaves) {
        double t = (octaves - Zone.NARROW) / (Zone.WIDE - Zone.NARROW);
        return cBV() - wGt(8L) - t * (cBV() - 2 * wGt(8L)); // cBV(): height; wGt(units): pixels
    }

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
        double w = rtK(), h = cBV(), r = wGt(3L);
        SZB text = mWG().beI(this); // the theme's text colour
        SZB accent = theme("Accent (default)", SZB.beI(239, 128, 51));
        g.ZRB(); // save
        g.beI(kI_().beI(fxI(), this)); // the widget's own font
        g.sCA(0d, 0d, w, h, r); // a rounded rectangle
        g.sCA(theme("Grey 0", SZB.beI(24, 24, 24)));
        g.scr(); // fill
        for (double hz : new double[] {100, 1000, 10000}) {
            g.Gef(Math.floor(x(hz)), 0d, 1d, h); // a rectangle
            g.sCA(text.beI(0.08F));
            g.scr();
        }
        Zone z = MetronomeSound.zone();
        double x1 = x(z.low()), x2 = x(z.high());
        g.Gef(x1, 0d, Math.max(1, x2 - x1), h);
        g.sCA(accent.beI(0.28F));
        g.scr();
        for (double edge : new double[] {x1, x2 - 1}) {
            g.Gef(edge, 0d, 1d, h);
            g.sCA(accent.beI(0.9F));
            g.scr();
        }
        double dot = wGt(4L), cx = (x1 + x2) / 2, cy = y(z.octaves);
        g.sCA(cx - dot, cy - dot, 2 * dot, 2 * dot, dot);
        g.sCA(accent);
        g.scr();
        double ascent = g.PJ3().beI();
        // The text is at the top, or at the bottom while the dot is up there
        double top = ascent + wGt(4L);
        double baseline = cy - dot > top + wGt(5L) ? top : h - wGt(7L);
        g.beI((double) wGt(6L), baseline, hz(z.low()) + " - " + hz(z.high()), text.beI(0.7F));
        g.jTs(); // restore
    }

    private static String hz(double f) {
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
        private Zone from;

        Drag(double x, double y, boolean reset) {
            startX = x;
            startY = y;
            this.reset = reset;
        }

        @Override
        public void beI(dLf press) {
            if (from != null) return;
            from = MetronomeSound.zone();
            if (reset) {
                MetronomeSound.setZone(Zone.DEFAULT, true);
                OCx(); // repaint
            }
        }

        @Override
        public void beI(dLk move) {
            if (from == null || reset) return;
            double dx = (move.wLf() - startX) / Math.max(1, rtK());
            double dy = (startY - move.dvk()) / Math.max(1, cBV() - 2 * wGt(8L));
            MetronomeSound.setZone(Zone.of(from.centre * Math.pow(HIGH / LOW, dx),
                from.octaves + dy * (Zone.WIDE - Zone.NARROW)), false);
            OCx();
        }

        @Override
        public void beI(dLg release) {
            if (from != null) MetronomeSound.setZone(MetronomeSound.zone(), true);
            super.beI(release); // ends the gesture
        }

        /** Cancelled (Escape): the zone as it was. */
        @Override
        public void MgQ() {
            if (from != null) MetronomeSound.setZone(from, true);
            OCx();
            super.MgQ();
        }

        /** Asks for the mouse moves while held. */
        @Override
        public boolean jC_() { return true; }
    }
}
