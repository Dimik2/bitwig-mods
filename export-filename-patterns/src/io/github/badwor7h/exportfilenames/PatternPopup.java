package io.github.badwor7h.exportfilenames;

import bitwig.obf.SZB; // a colour
import bitwig.obf.YCD; // a track as Export Audio lists it
import bitwig.obf.cKJ; // the Export Audio dialog
import bitwig.obf.dBz; // a button
import bitwig.obf.dXL; // a column or row of widgets
import bitwig.obf.doV; // a padded box (a tile)
import bitwig.obf.dvv; // Bitwig's dialog base
import bitwig.obf.dwF; // a widget
import bitwig.obf.dwy; // a label
import bitwig.obf.egG; // a named theme colour
import bitwig.obf.ekS; // a colour a widget can take

import java.util.List;

/**
 * "Filename Patterns": two patterns, as Bitwig itself names files two ways: "Tracks" for any export of
 * tracks (each file gets the track's name), "Master" for the master exported alone (Bitwig: "Project
 * date time"). A Tracks | Master switch (Bitwig's dDc) picks which one the one field shows; the field
 * is Bitwig's multi-line text field (one line here) with its [Tags] tinted, and the name it gives
 * under it. Default sits right of the field. Then the tags by category (a click puts one at the cursor), then
 * Cancel / OK at the right.
 */
final class PatternPopup extends dvv {
    /** The field's tooltip: the modifiers, a power feature kept out of the tag list. */
    static final String MODIFIERS_TIP = String.join("\n",
        "Click a tag below to add it at the cursor.",
        "",
        "Modifiers (advanced)",
        "Add after a tag's name, each after a colon:",
        "[Track Name:upper:_] → LEAD_VOX",
        "",
        ":upper  :lower  :title — letter case",
        ":_  :- — spaces to underscores or hyphens",
        ":nospace — spaces removed",
        ":8 — the first 8 characters (any number)",
        "",
        "They apply left to right.");

    private String lastCueLog;

    static final long WIDTH = 500;
    /** A line of text in the field, in units (its font's line is 23 px, about 10 units), and the room around it. */
    static final long LINE_H = 10, FIELD_PAD = 8, MAX_LINES = 4;
    static final long TILE_PAD = 3, TAG_GAP = 8, CATEGORY_W = 90;
    /** Units per character width estimate (ElevenLabs Integration's measured 11 units per textWidth unit). */
    static final double UNITS_PER_CHAR = 11;
    private static final String ROW_STYLE = "Hover Icon button"; // Bitwig's frameless, lit-on-hover button

    static final String[] MODES = {"Master", "Tracks"};

    private final cKJ export;
    /** The two patterns; the one the switch shows lives in {@code text} while it's shown. */
    private String tracksPattern, masterPattern;
    private boolean master;
    private final TextValue text;
    private bitwig.obf.eeu field;
    private dwy more;
    /** The example name: a plain label in the window's regular white text. */
    private dwy example;
    private long fieldH = -1;
    private dBz resetButton;
    private boolean resetSized;
    private boolean done;
    /** Set when the popup closes (OK, Cancel, Esc or a click outside): stops the tooltip refresh. */
    private volatile boolean closed;
    private ekS quietColour;

    PatternPopup(cKJ export) {
        super();
        this.export = export;
        FilenamePatterns.exporting = export; // the defaults read Cue Sections' state for this dialog
        this.tracksPattern = FilenamePatterns.pattern(false);
        this.masterPattern = FilenamePatterns.pattern(true);
        this.master = masterOnly(); // opens on the case the ticked tracks are
        this.text = new TextValue(master ? masterPattern : tracksPattern, t -> changed(), this::ke_);
        XhI();
        a_(Units.atLeast(WIDTH)); // wider when a category's tags need it: each category is one line
        H_();
        neH("Filename Patterns");
        Bqd(true);
        Ml2(true);
    }

    /** What's ticked now is the master alone (Bitwig's "Project date time" case). */
    private boolean masterOnly() {
        try {
            List<?> t = export.fpX();
            return t != null && t.size() == 1 && t.get(0) instanceof YCD y && FilenamePatterns.isTopMaster(y);
        } catch (Throwable e) {
            return false;
        }
    }

    /** The switch moved: keep the shown pattern, show the other one. */
    private void setMode(boolean toMaster) {
        if (toMaster == master) return;
        String shown = String.valueOf(text.getValue());
        if (master) masterPattern = shown; else tracksPattern = shown;
        master = toMaster;
        text.setFromMod(master ? masterPattern : tracksPattern);
        applyMode();
        refreshTips(); // the first ticked track's values for the shown case
        FilenamePatterns.log("switch: " + (master ? "master" : "tracks"));
        try { if (field != null) field.MvA().ju_(); } catch (Throwable ignored) { }
    }

    void open(dwF clicked) {
        FilenamePatterns.logKeyLane(export);
        try { // [Track Type] values seen (until every type is confirmed): the ticked tracks' track_type
            java.util.List<?> t = export == null ? null : export.fpX();
            StringBuilder b = new StringBuilder("track types:");
            if (t != null) for (int i = 0; i < Math.min(12, t.size()); i++) if (t.get(i) instanceof YCD y)
                b.append(' ').append(y.cb_()).append('=').append(FilenamePatterns.trackMember(y, "track_type"));
            FilenamePatterns.log(b.toString());
        } catch (Throwable ignored) { }
        Thread tick = new Thread(() -> {
            boolean seen = false;
            // Stops on OK / Cancel / close (closed), when the popup is no longer on screen, or after an hour
            for (int i = 0; i < 3600 && !closed; i++) {
                try { Thread.sleep(1000); } catch (InterruptedException e) { return; }
                boolean shown = onScreen();
                if (shown) seen = true;
                else if (seen || i > 5) { closed = true; FilenamePatterns.log("tooltip refresh stopped: popup gone"); return; }
                if (!closed) FilenamePatterns.Ui.later(this::refreshTimeTips);
            }
        }, "filename-patterns-tooltips");
        tick.setDaemon(true);
        tick.start();
        dwF root = FilenamePatterns.root(clicked);
        MgQ(root);
        FilenamePatterns.log("popup opened; tracks \"" + tracksPattern + "\", master \"" + masterPattern
            + "\", showing " + (master ? "master" : "tracks") + ", Cue Sections installed: " + FilenamePatterns.cueSectionsInstalled()
            + ", on: " + FilenamePatterns.cueSectionsOn() + ", cues: " + FilenamePatterns.cueCount(export == null ? null : export.fBD())
            + ", state: " + FilenamePatterns.cueState());
        FilenamePatterns.Ui.later(() -> {
            try { if (field != null) field.MvA().ju_(); } catch (Throwable t) { FilenamePatterns.log("text focus not set", t); }
        });
    }

    @Override
    public void sCA(dXL content) {
        try { quietColour = (ekS) content.mum().dYz(); } catch (Throwable ignored) { }
        dXL col = dXL.unz(4);
        try {
            // Tracks | Master: Bitwig's own two-way switch (dDc), as ElevenLabs Integration's My Voices | Explore
            Choice mode = new Choice(master ? MODES[0] : MODES[1]);
            mode.onChange = () -> setMode(MODES[0].equals(mode.getValue()));
            bitwig.obf.dDc sw = bitwig.obf.dDc.beI(mode, MODES);
            try { sw.Gef(bitwig.obf.Xyf.Gef); } catch (Throwable ignored) { } // standard height
            col.IvP(sw);
        } catch (Throwable t) {
            FilenamePatterns.log("switch failed", t);
            col.IvP(dwy.LYs("Switch error: " + t));
        }
        try {
            // The field, and Default right of it, centred on the field's row (rule 0)
            dXL fieldRow = dXL.BBg(6);
            fieldRow.unz(0.5f);
            fieldRow.beI(fieldTile(content), 1f);
            dBz reset = VNw("Default"); // Bitwig's own dialog button, as tall as the field's tile
            resetButton = reset;
            fitHeight();
            reset.sCA((Runnable) this::reset);
            try { reset.zzi("Back to Bitwig's own name for the shown case:\n[Track Name] for tracks; for the master alone,\n[Project Name] [Year]-[Month]-[Day] [Hour][Minute]."); } catch (Throwable ignored) { }
            fieldRow.IvP(reset);
            col.IvP(fieldRow);
            col.sCA(10L); // room between the field and the example (was 4)
            more = quiet("");
            dXL ex = dXL.BBg(6);
            ex.unz(0.5f);
            example = dwy.LYs("");
            ex.IvP(example);
            ex.IvP(more);
            ex.ocs();
            col.IvP(ex);
        } catch (Throwable t) {
            FilenamePatterns.log("field failed", t);
            col.IvP(dwy.LYs("Field error: " + t));
        }
        col.sCA(8L);
        try {
            col.IvP(tags(content));
        } catch (Throwable t) {
            FilenamePatterns.log("tags failed", t);
            col.IvP(dwy.LYs("Tags error: " + t)); // the window explains itself
        }
        col.sCA(8L);
        try {
            dXL buttons = dXL.BBg(6);
            buttons.unz(0.5f);
            // Bitwig's own dialog buttons (dvv.VNw), sized as Export Audio's Cancel / OK
            buttons.ocs();
            dBz cancel = VNw("Cancel");
            cancel.sCA((Runnable) this::BCC);
            buttons.IvP(cancel);
            dBz ok = VNw("OK");
            ok.sCA((Runnable) this::ke_);
            buttons.IvP(ok);
            col.IvP(buttons);
        } catch (Throwable t) {
            FilenamePatterns.log("buttons failed", t);
            col.IvP(dwy.LYs("Buttons error: " + t));
        }
        content.beI(col, 1f);
        updateExample();
    }

    /** The field on a black rounded tile, as ElevenLabs Integration's text box. */
    private dwF fieldTile(dwF context) {
        bitwig.obf.eeu box;
        try {
            box = TagField.of(text, () -> String.valueOf(text.getValue())); // tints the [Tags]
        } catch (Throwable t) {
            FilenamePatterns.log("tag field failed, plain field", t);
            box = bitwig.obf.eeu.beI(text);
        }
        field = box;
        try { box.zzi(MODIFIERS_TIP); } catch (Throwable t) { FilenamePatterns.log("field tooltip not set", t); }
        box.a_(Units.atLeast(100));
        fitHeight();
        doV tile = doV.beI(box, (int) TILE_PAD, (int) TILE_PAD, (int) TILE_PAD, (int) TILE_PAD);
        try { tile.beI(tile.EO().qJX()); } catch (Throwable ignored) { } // rounded, as Bitwig's preview block
        try { tile.unz((ekS) context.mum().jao()); } catch (Throwable t) { // the black of Bitwig's lists
            try { tile.unz((ekS) egG.beI("pattern field", SZB.beI(18, 18, 18))); } catch (Throwable ignored) { }
        }
        tile.a_(Units.atLeast(100));
        return tile;
    }

    /** One line, growing to MAX_LINES when the pattern wraps. */
    private void fitHeight() {
        if (field == null) return;
        try {
            int lines = 1;
            try { lines = Math.max(1, field.MvA().UnB()); } catch (Throwable ignored) { }
            long h = Math.min(MAX_LINES, lines) * LINE_H + FIELD_PAD;
            if (h != fieldH || resetButton != null && !resetSized) {
                fieldH = h;
                field.Gef(Units.fixed(h));
                if (resetButton != null) {
                    resetButton.Gef(Units.fixed(LINE_H + FIELD_PAD + 2 * TILE_PAD)); // the one-line tile's height
                    resetSized = true;
                }
            }
        } catch (Throwable t) {
            FilenamePatterns.log("field height not fitted", t);
        }
    }

    /** The tag buttons and category rows, to hide what doesn't apply to the shown case. */
    private final java.util.List<Object[]> tagButtons = new java.util.ArrayList<>(); // {dBz, tag}
    private final java.util.List<Object[]> categoryRows = new java.util.ArrayList<>(); // {dXL, String[] category, Boolean folds}

    /**
     * The tags by category, one line each: the category's name in a fixed-width cell, then its tags
     * at their own text width (Bitwig's fit-content rule NKg), so every row's tags start at the same x
     * and sit evenly spaced. The popup grows to the widest row.
     */
    /** Rewrites every tag's tooltip with the values now (at opening and on Master | Tracks). */
    private void refreshTips() {
        java.util.Map<String, String> now = nowValues();
        for (Object[] t : tagButtons) {
            try { ((dBz) t[0]).zzi(tip((String) t[1], now)); } catch (Throwable ignored) { }
        }
    }

    /**
     * Every second: only the Date & Time tooltips, from the clock alone. While Export Audio is open
     * the project can't change, so the other values stay as computed at opening (BPM samples the
     * tempo map up to 20,000 times, so it isn't recomputed every second).
     */
    private void refreshTimeTips() {
        java.util.Map<String, String> now = FilenamePatterns.timeValues(java.time.LocalDateTime.now());
        for (Object[] t : tagButtons) {
            String name = (String) t[1];
            if (!now.containsKey(name)) continue;
            try { ((dBz) t[0]).zzi(tip(name, now)); } catch (Throwable ignored) { }
        }
    }

    /** The popup is still on screen: it has a window (after it got one). */
    private boolean onScreen() {
        try {
            return jg_() != null;
        } catch (Throwable t) {
            return false;
        }
    }

    /** A tag's tooltip: what it gives, then "Now: <its value for the first ticked track>". */
    private static String tip(String name, java.util.Map<String, String> now) {
        String tip = NamePattern.TAGS.get(name);
        String value = now.get(name);
        if (name.startsWith("Cue")) value = FilenamePatterns.showCues(value == null ? "" : value);
        if (name.equals(NamePattern.FX_TAG)) return tip == null ? "" : wrapTip(tip); // no "Now": a track can have several
        return (tip == null ? "" : wrapTip(tip)) + "\nNow: " + (value == null || value.isEmpty() ? "empty" : value);
    }

    private dwF tags(dwF context) {
        dXL col = dXL.unz(2);
        // Cue Sections: only while that mod's Cue Sections mode is on and the project has cue markers
        boolean cues = FilenamePatterns.cueSectionsOn() && FilenamePatterns.cueCount(export.fBD()) > 0;
        java.util.Map<String, String> now = nowValues();
        for (String[] cat : NamePattern.CATEGORIES) {
            if (cat[0].equals(NamePattern.CUE_CATEGORY) && !cues) continue;
            if (cat[0].equals(NamePattern.FX_CATEGORY) && FilenamePatterns.stemFxOn() == null) continue;
            dXL row = line(nameCell(cat[0]));
            for (int i = 1; i < cat.length; i++) row.IvP(tagButton(cat[i], now));
            endLine(col, row, cat, false);
        }
        applyMode();
        return col;
    }

    /** A new line of tags: a name cell (a category's name, or empty), then the tags. */
    private dXL line(dwF nameCell) {
        dXL row = dXL.BBg((int) TAG_GAP);
        row.unz(0.5f);
        row.IvP(nameCell);
        return row;
    }

    /** {row, category, folds}: a folding line shows only while Date & Time is open. */
    private void endLine(dXL col, dXL row, String[] cat, boolean folds) {
        row.ocs();
        col.IvP(row);
        categoryRows.add(new Object[] {row, cat, folds});
    }

    /** A tag as a word that lights up under the pointer, with its tooltip ending in its value now. */
    private dBz tagButton(String name, java.util.Map<String, String> now) {
        String tag = "[" + name + "]";
        dBz b = dBz.wLf(tag);
        try { b.mEL(ROW_STYLE); } catch (Throwable t) { FilenamePatterns.log("tag style not set", t); }
        try { b.a_(bitwig.obf.NKg.beI()); } catch (Throwable t) { b.a_(Units.fixed(Math.round(textWidth(tag) * UNITS_PER_CHAR) + 4)); }
        b.sCA((Runnable) () -> addTag(tag));
        try { b.zzi(tip(name, now)); } catch (Throwable ignored) { }
        tagButtons.add(new Object[] {b, name});
        return b;
    }

    /** A category's name in its fixed-width cell (empty on a category's further lines). */
    private dwF nameCell(String text) {
        dwy name = quiet(text);
        name.Bqk(0f);
        name.a_(Units.fixed(CATEGORY_W));
        return name;
    }

    /**
     * What shows: Master mode hides the tags that only mean something for tracks, and a category left
     * empty.
     */
    private void applyMode() {
        try {
            for (Object[] t : tagButtons) ((dBz) t[0]).t_(!(master && NamePattern.TRACKS_ONLY.contains((String) t[1])));
            for (Object[] r : categoryRows) {
                String[] cat = (String[]) r[1];
                boolean any = false;
                for (int i = 1; i < cat.length; i++) if (!(master && NamePattern.TRACKS_ONLY.contains(cat[i]))) any = true;
                ((dXL) r[0]).t_(any);
            }
        } catch (Throwable t) {
            FilenamePatterns.log("mode not applied to the tags", t);
        }
    }

    /** Every tag's value now, for the first ticked track (the tooltips show it). */
    private java.util.Map<String, String> nowValues() {
        try {
            List<?> ticked = export.fpX();
            YCD first = ticked != null && !ticked.isEmpty() && ticked.get(0) instanceof YCD y ? y : null;
            return FilenamePatterns.values(export, first, 1, ticked == null ? 1 : Math.max(1, ticked.size()));
        } catch (Throwable t) {
            FilenamePatterns.log("tag values not read", t);
            return new java.util.HashMap<>();
        }
    }

    /** Puts a tag at the text cursor (replacing a selection), as typing it would. */
    private void addTag(String tag) {
        try {
            if (field != null) {
                bitwig.obf.edN ed = field.MvA();
                ed.m_(tag);
                try { ed.ju_(); } catch (Throwable f) { FilenamePatterns.log("text focus not restored", f); }
                FilenamePatterns.log("tag " + tag + " at " + ed.iPK());
                return;
            }
        } catch (Throwable e) {
            FilenamePatterns.log("tag not inserted at the cursor", e);
        }
        text.setFromMod(text.getValue() + tag);
    }

    /** Default: the shown case back to Bitwig's own naming. */
    private void reset() {
        text.setFromMod(FilenamePatterns.shownDefault(master));
        FilenamePatterns.log("Default (" + (master ? "master" : "tracks") + ")");
        try { if (field != null) field.MvA().ju_(); } catch (Throwable ignored) { }
    }

    private void changed() {
        updateExample();
        FilenamePatterns.Ui.later(this::fitHeight); // the editor counts its wrapped lines after the change
    }

    /** The name the shown pattern gives now, with the first ticked format's extension. */
    private void updateExample() {
        if (example == null) return;
        String line = "", rest = "";
        try {
            String pat = String.valueOf(text.getValue());
            List<?> ticked = export.fpX();
            YCD first = null;
            int total = 1;
            if (master) {
                first = ticked != null && !ticked.isEmpty() && ticked.get(0) instanceof YCD y && FilenamePatterns.isTopMaster(y) ? y : null;
            } else if (ticked != null && !ticked.isEmpty()) {
                first = ticked.get(0) instanceof YCD y ? y : null;
                total = ticked.size();
            }
            java.util.Map<String, String> v = FilenamePatterns.values(export, first, 1, total);
            if (master && first == null) v.put("Track Name", "Master");
            String raw = NamePattern.render(pat, v, FilenamePatterns::clean);
            String name = FilenamePatterns.showCues(raw);
            if (pat.contains("[Cue") && !raw.equals(lastCueLog)) {
                lastCueLog = raw;
                FilenamePatterns.log("example with cue tags: pattern \"" + pat + "\" -> \"" + raw + "\" -> \"" + name + "\"; Cue Name=" + v.get("Cue Name") + ", Cue #=" + v.get("Cue #"));
            }
            List<String> exts = FilenamePatterns.extensions(export);
            String ext = exts.isEmpty() ? "" : exts.get(0);
            if (name.isEmpty()) {
                rest = "nothing left: Bitwig's own name is used";
            } else {
                line = name + ext;
                if (!master && total > 1) rest = "+ " + (total - 1) + " more";
            }
        } catch (Throwable t) {
            FilenamePatterns.log("example not made", t);
        }
        try { example.dvk(line); } catch (Throwable ignored) { }
        try { more.dvk(rest); } catch (Throwable ignored) { }
    }

    /** OK: keep both patterns. */
    @Override
    public void ke_() {
        closed = true;
        if (done) return;
        done = true;
        String shown = String.valueOf(text.getValue());
        if (master) masterPattern = shown; else tracksPattern = shown;
        FilenamePatterns.setPattern(false, tracksPattern);
        FilenamePatterns.setPattern(true, masterPattern);
        try {
            super.ke_(); // closes the popup
        } catch (Throwable t) {
            FilenamePatterns.log("popup close", t);
        }
    }

    @Override
    public void BCC() {
        closed = true;
        super.BCC();
    }

    @Override
    public void iy_() {
        closed = true;
        super.iy_();
    }

    /** Bitwig's own button row is never shown: the popup has its own buttons at the bottom. */
    @Override
    public void beI(dXL buttons) {
        super.beI(dXL.BBg(0));
    }

    /** Regular-size text in the quiet colour (category names, "+ 4 more"). */
    private dwy quiet(String s) {
        dwy label = dwy.LYs(s);
        try { if (quietColour != null) label.sCA(quietColour); } catch (Throwable t) { FilenamePatterns.log("quiet colour not set", t); }
        return label;
    }

    /** Even tooltip lines of at most 48 characters (Bitwig's own wrapping leaves blank space at the right). */
    static String wrapTip(String text) {
        String t = text.trim().replaceAll("\\s+", " ");
        if (t.length() <= 48) return t;
        int lines = (t.length() + 47) / 48;
        int target = Math.min(48, (t.length() + lines - 1) / lines + 4);
        StringBuilder out = new StringBuilder();
        int len = 0;
        for (String word : t.split(" ")) {
            if (len > 0 && len + 1 + word.length() > target) { out.append('\n'); len = 0; }
            else if (len > 0) { out.append(' '); len++; }
            out.append(word);
            len += word.length();
        }
        return out.toString();
    }

    /** A text's width in "average characters" (ElevenLabs Integration's estimate, no font loading). */
    static double textWidth(String s) {
        double w = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if ("iljtfrI.,;:'|!() ".indexOf(c) >= 0) w += 0.30;
            else if ("mwMW".indexOf(c) >= 0) w += 0.85;
            else if (Character.isUpperCase(c) || Character.isDigit(c) || c == '+' || c == '#' || c == '&') w += 0.65;
            else w += 0.53;
        }
        return w;
    }
}
