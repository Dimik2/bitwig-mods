package io.github.badwor7h.exportstemfx;

import bitwig.obf.PiT; // a track
import bitwig.obf.dBz; // a button
import bitwig.obf.dLt; // makes a widget for a value (a column's cell factory)
import bitwig.obf.dwF; // a widget
import bitwig.obf.ekS; // a colour a widget can take
import bitwig.obf.enO; // a tree table column
import bitwig.obf.eoq; // a row's path in a tree table
import com.bitwig.flt.document.core.master.CmH; // the project document

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

/**
 * The Export dialog's track list: each row is Bitwig's own name cell, then, at the right edge, Bitwig's
 * frameless "Hover Icon button"s for Dry, Group FX, Return FX and Master FX. While the mouse is over a row,
 * its icons that are off show in the style's own quiet colour (and light up under the mouse); icons that are
 * on stay white.
 */
final class FxColumn implements dLt {
    private static final String HOVER_STYLE = "Hover Icon button";
    private static final ekS WHITE = colour("stem fx on", 235, 235, 235, 1f);
    private static final ekS HIDDEN = colour("stem fx hidden", 0, 0, 0, 0f);

    private final enO column;
    private final CmH doc;
    private final List<WeakReference<Cell>> cells = new ArrayList<>();

    private FxColumn(enO column, CmH doc) {
        this.column = column;
        this.doc = doc;
    }

    static void install(enO column, CmH doc) {
        if (doc == null) {
            ExportStemFx.log("no project for the dialog: no FX icons");
            return;
        }
        FxColumn fx = new FxColumn(column, doc);
        column.Gef(fx); // cells are made from the row's path
        Toggles.changed = fx::repaintAll; // a snapshot put other toggles back
        ExportStemFx.log("FX icons installed on the track list");
    }

    @Override
    public dwF createWidget(Object value) {
        eoq path = value instanceof eoq p ? p : null;
        Object item = path == null ? value : path.Gef();
        dwF name = column.Gef(column.MgQ(item)); // Bitwig's own cell
        try {
            PiT track = Tracks.of(item);
            int kinds = Tracks.applicable(doc, track);
            if (kinds == 0) return name;
            String label = label(item);
            Toggles.load(doc, track, label);
            Cell cell = new Cell(track, label);
            HoverRow row = HoverRow.make(3, cell::hover);
            row.unz(0.5f); // centred vertically, as Bitwig's rows
            row.IvP(name);
            row.ocs(); // the icons sit at the right edge
            for (int kind : Tracks.KINDS) {
                if ((kinds & kind) == 0) continue;
                FxButton b = FxButton.make();
                b.byf(icon(kind));
                b.mEL(HOVER_STYLE);
                b.a_(bitwig.obf.NKg.beI());
                b.sCA(() -> cell.click(kind));
                try {
                    b.zzi(tip(kind));
                } catch (Throwable ignored) {
                    // a tooltip is a courtesy
                }
                cell.buttons.add(b);
                cell.kinds.add(kind);
                row.IvP(b);
            }
            cells.add(new WeakReference<>(cell));
            cell.paint();
            return row;
        } catch (Throwable t) {
            ExportStemFx.log("could not add the FX icons to a row", t);
            return name;
        }
    }

    /** The row's text as the list shows it (the track's name). */
    private String label(Object item) {
        try {
            Object l = column.BBg(item); // the column's label for the row
            if (l instanceof bitwig.obf.JW jw) {
                Object v = jw.getValue();
                if (v != null && !String.valueOf(v).isBlank()) return String.valueOf(v);
            }
        } catch (Throwable t) {
            ExportStemFx.log("could not read a row's name", t);
        }
        return String.valueOf(item);
    }

    private static String icon(int kind) {
        return switch (kind) {
            case Tracks.DRY -> OwnIcons.name("fx_dry", "radio_menu_item_mixed.svg");
            case Tracks.GROUP -> OwnIcons.name("fx_group", "group_track_small.svg");
            case Tracks.RETURN -> OwnIcons.name("fx_return", "return_track.svg");
            default -> OwnIcons.name("fx_master", "master_track.svg");
        };
    }

    private static String tip(int kind) {
        return switch (kind) {
            case Tracks.DRY -> "Dry: also export this track before its own devices.";
            case Tracks.GROUP -> "Group FX: also export this track through its groups.";
            case Tracks.RETURN -> "Return FX: also export this track with its groups and the effect tracks\nits sends feed, before the master's devices.";
            default -> "Master FX: also export this track through its groups, its effect tracks\nand the master.";
        };
    }

    private void repaintAll() {
        repaintTrack(null);
    }

    /** Repaints the rows of a track (null: every row). */
    private void repaintTrack(PiT track) {
        for (WeakReference<Cell> r : new ArrayList<>(cells)) {
            Cell c = r.get();
            if (c == null) cells.remove(r);
            else if (track == null || c.track == track) c.paint();
        }
    }

    private final class Cell {
        final PiT track;
        final String label;
        final List<FxButton> buttons = new ArrayList<>();
        final List<Integer> kinds = new ArrayList<>();
        boolean hovered;

        Cell(PiT track, String label) {
            this.track = track;
            this.label = label;
        }

        void hover(boolean on) {
            if (hovered == on) return;
            hovered = on;
            paint();
        }

        void click(int kind) {
            int on = Toggles.get(track);
            if ((on & kind) == 0 && !hovered) return; // a hidden icon does nothing
            int now = Toggles.flip(track, kind);
            ExportStemFx.log("toggles of '" + label + "': " + now);
            repaintTrack(track); // the same track may have more than one row
        }

        void paint() {
            int on = Toggles.get(track);
            for (int i = 0; i < buttons.size(); i++) {
                int kind = kinds.get(i);
                boolean lit = (on & kind) != 0;
                // on: white; off and the row under the mouse: the style's own colour (it lights on hover); else hidden
                ekS look = lit ? WHITE : hovered ? null : HIDDEN;
                try {
                    buttons.get(i).lit(lit);
                    buttons.get(i).beI(look);
                } catch (Throwable t) {
                    ExportStemFx.log("could not colour an FX icon", t);
                }
            }
        }
    }

    private static ekS colour(String name, int r, int g, int b, float alpha) {
        try {
            bitwig.obf.SZB c = alpha >= 1f ? bitwig.obf.SZB.beI(r, g, b)
                : bitwig.obf.SZB.beI(r / 255f, g / 255f, b / 255f, alpha);
            return (ekS) bitwig.obf.egG.beI(name, c);
        } catch (Throwable t) {
            return null;
        }
    }
}
