package io.github.badwor7h.stripsilence;

import bitwig.obf.HLP; // a size rule, in pixels: Gef = min, beI = preferred, sCA = max
import bitwig.obf.SZB; // a colour
import bitwig.obf.dLf; // a mouse press
import bitwig.obf.dLg; // a mouse release
import bitwig.obf.dLk; // a mouse move while a gesture is held
import bitwig.obf.doI; // a widget, as Bitwig types it
import bitwig.obf.doV; // a box around a widget
import bitwig.obf.dtt; // a mouse gesture (press, drag, release)
import bitwig.obf.dwF; // a widget
import bitwig.obf.egG; // a theme colour
import bitwig.obf.eqw; // held modifier keys
import bitwig.obf.eqx; // a mouse button; beI is the main one
import bitwig.obf.wQ1; // the widget's own sizes; beI(long) turns layout units into pixels
import com.bitwig.graphics.ijY; // Bitwig's drawing surface

/**
 * The selected audio's level over time with the threshold line on it: drag up or down to move the
 * line, double-click for the values measured from the audio, Escape while dragging to undo. Kept audio is in
 * the accent colour, removed audio in grey. Drawn as Bitwig draws its Onset Sensitivity chart: the
 * same background, a 1.5 px outline over a 40% fill, and the line thicker while it's held.
 */
final class Chart extends dwF {
    /** What the chart shows and changes. */
    interface Model {
        double threshold(); // dB
        void threshold(double db);
        void reset();
        /** The levels across the chart in that many columns (0 to 1), or null while there's nothing to show. */
        float[] levels(int columns);
        boolean[] removed(int columns);
        double[] borders();
        String text();
    }

    private static final double LOW = -84; // dB at the bottom; the top is 0
    private static final double STEP = 0.5; // pixels between the curve's points, as in Bitwig's chart
    private final Model model;
    private boolean logged, held;

    private Chart(Model model) {
        this.model = model;
    }

    /** The chart in one of Bitwig's boxes: a row or column gives a bare custom widget no place at all. */
    static Chart create(Model model, long minWidth, long width, long height) {
        Chart c = new Chart(model);
        c.H_(); // Bitwig's initialisation
        c.a_(size(minWidth, width, true));
        c.Gef(size(height, height, false));
        return c;
    }

    doV boxed() { return doV.beI(this, 0, 0, 0, 0); }

    static HLP size(long min, long wanted, boolean grows) {
        return new HLP() {
            @Override public long Gef(wQ1 c) { return c.beI(min); }
            @Override public long beI(wQ1 c) { return c.beI(wanted); }
            @Override public long sCA(wQ1 c) { return grows ? Long.MAX_VALUE / 4 : c.beI(wanted); }
        };
    }

    void changed() { OCx(); } // repaint

    @Override public dwF neH() { return this; } // Bitwig's typed self
    @Override public doI BZt() { return this; } // Bitwig's typed self

    // ---------------------------------------------------------------- drawing

    @Override
    public void beI(ijY g) {
        try {
            paint(g);
        } catch (Throwable t) {
            if (!logged) Log.log("drawing the chart failed", t);
            logged = true;
        }
    }

    private SZB theme(egG colour, SZB otherwise) {
        try {
            if (colour != null) return colour.beI(this);
        } catch (Throwable ignored) { }
        return otherwise;
    }

    private double top() { return wGt(17L); } // the strip above 0 dB, for the text

    private static double y(double db, double h, double top) {
        return top + (h - 1 - top) * Math.min(1, Math.max(0, db / LOW));
    }

    private void paint(ijY g) {
        double w = rtK(), h = cBV(); // width, height, in pixels
        SZB text = mWG().beI(this); // the theme's text colour
        SZB accent = theme(jl_().Q1().beI("Accent (default)"), SZB.beI(239, 128, 51));
        g.ZRB(); // save
        SZB back = theme(mum().pUD(), SZB.beI(24, 24, 24)); // the background of Bitwig's own chart
        curve(g, model, w, h, top(), back, accent, text, (held ? 5 : 2) * g.sCA()); // as Bitwig's line: 5 while held, else 2
        g.beI(kI_().beI(fxI(), this)); // the widget's own font
        g.beI((double) wGt(5L), g.PJ3().beI() + wGt(3L), model.text(), text.beI(0.7F));
        g.jTs(); // restore
    }

    /** Everything but the text; needs no widget, so it's tested offline. */
    static void curve(ijY g, Model model, double w, double h, double top, SZB back, SZB accent, SZB text, double lineWidth) {
        g.Gef(0d, 0d, w, h); // a rectangle
        g.sCA(back);
        g.scr(); // fill

        int columns = (int) Math.max(1, w / STEP);
        float[] levels = model.levels(columns);
        if (levels != null) {
            boolean[] removed = model.removed(columns);
            for (int a = 0, b; a < columns; a = b) { // stretch by stretch: kept or removed
                b = a + 1;
                while (b < columns && removed[b] == removed[a]) b++;
                double x0 = a * STEP, x1 = b * STEP;
                if (!removed[a]) { // the whole height, so what's kept before and after a sound shows
                    g.Gef(x0, top, x1 - x0, h - top);
                    g.sCA(accent.beI(0.10F));
                    g.scr();
                }
                g.Gef(x0, h - 1); // move to
                for (int x = a; x < b; x++) g.beI(x * STEP, y(Material.db(levels[x]), h, top)); // line to
                g.beI(x1, y(Material.db(levels[b - 1]), h, top));
                g.beI(x1, h - 1);
                g.beI(x0, h - 1);
                SZB colour = removed[a] ? SZB.BBg.beI(0.45F) : accent; // light grey, or the accent
                g.BBg(1.5); // line width
                g.sCA(colour.beI(removed[a] ? 0.18F : 0.4F));
                g.wGt(); // fill, keeping the path
                g.sCA(colour);
                g.wLf(); // outline
            }
            for (double border : model.borders()) {
                g.Gef(Math.floor(border * w), top, 1d, h - top);
                g.sCA(text.beI(0.35F));
                g.scr();
            }
            double line = y(model.threshold(), h, top);
            g.Gef(0d, line); // move to
            g.beI(w, line);
            g.BBg(lineWidth);
            g.sCA(accent);
            g.wLf();
        }
    }

    // ---------------------------------------------------------------- mouse

    @Override
    public dtt beI(eqx button, double x, double y, eqw keys, int clicks) {
        if (button != eqx.beI) return super.beI(button, x, y, keys, clicks);
        return new Drag(y, clicks == 2);
    }

    /** Bitwig also makes these just to ask what a press would do, so nothing changes before the press. */
    private final class Drag extends dtt {
        private final double startY;
        private final boolean reset;
        private double from = Double.NaN;

        Drag(double y, boolean reset) {
            startY = y;
            this.reset = reset;
        }

        @Override
        public void beI(dLf press) {
            if (!Double.isNaN(from)) return;
            from = Math.max(LOW, model.threshold());
            held = !reset;
            if (reset) model.reset();
            changed();
        }

        @Override
        public void beI(dLk move) {
            if (Double.isNaN(from) || reset) return;
            double db = from + (move.dvk() - startY) / Math.max(1, cBV() - 1 - top()) * LOW;
            model.threshold(Math.round(Math.max(LOW, Math.min(0, db)) * 10) / 10.0);
            changed();
        }

        @Override
        public void beI(dLg release) {
            held = false;
            changed();
            super.beI(release); // ends the gesture
        }

        /** Cancelled (Escape): the line where it was. */
        @Override
        public void MgQ() {
            held = false;
            if (!Double.isNaN(from) && !reset) model.threshold(from);
            changed();
            super.MgQ();
        }

        /** Asks for the mouse moves while held. */
        @Override
        public boolean jC_() { return true; }
    }
}
