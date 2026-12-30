package io.github.badwor7h.rgbcolorpicker;

import bitwig.obf.cId; // Bitwig's palette: fBD() the colour, Gef(colour) sets it as a swatch does
import bitwig.obf.dLf; // a mouse press
import bitwig.obf.dLg; // a mouse release
import bitwig.obf.dLk; // a mouse move while a gesture is held
import bitwig.obf.dMX; // what the in-place text editor edits
import bitwig.obf.dMZ; // the in-place editor for one line of text, as used for renaming: Enter keeps, Escape cancels
import bitwig.obf.doI; // a widget, as Bitwig types it
import bitwig.obf.doV; // a box around a widget
import bitwig.obf.drf; // Bitwig's interface; asyncExec runs something after the current event
import bitwig.obf.dtt; // a mouse gesture (press, drag, release)
import bitwig.obf.dwF; // a widget
import bitwig.obf.egG; // a theme colour
import bitwig.obf.ejD; // how a text field looks
import bitwig.obf.ejJ; // the same, as an editor takes it
import bitwig.obf.ekS; // what fills a widget's background
import bitwig.obf.ekz; // a text field's frame
import bitwig.obf.eld; // a font
import bitwig.obf.eqw; // held modifier keys: BBg() Alt / Option
import bitwig.obf.eqx; // a mouse button; beI is the main one
import bitwig.obf.hLn; // the selected cue markers: bJ_() lists them
import bitwig.obf.HLP; // a size rule, in pixels: Gef = min, beI = preferred, sCA = max
import bitwig.obf.IQP; // how Bitwig draws a track or clip colour: dark ones lighter than they are
import bitwig.obf.Jak; // the selected tracks: bJ_() lists them
import bitwig.obf.loS; // the selected scenes: bJ_() lists them
import bitwig.obf.NVD; // a listener
import bitwig.obf.SZB; // a colour
import bitwig.obf.wQ1; // the widget's own sizes; beI(long) turns layout units into pixels
import bitwig.obf.ws; // the selected zones of a Sampler: bJ_() lists them
import bitwig.obf.ZSE; // the selected clips: bJ_() lists them
import com.bitwig.base.geom.uXa; // a rectangle: x, y, width, height
import com.bitwig.flt.document.core.master.dEy; // an undoable change
import com.bitwig.graphics.ijY; // Bitwig's drawing surface
import com.bitwig.graphics.ofb; // a gradient: beI(place, colour) adds a stop
import com.bitwig.graphics.PPR; // a picture's format; beI has transparency
import com.bitwig.graphics.pQW; // a picture to draw into and keep
import com.bitwig.ramona.core.EO; // a property of an object: K_() the object
import com.bitwig.ramona.core.odK; // which changes join the one before
import com.bitwig.ramona.core.ytz; // an object of the project: EVg(name) a property
import com.bitwig.windowing_system.VcC; // a mouse cursor
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.List;

/**
 * Every hue from left to right, white to the darkest colour Bitwig draws from top to bottom, and a thin
 * saturation slider at the left.
 * One drag sets the colour, as one Undo step; Option while dragging changes the saturation instead.
 * The colour's hex code stays in the field, away from the picked point; a double-click edits it.
 */
final class Picker extends dwF {
    private static final long MIN_WIDTH = 100, WIDTH = 143, HEIGHT = 49; // as Bitwig's swatches, in layout units
    private static final long SLIDER = 8, GAP = 3, RING = 4;
    private static final String HEX_FONT = "Uppercase header"; // as the Inspector's AUDIO TRACK
    private static final int CARET = 2; // pixels
    private static volatile Drag drag;
    private static Picker opening; // while this one opens its editor

    private final cId palette;
    private final NVD changed = e -> follow();
    private double hue, sat = 1, light = .5;
    private int shown = -1; // the colour hue, sat and light stand for; -1: none
    private boolean automatic; // no colour is assigned: shown is the one Bitwig gives it
    private boolean grey; // the colour has no hue, so it has no place in the field: the slider is at the bottom
    private boolean hexOnTop;
    private double hexX, hexY, hexHeight; // where the code was drawn; it ends at the field's right side
    private uXa editorPlace; // where its editor goes
    private dMZ editor; // over the code while it is edited
    private long hexClicked; // when the code was last clicked, in System.nanoTime()
    private pQW field; // the drawn field, kept until its size or the saturation changes
    private double fieldSat = -1;
    private boolean logged;

    private Picker(cId palette) { this.palette = palette; }

    static boolean dragging() { return drag != null; }

    static doV boxed(cId palette) {
        Picker p = new Picker(palette);
        p.H_(); // Bitwig's initialisation
        p.a_(size(MIN_WIDTH, WIDTH, true));
        p.Gef(size(HEIGHT, HEIGHT, false));
        p.follow();
        palette.beI(p.changed);
        return doV.beI(p, 0, 0, 0, 0); // a bare custom widget gets no place of its own
    }

    private static HLP size(long min, long wanted, boolean grows) {
        return new HLP() {
            @Override public long Gef(wQ1 c) { return c.beI(min); }
            @Override public long beI(wQ1 c) { return c.beI(wanted); }
            @Override public long sCA(wQ1 c) { return grows ? Long.MAX_VALUE / 4 : c.beI(wanted); }
        };
    }

    @Override public dwF neH() { return this; } // Bitwig's typed self
    @Override public doI BZt() { return this; } // Bitwig's typed self

    @Override
    public void iy_() { // closed for good
        try {
            Drag d = drag;
            if (d != null && d.owner() == this) d.finish();
            if (!palette.L_()) palette.Gef(changed);
            if (field != null) field.iy_();
            field = null;
        } catch (Throwable t) {
            RgbColorPicker.log("closing the picker failed", t);
        }
        super.iy_();
    }

    /** The colour changed: by this picker, by Undo, or because something else is selected. */
    private void follow() {
        read();
        OCx(); // repaint
    }

    private void read() {
        SZB colour = palette.fBD();
        automatic = colour == null || colour.iMb(); // iMb: fully transparent, so none is assigned
        int rgb;
        if (automatic) {
            colour = automatic();
            rgb = colour == null ? -1 : colour.ZRB() & 0xFFFFFF;
        } else {
            rgb = drawn(colour.ZRB() & 0xFFFFFF);
        }
        if (rgb != shown) show(rgb);
    }

    /** Puts the slider and the marker where this colour is. */
    private void show(int rgb) {
        shown = rgb;
        if (rgb < 0) return;
        double[] c = Hsl.of(rgb);
        grey = c[1] < .02 || c[2] <= 0 || c[2] >= 1;
        if (!grey) hue = c[0];
        sat = grey ? 1 : c[1]; // a grey keeps the vivid field, so a new colour is still one drag away
        light = c[2];
    }

    private void assign(int rgb) {
        shown = rgb;
        automatic = false;
        palette.Gef(colour(rgb));
    }

    /** The colour Bitwig shows for the first selected thing: its "display_color", which also exists while none is assigned. */
    private SZB automatic() {
        if (!(palette.IvP("color") instanceof EO bound) || bound.K_() == null) return null;
        Object owner = bound.K_();
        List<?> items = owner instanceof Jak tracks ? tracks.bJ_() : owner instanceof ZSE clips ? clips.bJ_()
            : owner instanceof loS scenes ? scenes.bJ_() : owner instanceof hLn cues ? cues.bJ_()
            : owner instanceof ws zones ? zones.bJ_() : List.of(owner);
        for (Object item : items) {
            EO shownColour = item instanceof ytz object ? object.EVg("display_color") : null;
            if (shownColour != null && shownColour.getValue() instanceof SZB c && !c.iMb()) return c;
        }
        return null;
    }

    private void set(double h, double s, double l) {
        hue = clamp(h, 0, 360);
        sat = clamp(s, 0, 1);
        grey = false;
        light = clamp(l, floor(hue, sat), 1);
        int rgb = Hsl.rgb(hue, sat, light);
        if (rgb != shown || automatic) assign(rgb);
        OCx();
    }

    // ---------------------------------------------------------------- the darkest colours

    /** The colour as Bitwig draws it, or as it is when the two only differ by rounding (up to 4 of 255 near blue). */
    static int drawn(int rgb) {
        int as = IQP.beI(colour(rgb)).ZRB() & 0xFFFFFF;
        for (int i = 0; i < 24; i += 8) if (Math.abs((as >> i & 255) - (rgb >> i & 255)) > 5) return as;
        return rgb;
    }

    /** The lowest lightness Bitwig still draws as it is, for a hue and saturation. */
    static double floor(double hue, double sat) {
        double low = 0, high = 1; // white always is
        for (int i = 0; i < 10; i++) {
            double middle = (low + high) / 2;
            int rgb = Hsl.rgb(hue, sat, middle);
            if (drawn(rgb) == rgb) high = middle;
            else low = middle;
        }
        return high;
    }

    private static double clamp(double v, double low, double high) { return Math.max(low, Math.min(high, v)); }

    // ---------------------------------------------------------------- drawing

    @Override
    public void beI(ijY g) {
        try {
            paint(g);
        } catch (Throwable t) {
            if (!logged) RgbColorPicker.log("drawing the picker failed", t);
            logged = true;
        }
    }

    private double left() { return wGt(SLIDER + GAP); }
    private double fieldWidth() { return Math.max(1, rtK() - left()); }

    private void paint(ijY g) {
        if (automatic) read(); // nothing tells when the automatic colour changes
        if (cBV() < 1) return; // not laid out yet
        double x = left(), w = fieldWidth(), h = cBV(), r = wGt(3L), slider = wGt(SLIDER);
        g.ZRB(); // save

        if (field == null || field.unz() != (int) w || field.BBg() != (int) h || fieldSat != sat) draw(g, (int) w, (int) h, r);
        field.beI(g, x, 0d, null);

        double visible = clamp(light, .2, .8); // so the slider never is all white or black
        ofb sats = g.sCA(0d, 0d, 0d, h);
        sats.beI(0d, colour(Hsl.rgb(hue, 1, visible)));
        sats.beI(1d, colour(Hsl.rgb(hue, 0, visible)));
        fill(g, sats, 0, 0, slider, h, r);

        double ring = wGt(RING);
        ring(g, slider / 2, clamp((grey ? 1 : 1 - sat) * h, ring, h - ring), ring);
        double px = clamp(x + hue / 360 * w, x + ring, x + w - ring), py = clamp((1 - light) / (1 - floor(hue, sat)) * h, ring, h - ring);
        boolean inField = shown >= 0 && !grey;
        hex(g, x + w, h, inField ? px : -1000, py, ring);
        if (inField) ring(g, px, py, ring);
        g.jTs(); // restore
    }

    /** One column of pixels per hue, each from white through the pure colour to the darkest one Bitwig draws. */
    private void draw(ijY g, int w, int h, double r) {
        if (field != null) field.iy_();
        field = g.beI(w, h, PPR.beI);
        fieldSat = sat;
        ijY f = field.beI();
        for (int i = 0; i < w; i++) {
            double at = (i + .5) / w * 360, low = floor(at, sat), pure = Math.min(1, .5 / (1 - low));
            double in = Math.max(0, r - Math.min(i + .5, w - i - .5)), corner = r - Math.sqrt(r * r - in * in);
            ofb column = f.sCA(0d, 0d, 0d, (double) h);
            column.beI(0d, colour(0xFFFFFF));
            if (low < .5) column.beI(pure, colour(Hsl.rgb(at, sat, .5)));
            column.beI(1d, colour(Hsl.rgb(at, sat, low)));
            f.beI(column);
            f.Gef((double) i, corner, 1d, h - 2 * corner); // a rectangle
            f.scr(); // fill
            column.iy_();
        }
        f.iy_();
    }

    /**
     * The code in the field's lower right corner, or the upper one while the picked point is there. At the right,
     * because yellow and green at the left stay too bright for white text.
     */
    private void hex(ijY g, double right, double height, double px, double py, double ring) {
        g.beI(kI_().beI(jl_().jao().beI(HEX_FONT), this));
        String text = shown >= 0 ? Hsl.hex(shown) : "No color";
        double pad = wGt(2L), edge = wGt(3L), boxH = wGt(12L), textW = g.beI(text).sCA(), end = Math.round(right - edge - pad);
        double x = end - textW, top = edge, bottom = height - edge - boxH;
        // It only moves once the point reaches it, so it doesn't jump about during a drag
        double y = hexOnTop ? top : bottom, room = pad + ring + wGt(2L);
        if (px > x - room && px < end + room && py > y - ring - pad && py < y + boxH + ring + pad) {
            hexOnTop = !hexOnTop;
            y = hexOnTop ? top : bottom;
        }
        hexX = x;
        hexY = y;
        hexHeight = boxH;
        if (editing()) return; // the editor shows it
        double ascent = g.PJ3().beI(), letters = ascent + g.PJ3().Gef(); // Gef: the descent
        double baseline = Math.round(y + (boxH + ascent * .74) / 2); // capitals are about 0.74 of the ascent
        g.beI(x, baseline, text, hexColour()); // nothing behind it: the top is light, the bottom dark
        // The editor's place, so that its text lands on this one: room for the widest code, and a caret after it
        long lineH = Math.max((long) Math.ceil(letters), Math.round(g.PJ3().sCA())), lineW = (long) Math.ceil(g.beI("#DDDDDD").sCA());
        editorPlace = new uXa((long) end - lineW, Math.round(baseline - Math.ceil((lineH - letters) / 2 + ascent)), lineW + CARET, lineH);
    }

    private SZB hexColour() { return hexOnTop ? new SZB(0f, 0f, 0f, .85f) : new SZB(1f, 1f, 1f, .95f); }

    private boolean editing() { return editor != null && !editor.L_() && editor.oRH() != null; }

    /** On the code or close to it: up to the field's edges, and a little further on the other two sides. */
    private boolean onHex(double x, double y) {
        double near = wGt(6L);
        return x >= hexX - near && (hexOnTop ? y <= hexY + hexHeight + near / 2 : y >= hexY - near / 2);
    }

    /** Bitwig is about to open an in-place editor: if it is ours, it gets no background. */
    static void opened(dMZ made) {
        Picker picker = opening;
        if (picker == null) return;
        picker.editor = made;
        // Nothing covers the colours, and no rounded corners get drawn around it
        made.unz((ekS) null);
        made.sCA.daO().unz((ekS) null);
        made.sCA.Iba().beI(1f); // the text at the right
        made.sCA.Iba().BZt(CARET);
    }

    /** Opens Bitwig's in-place text editor over the code. */
    private void editHex() {
        // The code's own look: no frame, no margins
        ejD look = ejD.sCA("RGB Picker hex code", jl_());
        look.beI((ekz) null);
        look.BZt().Gef(0);
        look.Gef((eld) jl_().jao().beI(HEX_FONT));
        look.unz((ekS) egG.beI("RGB Picker hex code text", hexColour()));
        uXa place = editorPlace;
        opening = this;
        try {
            dMZ.beI(new dMX() { // makes the editor, then opens it; opened() in between
                @Override public dwF beI() { return Picker.this; }
                @Override public CompletionStage Gef() { return CompletableFuture.completedStage(shown >= 0 ? Hsl.hex(shown) : ""); }
                @Override public ejJ BBg() { return look; }
                @Override public uXa sCA() { return place; }
                @Override public void beI(String text) { typed(text); }
            });
        } finally {
            opening = null;
        }
        OCx();
    }

    private void typed(String text) {
        try {
            int code = Hsl.parse(text);
            if (code < 0 || L_()) return;
            int rgb = drawn(code); // a too dark one as Bitwig draws it
            if (rgb == shown && !automatic) return;
            show(rgb);
            assign(rgb);
            OCx();
        } catch (Throwable t) {
            RgbColorPicker.log("setting the typed colour failed", t);
        }
    }

    private static SZB colour(int rgb) { return SZB.beI(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255); }

    private static void fill(ijY g, ofb paint, double x, double y, double w, double h, double r) {
        g.beI(paint);
        g.sCA(x, y, w, h, r); // a rounded rectangle
        g.scr(); // fill
        paint.iy_();
    }

    /** White with a dark edge, so it shows on any colour. */
    private void ring(ijY g, double x, double y, double r) {
        double line = Math.max(1, wGt(1L));
        g.sCA(new SZB(0f, 0f, 0f, .6f));
        g.BBg(line * 3); // line width
        g.Gef(x, y, r - line * 1.5); // a circle
        g.wLf(); // stroke
        g.sCA(new SZB(1f, 1f, 1f, 1f));
        g.BBg(line);
        g.Gef(x, y, r - line * 1.5);
        g.wLf();
    }

    // ---------------------------------------------------------------- mouse

    private static final String OPTION = System.getProperty("os.name", "").startsWith("Mac") ? "Option" : "Alt";

    private boolean onSlider(double x) { return x < left() - wGt(GAP) / 2d; }

    /** Whether there is a tooltip at this place: on the slider only. */
    @Override
    public boolean d_(double x, double y) { return onSlider(x); }

    /** Shows it, once the pointer has rested there for as long as Bitwig waits. */
    @Override
    public void g_(double x, double y) {
        rw3("Saturation (" + OPTION + "-drag in the field)");
    }

    @Override
    public dtt beI(eqx button, double x, double y, eqw keys, int clicks) {
        if (button != eqx.beI) return super.beI(button, x, y, keys, clicks);
        return new Drag(x, y);
    }

    /** Bitwig also makes these just to ask what a press would do, so nothing changes before the press. */
    private final class Drag extends dtt {
        private final double startX, startY;
        private final boolean onSlider, onHex;
        private boolean picking;
        private double offX, offY; // from the pointer to the picked point, once Option was used
        private double lastX, lastY; // the picked point
        private boolean option;
        private double optionY, optionSat, optionLight;
        private double startLight;
        private SZB before;
        private dEy undo;

        Drag(double x, double y) {
            startX = x;
            startY = y;
            onSlider = Picker.this.onSlider(x);
            onHex = onHex(x, y);
        }

        Picker owner() { return Picker.this; }

        @Override
        public void beI(dLf press) {
            if (drag == this) return;
            try {
                before = palette.fBD();
                drag = this;
                if (!onHex) begin(); // on the code, only once it turns out to be a drag
            } catch (Throwable t) {
                RgbColorPicker.log("the press failed", t);
            }
        }

        /** Everything until the release is one Undo step, as when a parameter is touched and let go. */
        private void begin() {
            picking = true;
            hexClicked = 0;
            startLight = light;
            // The palette's name is stored in the project, so its owner is the project
            if (palette.Bqk instanceof EO name && name.K_() != null) {
                dEy change = new dEy();
                if (change.beI(name.K_(), "Change Color", (odK) null, true)) undo = change; // true: it stays open during the drag
            }
            pick(startX, startY, false);
        }

        @Override
        public void beI(dLk move) {
            if (drag != this) return;
            try {
                if (!picking) {
                    if (Math.hypot(move.wLf() - startX, move.dvk() - startY) < wGt(6L)) return; // a hand moves a little while clicking
                    begin();
                }
                pick(move.wLf(), move.dvk(), move.ymo() != null && move.ymo().BBg());
            } catch (Throwable t) {
                RgbColorPicker.log("the drag failed", t);
            }
        }

        private void pick(double x, double y, boolean alt) {
            double w = fieldWidth(), h = Math.max(1, cBV());
            if (onSlider) {
                if (shown >= 0) set(hue, 1 - y / h, startLight);
                else sat = clamp(1 - y / h, 0, 1); // no colour yet: only the field changes
                OCx();
                return;
            }
            if (alt) {
                if (!option) { // up and down is the saturation from here
                    optionY = y;
                    optionSat = sat;
                    optionLight = light;
                }
                option = true;
                set(hue, optionSat + (optionY - y) / h, optionLight);
                return;
            }
            if (option) { // goes on from the picked point, without a jump
                option = false;
                offX = lastX - (x - left());
                offY = lastY - y;
            }
            lastX = clamp(x - left() + offX, 0, w);
            lastY = clamp(y + offY, 0, h);
            double h360 = lastX / w * 360;
            set(h360, sat, 1 - lastY / h * (1 - floor(h360, sat)));
        }

        /** Ends the Undo step. Bitwig ends every gesture with unz(), however it came to its end. */
        void finish() {
            if (drag == this) drag = null;
            dEy change = undo;
            undo = null;
            if (change != null) change.Gef();
            if (!L_()) OCx();
        }

        @Override
        public void beI(dLg release) {
            boolean edit = false;
            if (drag == this && onHex && !picking) {
                // Timed here: Bitwig's count goes on from clicks elsewhere in the field
                long now = System.nanoTime();
                edit = hexClicked != 0 && now - hexClicked < 600_000_000L;
                hexClicked = edit ? 0 : now;
            }
            super.beI(release); // ends the gesture
            if (edit) {
                drf.EO().asyncExec(() -> {
                    try {
                        if (!L_()) editHex();
                    } catch (Throwable t) {
                        RgbColorPicker.log("opening the hex editor failed", t);
                    }
                });
            }
        }

        @Override
        public void unz() {
            try {
                finish();
            } catch (Throwable t) {
                RgbColorPicker.log("ending the drag failed", t);
            }
            super.unz();
        }

        /** Cancelled (Escape): the colour as it was. */
        @Override
        public void MgQ() {
            if (drag == this && picking && before != null) {
                try {
                    palette.Gef(before);
                } catch (Throwable t) {
                    RgbColorPicker.log("cancelling failed", t);
                }
            }
            super.MgQ();
        }

        /** The text cursor over the code. */
        @Override
        public VcC Gef(double x, double y, eqw keys) {
            return onHex && !picking ? drf.DIi : super.Gef(x, y, keys);
        }

        /** Asks for the mouse moves while held. */
        @Override
        public boolean jC_() { return true; }
    }
}
