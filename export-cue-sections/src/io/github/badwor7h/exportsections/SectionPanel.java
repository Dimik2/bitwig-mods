package io.github.badwor7h.exportsections;

import bitwig.obf.Jvy; // a cue marker (an arranger event: start ie(), section end oiY(), name beI(), fixed tempo cOZ())
import bitwig.obf.aH; // the global track's cue marker collection
import bitwig.obf.cjx; // a size in layout units
import bitwig.obf.dBz; // a button
import bitwig.obf.dPc; // a number field
import bitwig.obf.dXL; // a column or row of widgets
import bitwig.obf.doV; // a padded box that can have a background
import bitwig.obf.dwF; // a widget
import bitwig.obf.dwy; // a label
import bitwig.obf.eg; // a tempo map: beI(beats) seconds, Gef(seconds) beats
import bitwig.obf.ekS; // a colour a widget can take
import bitwig.obf.spA; // an arranger lane
import com.bitwig.flt.document.core.master.CmH; // the project document

import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.stream.Stream;

/**
 * The mod's part of the Export Audio dialog, inside Bitwig's black Time Range box:
 *
 *   From / To                                       (Bitwig's, dimmed while Cue Sections is on)
 *   [ Arrangement ] [ Loop Region ] [ Cue Sections ]
 *   [ Length | Position ]  [ Seconds | Bars ]
 *   ⚑ Intro
 *        0.000              12.000
 *
 * To shows the next cue marker (or the arrangement's end), dimmed; dragging or typing it makes the
 * row custom, and a right-click sets it back. Skips, custom ends (kept in seconds) and both switches are
 * remembered by cue name.
 */
final class SectionPanel {
    private static final String KEY_ON = "enabled";
    private static final String KEY_OLD_MODE = "end_mode"; // 0.4/0.5: one End by choice for all rows
    private static final String HOVER_STYLE = "Hover Icon button"; // Bitwig's frameless, lit-on-hover button
    private static final long NAME_MIN_WIDTH = 40L;
    private static final long SCROLL_MIN = 100L; // about two cues, in layout units
    private static final double MIN_SECONDS = 0.001; // a To at or before From would export nothing
    private static final String LENGTH_TIP = "Length: \"From\" is 0 at each cue marker, \"To\" is how long the section is.";
    private static final String SECONDS_TIP = "Seconds: show \"From\" and \"To\" in seconds.";
    private static final String BARS_TIP = "Bars: show \"From\" and \"To\" as bars.beats.sixteenths.ticks.";
    private static final String TO_TIP = "Where the section ends. Dimmed: at the next cue marker.\nDrag or type to set your own.\nRight-click to reset to Next Cue Marker";
    private static final String FROM_TIP = "Where the section starts: at its cue marker.\nRead-only.";
    private static final String POSITION_TIP = "Position: \"From\" and \"To\" are where the section starts and ends in the project.";

    /** One section row. */
    static final class Row {
        final Jvy cue;
        final String name;      // shown, as Bitwig names the cue
        final String fileName;  // safe and unique, for file names
        final double start;     // beats
        final double nextEnd;   // beats: next cue or arrangement end
        final double nextSeconds;
        final Toggle tick;
        volatile boolean custom;
        volatile double customSeconds;
        final Num toSec = new Num(0.0, 1.0e7, 1.0);    // To: the next cue until edited, then the custom end
        final Num toBars = new Num(0.0, 1.0e7, 1.0);
        final Num fromSec = new Num(0.0, 1.0e7, 0.0);  // read-only
        final Num fromBars = new Num(0.0, 1.0e7, 0.0);
        dPc fromSecField, fromBarsField, toSecField, toBarsField;
        dBz icon;
        ekS colour;
        dBz nameLabel;
        dXL values; // line 2: From · To, faded as a whole while the section is skipped

        Row(Jvy cue, String name, String fileName, double start, double nextEnd, double nextSeconds,
            boolean ticked, boolean custom, double customSeconds) {
            this.cue = cue;
            this.name = name;
            this.fileName = fileName;
            this.start = start;
            this.nextEnd = nextEnd;
            this.nextSeconds = nextSeconds;
            this.tick = new Toggle(ticked);
            this.custom = custom;
            this.customSeconds = customSeconds;
        }
    }

    final CmH document;
    final List<Row> rows = new ArrayList<>();
    private final Toggle on;
    static final String FROM_CUE = "Length";
    static final String FROM_START = "Position";
    private static final String KEY_COUNT = "count_from";
    private final Choice counting;
    static final String UNIT_SECONDS = "Seconds";
    static final String UNIT_BARS = "Bars";
    private static final String KEY_UNIT = "unit";
    private final Choice units; // one unit for every cue
    private boolean syncing;
    private eg tempo;
    private dwF fromTo;
    private dwF cueBlock;
    private dwF context;
    private dwy count; // 9 of 12 sections will be exported

    SectionPanel(CmH document) {
        this.document = document;
        bml.api.Settings store = ExportSections.MOD.settings();
        this.on = new Toggle(store.getBoolean(KEY_ON, false));
        this.on.sticky = true;
        this.counting = new Choice(FROM_START.equals(store.get(KEY_COUNT, FROM_CUE)) ? FROM_START : FROM_CUE);
        this.units = new Choice(UNIT_BARS.equals(store.get(KEY_UNIT, UNIT_SECONDS)) ? UNIT_BARS : UNIT_SECONDS);
        readCues(store);
    }

    boolean enabled() {
        return on.getBoolValue();
    }

    /** Arrangement or Loop Region was clicked: they set From / To, so the sections are off. */
    void useBitwigRange() {
        on.force(false);
    }

    private boolean bars() {
        return UNIT_BARS.equals(units.getValue());
    }

    boolean fromStart() {
        return FROM_START.equals(counting.getValue());
    }

    /** Seconds from the project start at a position in beats. */
    double secondsAt(double beats) {
        return tempo == null ? beats / 2.0 : tempo.beI(beats);
    }

    eg tempo() {
        return tempo;
    }

    /** Where a row's section ends, in beats. */
    double end(Row r) {
        return r.custom ? customEnd(r) : r.nextEnd;
    }

    // ---------- cue markers ----------

    private void readCues(bml.api.Settings store) {
        boolean oldCustom = "Custom".equals(store.get(KEY_OLD_MODE, "Next Section"));
        List<Jvy> cues = cues(document);
        cues.sort(Comparator.comparingDouble(c -> {
            try { return c.ie(); } catch (Throwable t) { return Double.POSITIVE_INFINITY; }
        }));
        List<String> names = new ArrayList<>();
        for (Jvy c : cues) names.add(name(c));
        List<String> files = Sections.uniqueNames(names);
        for (int i = 0; i < cues.size(); i++) {
            Jvy c = cues.get(i);
            try {
                if (tempo == null) tempo = tempoMap(c);
                double start = c.ie();
                double end = c.oiY();
                double seconds = tempo != null ? tempo.beI(end) - tempo.beI(start) : Double.NaN;
                String key = files.get(i);
                boolean ticked = store.getBoolean("tick:" + key, true);
                String saved = store.get("len:" + key, null);
                boolean custom = store.getBoolean("custom:" + key, oldCustom && saved != null);
                double length = Math.max(MIN_SECONDS, parse(saved, Double.isFinite(seconds) && seconds > 0 ? seconds : 10.0));
                rows.add(new Row(c, names.get(i), key, start, end, seconds, ticked, custom, length));
                ExportSections.log("cue " + i + ": '" + names.get(i) + "' start=" + start + " end=" + end + " seconds=" + seconds + " custom=" + custom);
            } catch (Throwable t) {
                ExportSections.log("could not read cue marker " + i, t);
            }
        }
    }

    /**
     * Seconds <-> beats along the project's tempo, automation included. The cue's own map (cOZ) is a
     * fixed tempo: with tempo automation a length typed in seconds came out wrong (6 s exported as 5 s).
     */
    private eg tempoMap(Jvy cue) {
        try {
            if (document instanceof com.bitwig.flt.document.core.iface.bMt project) {
                eg map = new bitwig.obf.cR(project); // Bitwig's tempo map that reads the tempo automation
                ExportSections.log("tempo map: follows the tempo automation");
                return map;
            }
        } catch (Throwable t) {
            ExportSections.log("could not read the tempo automation; using the cue's fixed tempo", t);
        }
        return cue.cOZ();
    }

    private static double parse(String s, double fallback) {
        if (s == null) return fallback;
        try { return Double.parseDouble(s); } catch (Throwable t) { return fallback; }
    }

    private static String name(Jvy cue) {
        try {
            String n = cue.beI();
            return n == null || n.isBlank() ? "Section" : n;
        } catch (Throwable t) {
            return "Section";
        }
    }

    /**
     * The project's cue markers: the global track's cue marker collection (what the Project Panel lists),
     * with the global track's arranger lane as a fallback.
     */
    static List<Jvy> cues(CmH document) {
        List<Jvy> out = new ArrayList<>();
        if (document == null) {
            ExportSections.log("no project for the dialog");
            return out;
        }
        IdentityHashMap<Object, Boolean> seen = new IdentityHashMap<>();
        try {
            aH collection = document.jPe().juy(); // global track → its cue markers
            List<?> events = collection.beI();
            for (Object e : events) {
                if (e instanceof Jvy cue && seen.put(cue, Boolean.TRUE) == null) out.add(cue);
            }
            ExportSections.log("cue collection: " + events.size() + " events, " + out.size() + " cue markers");
        } catch (Throwable t) {
            ExportSections.log("could not read the cue collection", t);
        }
        if (out.isEmpty()) {
            try {
                spA lane = document.jPe().fpX().bU_(); // global track → its tracks node → arranger lane
                int all = 0;
                try (Stream<?> events = lane.IKw()) {
                    java.util.Iterator<?> it = events.iterator();
                    while (it.hasNext()) {
                        Object e = it.next();
                        all++;
                        if (e instanceof Jvy cue && seen.put(cue, Boolean.TRUE) == null) out.add(cue);
                        else if (all <= 5) ExportSections.log("lane event: " + (e == null ? "null" : e.getClass().getName()));
                    }
                }
                ExportSections.log("global lane: " + all + " events, " + out.size() + " cue markers");
            } catch (Throwable t) {
                ExportSections.log("could not read the global lane", t);
            }
        }
        return out;
    }

    // ---------- units ----------

    /**
     * The project's time signature, as the Export dialog's own From/To fields read it (the transport's
     * time base: signature changes included). 4/4 if it can't be read.
     */
    private Sections.Meter meter() {
        try {
            bitwig.obf.fJ time = ((com.bitwig.flt.document.core.iface.bMt) document).vNR().MgQ().VNw();
            Sections.Meter m = new Sections.Meter() {
                public int numerator(double p) { return bitwig.obf.bMt.byf(time.beI(p)); } // packed signature → numerator
                public int denominator(double p) { return bitwig.obf.bMt.Heb(time.beI(p)); } // → denominator
            };
            for (Row r : rows) {
                ExportSections.log("time signature at '" + r.name + "': " + m.numerator(r.start) + "/" + m.denominator(r.start));
            }
            return m;
        } catch (Throwable t) {
            ExportSections.log("could not read the time signature; Bars assume 4/4", t);
            return Sections.Meter.FOUR_FOUR;
        }
    }

    /** Seconds from the cue's start to `beats` after it, through the project's tempo. */
    double beatsToSeconds(Row r, double beats) {
        if (tempo == null) return beats / 2.0; // 120 BPM if there's no tempo map (logged)
        return tempo.beI(r.start + beats) - tempo.beI(r.start);
    }

    /** Beats from the cue's start to `seconds` after it. */
    double secondsToBeats(Row r, double seconds) {
        if (tempo == null) return seconds * 2.0;
        return tempo.Gef(tempo.beI(r.start) + seconds) - r.start;
    }

    /** The end of a Custom section, in beats. */
    double customEnd(Row r) {
        return r.start + secondsToBeats(r, r.customSeconds);
    }


    /** Puts a row's From / To into its fields' values, counted from the cue or from the project start. */
    private void fill(Row r) {
        syncing = true;
        try {
            boolean abs = fromStart();
            double startSec = abs ? secondsAt(r.start) : 0.0;
            double startBeats = abs ? r.start : 0.0;
            double nextSec = Double.isFinite(r.nextSeconds) ? r.nextSeconds : 0.0;
            r.fromSec.set(startSec);
            r.fromBars.set(startBeats);
            r.toSec.set(startSec + (r.custom ? r.customSeconds : nextSec));
            r.toBars.set(startBeats + (r.custom ? secondsToBeats(r, r.customSeconds) : r.nextEnd - r.start));
        } finally {
            syncing = false;
        }
    }

    /** A To value as typed or dragged (in the current counting) → the section's length in seconds. */
    private double lengthFromSeconds(Row r, double v) {
        return Math.max(MIN_SECONDS, fromStart() ? v - secondsAt(r.start) : v);
    }

    private double lengthFromBeats(Row r, double v) {
        return Math.max(MIN_SECONDS, beatsToSeconds(r, fromStart() ? v - r.start : v));
    }

    // ---------- widgets ----------

    /** Bitwig's From / To block in the Time Range box. */
    void fromTo(dwF block) {
        fromTo = block;
    }

    /**
     * Bitwig's button row in the Time Range box: Arrangement, Loop Region, then the mod's Cue Sections,
     * a toggle (orange while on, as the format buttons). Arrangement and Loop Region only set From / To.
     */
    void addButton(dXL buttonRow) {
        bitwig.obf.dBC button = bitwig.obf.dBC.Gef(on);
        try {
            button.BBg("Cue Sections");
            button.byf("action/insert_cue_marker_here.svg"); // the Project Panel's Arranger Cue Markers icon
            button.Gef(bitwig.obf.Xyf.Gef); // as tall as Arrangement / Loop Region
        } catch (Throwable t) {
            ExportSections.log("could not set up the Cue Sections button", t);
        }
        buttonRow.IvP(button);
    }

    /**
     * Bitwig is adding the Arrangement / Loop Region / Cue Sections row to the black Time Range column:
     * add it, then the section list under it, in the same black box (shown only while Cue Sections is on).
     */
    void addList(dXL column, dwF bitwigButtons) {
        context = column;
        column.IvP(bitwigButtons);
        dXL list = dXL.unz(3);
        dwF top = null; // the switches' row
        if (!rows.isEmpty()) {
            // Two switches side by side, each half the width: how to count, and in which unit.
            bitwig.obf.dDc counts = bitwig.obf.dDc.beI(counting, new Object[] {FROM_CUE, FROM_START});
            tooltip(counts, LENGTH_TIP + "\n" + POSITION_TIP);
            segmentTips(counts, new String[] {LENGTH_TIP, POSITION_TIP});
            bitwig.obf.dDc unitSwitch = bitwig.obf.dDc.beI(units, new Object[] {UNIT_SECONDS, UNIT_BARS});
            tooltip(unitSwitch, SECONDS_TIP + "\n" + BARS_TIP);
            segmentTips(unitSwitch, new String[] {SECONDS_TIP, BARS_TIP});
            dXL switches = dXL.BBg(2); // as Bitwig's Arrangement / Loop Region row: gap 2 ...
            switches.beI(counts, 1.0f);
            switches.beI(unitSwitch, 1.0f);
            top = doV.sCA(switches, 3);  // ... and padding 3, so both rows line up edge to edge
            units.onChange = () -> { refresh(); save(); };
            counting.onChange = () -> {
                save();
                for (Row r : rows) fill(r);
            };
        }
        list.IvP(buildList(column));
        if (!rows.isEmpty()) {
            // Under the scroll view, so it stays at the bottom of the black box.
            count = quiet(column, "");
            list.IvP(count);
        }
        // Bitwig's From / To padding; the black comes from the tile around it.
        doV box = doV.beI(list, 5, 5, 3, 3);
        dXL block = dXL.unz(0);
        if (top != null) block.IvP(top);
        block.IvP(box);
        // Black, with Bitwig's own tile frame, square at the top: it continues
        // Bitwig's From / To + buttons tile above it as one tile.
        doV tile = doV.sCA(block, 0);
        try {
            tile.unz((ekS) column.mum().jao()); // the same black as Bitwig's button row
            tile.beI(column.EO().PJ3().beI(joinedTop())); // Bitwig's tile frame: rounded except the top, which joins Bitwig's tile
        } catch (Throwable t) {
            ExportSections.log("could not style the section tile", t);
        }
        cueBlock = tile;
        column.IvP(tile);
        on.onChange = () -> { save(); refresh(); };
        refresh();
        ExportSections.log("panel " + ExportSections.VERSION + " added: " + rows.size() + " sections, on=" + enabled());
    }

    /**
     * The corners Bitwig's tile frame keeps square: the ones that join something (here the tile above).
     * Its corner enum, dKz, is an enum only at run time.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static java.util.EnumSet joinedTop() {
        Class c = bitwig.obf.dKz.class;
        return java.util.EnumSet.of(Enum.valueOf(c, "TOP_LEFT"), Enum.valueOf(c, "TOP_RIGHT"));
    }

    private dwF buildList(dwF ctx) {
        dXL list = dXL.unz(3);
        if (rows.isEmpty()) {
            dXL line = dXL.BBg(0); // stretches, so the tile is as wide as Bitwig's above it
            line.IvP(quiet(ctx, "No cue markers in this project"));
            line.ocs();
            list.IvP(line);
            return list;
        }
        Sections.Meter meter = meter();
        // Widest whole numbers in either counting: the field is no wider than these digits need.
        double maxBeats = 1, maxSec = 1;
        for (Row r : rows) {
            maxBeats = Math.max(maxBeats, Math.max(r.nextEnd, r.start + secondsToBeats(r, r.customSeconds)));
            maxSec = Math.max(maxSec, secondsAt(Math.max(r.nextEnd, r.start + secondsToBeats(r, r.customSeconds))));
        }
        int secDigits = Integer.toString((int) Math.floor(maxSec)).length();
        int barDigits = Integer.toString(Sections.splitBars(0, maxBeats, meter)[0] + 1).length();
        Formats.Seconds sec = new Formats.Seconds(secDigits);
        for (Row r : rows) {
            Formats.Bars bars = new Formats.Bars(r.start, meter, barDigits, this::fromStart);
            dXL block = dXL.unz(1);

            // Line 1: cue icon (its colour; click to skip) · name (shortens with "...")
            dXL top = dXL.BBg(2);
            // The cue icon as Bitwig's own frameless "Hover Icon button" (as its browser / close buttons).
            dBz iconBox = dBz.cdX();
            r.colour = cueColour(r.cue);
            try {
                iconBox.byf("action/insert_cue_marker_here.svg");
                iconBox.mEL(HOVER_STYLE);
                iconBox.a_(bitwig.obf.NKg.beI());
                iconBox.sCA(() -> toggle(r));
            } catch (Throwable t) {
                ExportSections.log("could not set up a cue icon", t);
            }
            r.icon = iconBox;
            rowTip(r, iconBox);
            top.IvP(iconBox);
            top.sCA(2L);
            // The name, clickable the same way: a frameless text button that can shrink with the dialog.
            dBz nameLabel = dBz.wLf(r.name);
            dXL nameColumn = dXL.unz(0);
            try {
                nameLabel.mEL(HOVER_STYLE);
                nameLabel.a_(Size.fitShrinking(NAME_MIN_WIDTH)); // left, right after the icon
                nameLabel.sCA(() -> toggle(r));
                rowTip(r, nameLabel);
            } catch (Throwable t) {
                ExportSections.log("could not make a cue name clickable", t);
            }
            nameColumn.IvP(nameLabel);
            r.nameLabel = nameLabel;
            top.IvP(nameColumn);
            top.ocs();
            block.IvP(top);

            // Line 2, in Bitwig's two From / To columns: From (the cue, read-only) · To (right-click resets)
            r.fromSecField = field(r.fromSec, sec, sec, false);
            r.fromBarsField = field(r.fromBars, bars, bars, false);
            r.toSecField = field(r.toSec, sec, sec, true);
            r.toBarsField = field(r.toBars, bars, bars, true);
            dXL from = dXL.BBg(0);
            from.ocs(); // digits on the right of each column, as Bitwig's From / To
            from.IvP(r.fromSecField);
            from.IvP(r.fromBarsField);
            dXL to = dXL.BBg(0);
            to.ocs();
            to.IvP(r.toSecField);
            to.IvP(r.toBarsField);
            for (dPc f : new dPc[] {r.toSecField, r.toBarsField}) {
                ((LengthField) f).onRightClick = () -> reset(r);
            }
            dXL bottom = dXL.BBg(0);
            bottom.beI(from, 1.0f); // two equal columns, as Bitwig's From / To
            bottom.beI(to, 1.0f);
            r.values = bottom;
            block.IvP(bottom);
            list.IvP(block);

            fill(r);
            r.tick.onChange = () -> { if (!bulk) { refresh(); save(); } }; // repaint first, write settings after
            // Dragging or typing To makes the row custom. It's the same field either way, so a drag
            // that starts on the dimmed next-cue value keeps going (only the dimming changes).
            r.toSec.onEdit = () -> edited(r, lengthFromSeconds(r, r.toSec.get()));
            r.toBars.onEdit = () -> edited(r, lengthFromBeats(r, r.toBars.get()));
            // Fixed texts: Bitwig keeps the first text a tooltip shows, so it can't follow the row.
            tooltip(r.toSecField, TO_TIP);
            tooltip(r.toBarsField, TO_TIP);
            tooltip(r.fromSecField, FROM_TIP);
            tooltip(r.fromBarsField, FROM_TIP);
        }
        // As tall as the whole list; it gives way (and scrolls) only once the dialog has no more room.
        // dUf: the arrow-style scroll view (covers less of the values than the Tracks box's bar).
        try {
            bitwig.obf.dUf scroll = bitwig.obf.dUf.Gef(list);
            scroll.Gef(Size.content(SCROLL_MIN, () -> list.mL_().sCA));
            return scroll;
        } catch (Throwable t) {
            ExportSections.log("could not add a scroll view", t);
            return list;
        }
    }

    /** Right-click on a custom To: back to the next cue marker. */
    private void reset(Row r) {
        if (!r.custom) return;
        r.custom = false;
        fill(r);
        save();
        refresh();
    }

    /** To was dragged or typed: the row is custom from now on (same field, so a drag keeps going). */
    private void edited(Row r, double seconds) {
        if (syncing) return;
        boolean was = r.custom;
        r.custom = true;
        r.customSeconds = seconds;
        fill(r);
        save();
        if (!was) refresh();
    }

    private boolean bulk; // several ticks change at once: one refresh and save at the end

    /** Click: skip / bring back. Shift-click: only this one; again (when it's the only one): all. */
    private void toggle(Row r) {
        if (shiftHeld()) {
            boolean alone = r.tick.getBoolValue() && rows.stream().noneMatch(o -> o != r && o.tick.getBoolValue());
            bulk = true;
            try {
                for (Row o : rows) {
                    boolean v = alone || o == r;
                    paint(o, v);
                    skipLook(o, v);
                    o.tick.setBoolValue(v);
                }
            } finally {
                bulk = false;
            }
            refresh();
            save();
            return;
        }
        boolean v = !r.tick.getBoolValue();
        paint(r, v); // in the same frame as the click; the rest follows
        skipLook(r, v);
        r.tick.setBoolValue(v);
    }

    /** Bitwig's own modifier state (its window keeps it); true while Shift is held. */
    private static boolean shiftHeld() {
        try {
            bitwig.obf.drf app = bitwig.obf.drf.EO();
            return app != null && String.valueOf(app.K3()).contains("Shift");
        } catch (Throwable t) {
            ExportSections.log("could not read the modifier keys", t);
            return false;
        }
    }

    /**
     * No length: the next cue marker sits at the same place (most likely an accidental duplicate), or the
     * cue is at the arrangement's end. It exports nothing until its To is set.
     */
    private static boolean empty(Row r) {
        return !r.custom && r.nextEnd - r.start < 1.0e-6;
    }

    private void rowTip(Row r, dwF widget) {
        try {
            dwF.Gef(widget.FHC(), () -> empty(r)
                ? "No length: a duplicate cue marker, or the end.\nSet \"To\" to export it."
                : "Click: skip or bring back this section.\nShift-click: only this one (again: all).", false);
        } catch (Throwable t) {
            ExportSections.log("could not set a tooltip", t);
        }
    }

    private void paint(Row r, boolean ticked) {
        ticked = ticked && !empty(r); // an empty section looks skipped: it exports nothing
        try {
            ekS look = ticked ? r.colour : GREY;
            if (r.icon != null && look != null) r.icon.beI(look);
            if (r.nameLabel != null) r.nameLabel.sCA(ticked ? WHITE : NAME_GREY); // text colour
        } catch (Throwable t) {
            ExportSections.log("could not colour a cue", t);
        }
    }

    private static final ekS WHITE = colour("cue name", 235, 235, 235);
    private static final ekS NAME_GREY = colour("cue name skipped", 120, 120, 120);
    private static final ekS GREY = colour("cue skipped", 110, 110, 110);

    private static ekS colour(String name, int r, int g, int b) {
        try {
            return (ekS) bitwig.obf.egG.beI(name, bitwig.obf.SZB.beI(r, g, b));
        } catch (Throwable t) {
            return null;
        }
    }

    /** A cue marker's colour, as the arranger shows it. */
    private static ekS cueColour(Jvy cue) {
        try {
            bitwig.obf.SZB c = cue.BBg();
            return c == null ? null : (ekS) bitwig.obf.egG.beI("cue", c);
        } catch (Throwable t) {
            ExportSections.log("could not read a cue colour", t);
            return null;
        }
    }

    private void refresh() {
        boolean on = enabled();
        try {
            if (cueBlock != null) cueBlock.t_(on);
        } catch (Throwable t) {
            ExportSections.log("could not show or hide the Cue Sections box", t);
        }
        dimFromTo(on);
        showCount();
        boolean b = bars();
        for (Row r : rows) {
            try {
                show(r.fromSecField, !b);
                show(r.fromBarsField, b);
                show(r.toSecField, !b);
                show(r.toBarsField, b);
                boolean ticked = r.tick.getBoolValue();
                paint(r, ticked); // name stays enabled: a disabled button can't be clicked back
                skipLook(r, ticked);
            } catch (Throwable t) {
                ExportSections.log("could not show a row's length", t);
            }
        }
    }

    /**
     * From / To dimmed while the sections are on, as Bitwig dims an unticked format's settings: the
     * labels and digits inside the block, not the block itself, so its black stays the same black.
     */
    private void dimFromTo(boolean on) {
        try {
            if (fromTo instanceof bitwig.obf.dxu block) {
                for (Object child : block.jm_()) dim(child, on);
            }
        } catch (Throwable t) {
            ExportSections.log("could not dim From / To", t);
        }
    }

    private static void dim(Object widget, boolean on) {
        if (!(widget instanceof dwF w)) return;
        try { w.Jej().setBoolValue(!on); } catch (Throwable ignored) { }
        if (w instanceof bitwig.obf.dxu group) {
            try { for (Object child : group.jm_()) dim(child, on); } catch (Throwable ignored) { }
        }
    }

    /** The switch's own segments catch the pointer, so each gets its own explanation. */
    private static void segmentTips(dwF sw, String[] tips) {
        java.util.List<dwF> segs = new java.util.ArrayList<>();
        collect(sw, segs);
        ExportSections.log("switch: " + segs.size() + " segments");
        for (int i = 0; i < segs.size(); i++) {
            tooltip(segs.get(i), segs.size() == tips.length ? tips[i] : String.join("\n", tips));
        }
    }

    private static void collect(Object w, java.util.List<dwF> out) {
        if (w instanceof bitwig.obf.dBY seg) { out.add(seg); return; }
        if (w instanceof bitwig.obf.dxu group) {
            try { for (Object c : group.jm_()) collect(c, out); } catch (Throwable ignored) { }
        }
    }

    /** A hover tooltip with plain text (Bitwig's own tooltip text is looked up as a translation key). */
    private static void tooltip(dwF widget, String text) {
        try {
            dwF.Gef(widget.FHC(), () -> text, false);
        } catch (Throwable t) {
            ExportSections.log("could not set a tooltip", t);
        }
    }

    private void showCount() {
        if (count == null) return;
        long out = rows.stream().filter(r -> r.tick.getBoolValue() && !empty(r)).count();
        long none = rows.stream().filter(SectionPanel::empty).count();
        try {
            count.dvk(out + " of " + rows.size() + " sections will be exported"
                + (none > 0 ? " \u00B7 " + none + " without length" : ""));
        } catch (Throwable t) {
            ExportSections.log("could not show the section count", t);
        }
    }

    /** How bright a skipped section's From / To are (Bitwig's own widget opacity, 0..1). */
    static final double SKIP_OPACITY = 0.35;

    /**
     * Dimmed values. A To that is still the next cue marker is dimmed on its own (LengthField).
     * A skipped section fades its whole From / To line through Bitwig's widget opacity, on top of
     * that: From is a disabled field, which Bitwig already paints dimmed, so the field's own dimming
     * couldn't show the skip (before 0.11.4 a skipped section's values looked the same).
     */
    private static void skipLook(Row r, boolean ticked) {
        for (dPc f : new dPc[] {r.fromSecField, r.fromBarsField, r.toSecField, r.toBarsField}) {
            if (f instanceof LengthField lf) {
                boolean isTo = f == r.toSecField || f == r.toBarsField;
                lf.dimmed = isTo && !r.custom;
            }
        }
        if (r.values == null) return;
        double want = ticked ? 1.0 : SKIP_OPACITY;
        try {
            double was = r.values.YU();
            if (was != want) {
                r.values.eLj(want);
                ExportSections.log("'" + r.name + "' " + (ticked ? "back" : "skipped") + ": From / To opacity "
                    + was + " -> " + r.values.YU());
            }
        } catch (Throwable t) {
            ExportSections.log("could not fade a skipped section's From / To", t);
        }
    }

    private static void show(dPc field, boolean visible) {
        if (field != null) field.t_(visible);
    }

    // ---------- state for other mods (Export: Presets) ----------

    /** Everything the panel shows, as the keys it saves its settings under. */
    java.util.Map<String, String> state() {
        java.util.Map<String, String> m = new java.util.LinkedHashMap<>();
        m.put(KEY_ON, Boolean.toString(enabled()));
        m.put(KEY_COUNT, String.valueOf(counting.getValue()));
        m.put(KEY_UNIT, String.valueOf(units.getValue()));
        m.put("cues_in_panel", Integer.toString(rows.size())); // for the log; apply ignores it
        for (Row r : rows) {
            m.put("tick:" + r.fileName, Boolean.toString(r.tick.getBoolValue()));
            m.put("custom:" + r.fileName, Boolean.toString(r.custom));
            m.put("len:" + r.fileName, Double.toString(r.customSeconds));
        }
        return m;
    }

    /** Puts a saved state back. Cues the state doesn't know keep their current values. */
    void apply(java.util.Map<String, String> m) {
        if (m == null) return;
        bulk = true;
        try {
            String c = m.get(KEY_COUNT);
            if (FROM_CUE.equals(c) || FROM_START.equals(c)) counting.setValue(c);
            String u = m.get(KEY_UNIT);
            if (UNIT_SECONDS.equals(u) || UNIT_BARS.equals(u)) units.setValue(u);
            for (Row r : rows) {
                String t = m.get("tick:" + r.fileName);
                if (t != null) r.tick.setBoolValue(Boolean.parseBoolean(t));
                String cu = m.get("custom:" + r.fileName);
                if (cu != null) r.custom = Boolean.parseBoolean(cu);
                String l = m.get("len:" + r.fileName);
                if (l != null) r.customSeconds = parse(l, r.customSeconds);
                fill(r);
            }
            String on = m.get(KEY_ON);
            if (on != null) this.on.force(Boolean.parseBoolean(on));
        } finally {
            bulk = false;
        }
        refresh();
        save();
        ExportSections.log("state applied: " + m.size() + " values");
    }

    private void save() {
        try {
            bml.api.Settings store = ExportSections.MOD.settings();
            store.putBoolean(KEY_ON, enabled());
            store.put(KEY_COUNT, String.valueOf(counting.getValue()));
            store.put(KEY_UNIT, String.valueOf(units.getValue()));
            for (Row r : rows) {
                store.putBoolean("tick:" + r.fileName, r.tick.getBoolValue());
                store.putBoolean("custom:" + r.fileName, r.custom);
                store.put("len:" + r.fileName, Double.toString(r.customSeconds));
            }
        } catch (Throwable t) {
            ExportSections.log("could not save the section settings", t);
        }
    }

    private static dwy quiet(dwF context, String text) {
        dwy label = dwy.LYs(text);
        try {
            label.beI(context.MXz().Bqk()); // small font, as the track header's "Sends"
            label.sCA((ekS) context.mum().dYz()); // quiet colour
        } catch (Throwable t) {
            ExportSections.log("quiet label style not applied", t);
        }
        return label;
    }

    private dPc field(Num num, bitwig.obf.dPX format, bitwig.obf.dPg parts, boolean editable) {
        dPc field = new LengthField();
        try {
            field.beI(context.jl_().ppC().LYs()); // the From / To fields' style: blue digits on black
        } catch (Throwable t) {
            ExportSections.log("could not style a length field", t);
        }
        field.sCA(num);
        field.beI(parts);
        field.MgQ(format.jD_());
        if (!editable) {
            num.readOnly = true; // Bitwig still lets a disabled field be typed into: the value refuses it
            try {
                field.zzi(false); // and no typing box at all (Bitwig's own switch)
            } catch (Throwable t) {
                ExportSections.log("could not turn typing off", t);
            }
            try {
                field.Jej().setBoolValue(false); // read-only, dimmed as Bitwig dims a disabled field
            } catch (Throwable t) {
                ExportSections.log("could not disable a field", t);
            }
        }
        return field;
    }
}
