package io.github.badwor7h.stripsilence;

import bitwig.obf.CNg; // a boolean value
import bitwig.obf.MNh; // a value change event
import bitwig.obf.NVD; // a value listener
import bitwig.obf.Qsn; // a label's own width
import bitwig.obf.SBo; // a number value
import bitwig.obf.Xyf; // Bitwig's standard control sizes
import bitwig.obf.dAW; // a checkbox
import bitwig.obf.dBz; // a button
import bitwig.obf.dPX; // a number formatter: number to text and back
import bitwig.obf.dPc; // a number field
import bitwig.obf.dPg; // how a number field shows its value, part by part
import bitwig.obf.dPn; // Bitwig's value box inside displays
import bitwig.obf.dXL; // a layout box: a row or a column
import bitwig.obf.dYZ; // a separator line
import bitwig.obf.doV; // a box around a widget
import bitwig.obf.drf; // the application
import bitwig.obf.dvv; // Bitwig's modal dialog
import bitwig.obf.dwF; // a widget
import bitwig.obf.dwy; // a label
import bitwig.obf.dxu; // something with a tooltip
import bitwig.obf.ekS; // a colour from the theme
import bitwig.obf.eld; // a font from the theme
import com.bitwig.flt.widget.core.timeline.TtQ; // Bitwig's Onset Sensitivity control
import io.github.badwor7h.stripsilence.SilenceDetector.Params;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The Strip Silence popup, built from Bitwig's own widgets: the chart of the selected
 * audio with the threshold line, the other detection values, Fades with a length, and Close gaps. The
 * values start from what the audio measures ({@link Material#auto}); OK runs the edit with them.
 */
final class StripSilenceDialog extends dvv {
    /** What OK does with the chosen settings. */
    interface OnOk {
        void run(Params params, boolean closeGaps, boolean fades, double fadeMs);
    }

    private final boolean fromTracks;
    private final Material material;
    private final OnOk onOk;
    private final Runnable onBounce;
    private Chart chart;
    private List<List<Plan.Span>> silent; // what the current settings remove; null until the audio is read
    private Material.Summary summary;
    private float[] levels; // the chart's curve, kept until its width changes
    private Params auto; // measured from the audio, once it's read
    private double window; // the measuring step in ms, not shown
    private boolean applying, touched; // values being filled in; changed by hand
    private final Num threshold, minSilence, minSound, pre, post, fadeMs;
    private final CNg fades, closeGaps;
    private dXL buttons;

    StripSilenceDialog(boolean fromTracks, Material material, OnOk onOk, Runnable onBounce) {
        super();
        this.fromTracks = fromTracks;
        this.material = material;
        this.onOk = onOk;
        this.onBounce = onBounce;
        threshold = new Num(-50, -96, 0);
        minSilence = new Num(150, 0, 10000);
        minSound = new Num(20, 0, 10000);
        pre = new Num(10, 0, 2000);
        post = new Num(80, 0, 5000);
        fadeMs = new Num(Prefs.fadeMs(), 0.5, 1000); // Bitwig's own fade length
        fades = new CNg(Prefs.fadesOn()); // Bitwig's own anti-click fade setting
        closeGaps = new CNg(Prefs.closeGaps());
        for (Num n : new Num[] {threshold, minSilence, minSound, pre, post}) n.onEdit = this::edited;
        apply(FALLBACK);
        XhI(); // set the dialog up
        a_(Chart.size(WIDTH, WIDTH, true)); // room for the chart
        H_();
        neH(fromTracks ? "Strip Silence on Tracks" : "Strip Silence"); // its title
        Bqd(true);
        Ml2(true);
    }

    // --- values ---

    /** Shown until the audio is read, and kept when there's nothing to measure. */
    private static final Params FALLBACK = new Params(-50, 6, 250, 20, 10, 100, 10);

    private void apply(Params v) {
        window = v.windowMs();
        applying = true;
        try {
            threshold.setDoubleValue(v.thresholdDb());
            minSilence.setDoubleValue(v.minSilenceMs());
            minSound.setDoubleValue(v.minSoundMs());
            pre.setDoubleValue(v.preMs());
            post.setDoubleValue(v.postMs());
        } finally {
            applying = false;
        }
        refresh();
    }

    /** A value was changed by hand. */
    private void edited() {
        if (applying) return;
        touched = true;
        refresh();
    }

    private Params params() {
        return new Params(threshold.getDoubleValue(), 6, minSilence.getDoubleValue(), minSound.getDoubleValue(),
                pre.getDoubleValue(), post.getDoubleValue(), window);
    }

    // --- the audio ---

    /** Reads the audio in the background, then fills in the chart and the values. */
    void read() {
        Thread t = new Thread(() -> {
            try {
                long began = System.nanoTime();
                material.load();
                Params measured = material.auto();
                Log.log("audio read in " + (System.nanoTime() - began) / 1_000_000 + " ms, auto " + measured + ", unreadable " + material.unreadable());
                drf.EO().asyncExec(() -> ready(measured)); // on Bitwig's UI thread
            } catch (Throwable e) {
                Log.log("reading the audio failed", e);
            }
        }, "Strip Silence audio");
        t.setDaemon(true);
        t.start();
    }

    private void ready(Params measured) {
        try {
            if (auto == null) auto = measured;
            if (auto != null && !touched) apply(auto);
            else refresh();
        } catch (Throwable e) {
            Log.log("showing the audio failed", e);
        }
    }

    private void refresh() {
        try {
            if (material.loaded()) {
                silent = material.silent(params());
                summary = material.summary(silent);
            }
            if (chart != null) chart.changed();
        } catch (Throwable e) {
            Log.log("working out the silence failed", e);
        }
    }

    private final Chart.Model model = new Chart.Model() {
        @Override public double threshold() { return threshold.getDoubleValue(); }
        @Override public void threshold(double db) { threshold.setDoubleValue(db); }
        @Override public void reset() { apply(auto != null ? auto : FALLBACK); }
        @Override public double[] borders() { return material.borders(); }
        @Override public boolean[] removed(int columns) { return material.removed(silent, columns); }
        @Override public float[] levels(int columns) {
            if (silent == null || !material.anyReadable()) return null;
            if (levels == null || levels.length != columns) levels = material.levels(columns);
            return levels;
        }
        @Override public String text() {
            if (silent == null) return "Reading audio…";
            if (!material.anyReadable()) return "Can't read " + String.join(", ", material.unreadable()); // a missing file
            if (summary.silentParts() == 0) return "No silence found";
            return "Removes " + summary.silentParts() + (summary.silentParts() == 1 ? " part, " : " parts, ")
                + time(summary.removedSeconds()) + " of " + time(summary.totalSeconds());
        }
    };

    private static String time(double seconds) {
        return seconds < 60 ? String.format(Locale.ROOT, "%.1f s", seconds)
            : String.format(Locale.ROOT, "%d:%02d", Math.round(seconds) / 60, Math.round(seconds) % 60);
    }

    // --- layout ---

    /** Lays out the dialog's content. */
    @Override
    public void sCA(dXL root) {
        dXL outer = dXL.unz(0); // a column

        // The title row and the chart, as Bitwig builds its Onset Sensitivity control (TtQ)
        dwy name = title("Silent below");
        name.a_(Qsn.beI());
        dPn level = dPn.beI(threshold); // Bitwig's value box: drag, or double-click to type
        level.beI(new Unit("dB", 1, 0.25)); // how it reads and shows the value
        level.af(false);
        level.BBg("Inside Display"); // its style
        level.zzi(wrapped("Anything quieter than this counts as silence. Drag the line in the chart. Double-click the chart to go back to the values measured from the audio."));
        outer.IvP(TtQ.beI(name, level));
        List<Integer> bounce = material.bounceable();
        if (!bounce.isEmpty() && bounce.size() == material.clips.size()) {
            outer.IvP(unreadable()); // nothing to show: the way out instead
        } else {
            chart = Chart.create(model, WIDTH, WIDTH, 110);
            outer.IvP(chart.boxed());
            if (!bounce.isEmpty()) {
                outer.sCA(6L);
                dXL warning = row(8);
                warning.beI(title(bounce.size() == 1 ? "1 clip is " + material.formats() + " and stays as it is."
                    : bounce.size() + " clips are " + material.formats() + " and stay as they are."), 0.0f);
                warning.ocs();
                warning.beI(bounceButton(), 0.0f);
                outer.IvP(warning);
                outer.sCA(4L);
            }
        }
        outer.sCA(4L);
        outer.IvP(note("The audio file's own peak level: clip gain and effects don't change it."));
        outer.sCA(12L);

        outer.IvP(pair(
            valueRow("Min silence", field(minSilence, new Unit("ms", 0, 5)), "Only quiet gaps at least this long are removed. Raise it to keep notes or words that are close together in one piece."),
            valueRow("Min sound", field(minSound, new Unit("ms", 0, 2)), "Sounds shorter than this are ignored, like clicks. Lower it if short notes disappear.")));
        outer.sCA(6L);
        outer.IvP(pair(
            valueRow("Keep before", field(pre, new Unit("ms", 0, 1)), "Extra time kept before each sound, so attacks aren't cut."),
            valueRow("Keep after", field(post, new Unit("ms", 0, 5)), "Extra time kept after each sound, so release tails aren't cut.")));

        outer.sCA(12L);
        outer.IvP(dYZ.IKw()); // a horizontal separator
        outer.sCA(12L);

        dXL fadeRow = row(8);
        fadeRow.beI(tip(dAW.beI("Fades", fades), "A short fade-in and fade-out on every kept part, so the cuts don't click."), 0.0f); // a checkbox with its label
        fadeRow.ocs(); // stretchable space
        fadeRow.beI(field(fadeMs, new Unit("ms", 1, 0.5)), 0.0f);
        outer.IvP(fadeRow);
        outer.sCA(4L);
        outer.IvP(note("Starts from Bitwig's own anti-click fade setting and length."));
        outer.sCA(10L);

        outer.IvP(tipped(dAW.beI("Close gaps", closeGaps), fromTracks ? "The track gets shorter by the silence removed." : "The clip then plays without the pauses."));
        outer.sCA(4L);
        outer.IvP(note(fromTracks ? "Removes the silent time: later clips on the track move left."
                                 : "Slides the kept parts together inside each clip."));
        outer.sCA(12L);
        outer.IvP(dYZ.IKw());
        outer.sCA(12L);
        buttons = dXL.BBg(8);
        outer.IvP(buttons);
        root.IvP(outer);
    }

    /** A setting's name, in the theme's light text, so the notes read as secondary. */
    private dwy title(String text) {
        dwy label = dwy.LYs(text);
        label.sCA((ekS) mum().fBD());
        return label;
    }

    private static final long WIDTH = 400, HALF = 185; // layout units

    /** A row whose children are centred vertically, as Bitwig's own rows are. */
    private static dXL row(int gap) {
        dXL row = dXL.BBg(gap);
        row.unz(0.5f);
        return row;
    }

    /** In place of the chart when no clip can be read: why, and Bitwig's Bounce in Place. */
    private dwF unreadable() {
        dXL column = dXL.unz(0);
        column.unz(0.5f); // children centred across
        column.ocs();
        column.beI(title(material.formats() + " can't be read. Bounce to WAV first:"), 0.0f);
        column.sCA(8L);
        column.beI(bounceButton(), 0.0f);
        column.ocs();
        doV box = doV.beI(column, 0, 0, 0, 0);
        box.unz((ekS) mum().pUD()); // the chart's background
        box.a_(Chart.size(WIDTH, WIDTH, true));
        box.Gef(Chart.size(110, 110, false));
        return box;
    }

    /** Bitwig's Bounce in Place, with its own icon; the popup opens again with the result. */
    private dBz bounceButton() {
        dBz b = dBz.beI("Bounce in Place", (Runnable) () -> {
            BCC(); // Cancel: close
            drf.EO().asyncExec(onBounce); // once the popup is gone
        });
        b.byf("action/bounce_in_place.svg"); // its icon
        b.Gef(Xyf.Gef); // Bitwig's standard control height
        b.zzi(wrapped("Bitwig's own Bounce in Place on what can't be read here. This window opens again with the bounced audio."));
        return b;
    }

    /** Two settings side by side, each taking half the width. */
    private static dXL pair(dXL left, dXL right) {
        dXL row = row(0);
        left.a_(Chart.size(HALF, HALF, true));
        right.a_(Chart.size(HALF, HALF, true));
        row.beI(left, 1.0f);
        row.sCA(WIDTH - 2 * HALF);
        row.beI(right, 1.0f);
        return row;
    }

    /** Bitwig's own tooltip on a control. */
    private static <W extends dwF> W tip(W widget, String text) {
        try { if (widget instanceof dxu w) w.zzi(wrapped(text)); } catch (Throwable t) { Log.log("tooltip unavailable: " + t); }
        return widget;
    }

    /** A tooltip on something that shows none itself (a label): on a row around it, only as wide as it is. */
    private static dXL tipped(dwF widget, String text) {
        dXL row = row(0);
        row.beI(widget, 0.0f);
        return tip(row, text);
    }

    /** Even lines of at most about 48 characters: Bitwig keeps a blank edge beside text it wraps itself. */
    static String wrapped(String text) {
        int lines = (text.length() + 47) / 48;
        if (lines < 2) return text;
        int aim = text.length() / lines + 4;
        StringBuilder out = new StringBuilder();
        int line = 0;
        for (String word : text.split(" ")) {
            if (line > 0 && line + 1 + word.length() > aim) { out.append('\n'); line = 0; }
            else if (line > 0) { out.append(' '); line++; }
            out.append(word);
            line += word.length();
        }
        return out.toString();
    }

    /**
     * A line of explanation under a setting, styled as Bitwig's track headers style their "Sends"
     * label: the theme's small font and its quieter text colour.
     */
    private dwy note(String text) {
        dwy label = dwy.LYs(text);
        label.beI((eld) MXz().Bqk()); // the theme's small font
        label.sCA((ekS) mum().dYz()); // its subtle light text
        return label;
    }

    private dXL valueRow(String label, dPc field, String tip) {
        dXL row = row(8);
        row.beI(tipped(title(label), tip), 0.0f);
        row.ocs(); // fields line up on the right
        row.beI(tip(field, tip), 0.0f);
        return row;
    }

    private static dPc field(Num value, Unit unit) {
        dPc f = dPc.yAy(); // a plain number field
        f.sCA(value); // its value
        f.beI(new Parts(unit, value)); // how it shows the value
        f.MgQ(unit.jD_()); // the formatter for typing
        return f;
    }

    /** Adds the buttons: right-aligned OK and Cancel, as in Bitwig's dialogs. */
    @Override
    public void beI(dXL root) {
        dXL row = buttons != null ? buttons : root;
        row.ocs(); // stretchable space
        ymo(row); // Bitwig's standard dialog buttons
        Bqk(row);
        Anf(row);
        byf(row);
        unz(row);
        BBg(row);
        scr(row);
        MgQ(row);
    }

    /** OK: closes the popup, then runs the edit. */
    @Override
    public void ke_() {
        if (!material.loaded()) { // OK before the audio was read
            material.load();
            ready(material.auto());
        }
        Params p = params();
        boolean gaps = closeGaps.getBoolValue(), fade = fades.getBoolValue();
        double ms = fadeMs.getDoubleValue();
        Prefs.closeGaps(gaps);
        super.ke_(); // close
        drf.EO().asyncExec(() -> onOk.run(p, gaps, fade, ms)); // once Bitwig has handled the click
    }

    // --- values and formatting ---

    /** Formats and parses a value with its unit ("-50.0 dB", "150 ms"). */
    static final class Unit implements dPX {
        final String unit;
        final int decimals;
        final double step;

        Unit(String unit, int decimals, double step) {
            this.unit = unit;
            this.decimals = decimals;
            this.step = step;
        }

        @Override
        public String beI(double v) { // format
            return String.format(Locale.ROOT, "%." + decimals + "f %s", v, unit);
        }

        @Override
        public String beI(double v, boolean a, boolean b) {
            return beI(v);
        }

        @Override
        public double beI(String text, double old) { // parse
            try {
                String t = text.replace(unit, "").replace(",", ".").trim();
                double v = Double.parseDouble(t);
                return Double.isFinite(v) ? v : old;
            } catch (Throwable e) {
                return old;
            }
        }
    }

    /** A field's text: one part, the value with its unit. */
    static final class Parts implements dPg {
        private final Unit unit;
        private final String widest;

        Parts(Unit unit, Num value) {
            this.unit = unit;
            String a = unit.beI(value.min), b = unit.beI(value.max);
            this.widest = a.length() >= b.length() ? a : b;
        }

        @Override public int beI() { return 1; } // number of parts
        @Override public String beI(int part) { return part == 0 ? "value" : null; } // a part's name
        @Override public String beI(double v, int part) { return part == 0 ? unit.beI(v) : null; } // its text
        @Override public double Gef(int part) { return part == 0 ? unit.step : 0.0; } // its drag step
        @Override public String sCA(int part) { return part == 0 ? widest : null; } // its widest text
    }

    /** A number value for a field, clamped to its range; a change made by hand reports an edit. */
    static final class Num implements SBo {
        private final List<NVD> listeners = new CopyOnWriteArrayList<>();
        final double min, max;
        private volatile double value;
        Runnable onEdit;

        Num(double value, double min, double max) {
            this.min = min;
            this.max = max;
            this.value = clamp(value);
        }

        private double clamp(double x) {
            return Math.max(min, Math.min(max, x));
        }

        private void set(double x) {
            double old = value, n = clamp(x);
            value = n;
            if (Double.compare(old, n) != 0) {
                MNh event = new MNh(this, old, n); // a value change
                for (NVD l : listeners) {
                    try { l.eventOccurred(event); } catch (Throwable ignored) { }
                }
                if (onEdit != null) onEdit.run();
            }
        }

        @Override public Object getValue() { return value; }
        @Override public boolean isSettable() { return true; }
        @Override public void setValue(Object o) { if (o instanceof Number n) set(n.doubleValue()); }
        @Override public boolean isObservable() { return true; }
        @Override public Number getMinValue() { return min; }
        @Override public Number getMaxValue() { return max; }
        @Override public int getIntegerValue() { return (int) Math.round(value); }
        @Override public long getLongValue() { return Math.round(value); }
        @Override public double getDoubleValue() { return value; }
        @Override public void setIntegerValue(int x) { set(x); }
        @Override public void setLongValue(long x) { set(x); }
        @Override public void setFloatValue(float x) { set(x); }
        @Override public void setDoubleValue(double x) { set(x); }
        @Override public void addListener(NVD l) { if (l != null) listeners.add(l); }
        @Override public void removeListener(NVD l) { listeners.remove(l); }
    }
}
