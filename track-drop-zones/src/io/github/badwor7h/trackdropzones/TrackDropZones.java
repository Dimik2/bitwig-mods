package io.github.badwor7h.trackdropzones;

import bitwig.obf.BRh; // dragged content that is a list of files
import bitwig.obf.aaq; // dragged or pasted content
import bitwig.obf.bvp; // the arranger's track list: one row per track, with its lanes
import bitwig.obf.bwx; // the clip launcher's track list (rows in the Arranger view, columns in the Mix view)
import bitwig.obf.dKt; // the drop handler of one widget under the mouse
import bitwig.obf.dXL; // a row or column of widgets
import bitwig.obf.dqz; // a window's input handler
import bitwig.obf.dwF; // a widget
import bitwig.obf.dwe; // a window's root widget
import bitwig.obf.epE; // the data carried by a drag
import bitwig.obf.epZ; // a drag event in window coordinates
import bitwig.obf.epr; // widget geometry helpers
import bitwig.obf.eqm; // an input event with a position in the window
import bml.api.Arg;
import bml.api.At;
import bml.api.Bml;
import bml.api.Hook;
import bml.api.This;
import com.bitwig.base.geom.IqI; // a point in whole pixels
import com.bitwig.base.geom.mLC; // an orientation (horizontal or vertical)
import com.bitwig.windowing_system.TopLevelWindowHandle;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.List;

/**
 * Arranger: Wider Track Drop Zones.
 *
 * Bitwig shows the "between tracks" line, and puts a drop on a new track, only while the mouse is over the
 * thin gap between two tracks. For a drag within {@link #zonePixels()} of a track's edge, in the arranger or
 * the clip launcher, this mod moves the drag event's position onto that gap before Bitwig handles it, so
 * everything that follows (the line, the drop) is Bitwig's own behaviour at the gap.
 * Two settings choose which drags count: files dragged in (on by default) and clips moved inside Bitwig
 * (off by default).
 */
public final class TrackDropZones {
    static final String ID = "track-drop-zones";
    static final String VERSION = "0.1.0";
    static final Bml.Mod MOD = Bml.mod(ID);

    /** Settings keys, ranges and defaults. The zone is in Bitwig's pixels from each track edge. */
    static final String ZONE_KEY = "zone_px", FILES_KEY = "files_on", CLIPS_KEY = "clips_on";
    static final int ZONE_MIN = 2, ZONE_MAX = 19, ZONE_DEFAULT = 15;
    static final boolean FILES_DEFAULT = true, CLIPS_DEFAULT = false;

    private static volatile int zone = -1;
    private static volatile Boolean filesOn, clipsOn;

    /** Pixels around an arranger track edge where the gap is looked for, nearest first. */
    private static final int[] PROBE = {0, -1, 1, -2, 2, -3, 3, -4, 4, -5, 5, -6, 6};

    private TrackDropZones() { }

    // ---------------------------------------------------------------- settings

    static int zonePixels() {
        int z = zone;
        if (z < 0) {
            try {
                z = MOD.settings().getInt(ZONE_KEY, ZONE_DEFAULT);
            } catch (Throwable t) {
                z = ZONE_DEFAULT;
            }
            zone = z = clamp(z);
        }
        return z;
    }

    static void setZonePixels(double value) {
        int z = clamp((int) Math.round(value));
        zone = z;
        try {
            MOD.settings().putInt(ZONE_KEY, z);
            MOD.settings().flush();
        } catch (Throwable t) {
            logOnce("saving the zone setting failed", t);
        }
    }

    private static int clamp(int z) {
        return Math.max(ZONE_MIN, Math.min(ZONE_MAX, z));
    }

    static boolean filesOn() {
        Boolean b = filesOn;
        if (b == null) filesOn = b = readTick(FILES_KEY, FILES_DEFAULT);
        return b;
    }

    static void setFilesOn(boolean on) {
        filesOn = on;
        saveTick(FILES_KEY, on);
    }

    static boolean clipsOn() {
        Boolean b = clipsOn;
        if (b == null) clipsOn = b = readTick(CLIPS_KEY, CLIPS_DEFAULT);
        return b;
    }

    static void setClipsOn(boolean on) {
        clipsOn = on;
        saveTick(CLIPS_KEY, on);
    }

    private static boolean readTick(String key, boolean fallback) {
        try {
            return MOD.settings().getBoolean(key, fallback);
        } catch (Throwable t) {
            return fallback;
        }
    }

    private static void saveTick(String key, boolean on) {
        try {
            MOD.settings().putBoolean(key, on);
            MOD.settings().flush();
        } catch (Throwable t) {
            logOnce("saving the " + key + " setting failed", t);
        }
    }

    // ---------------------------------------------------------------- hooks

    /** Drag entered the window. */
    @Hook(target = dqz.class, method = "beI(Leqa;)V", at = At.ENTRY, id = "snap-drag-enter")
    public static void dragEnter(@This dqz input, @Arg(0) epZ event) {
        snap(input, event);
    }

    /** Drag moved. */
    @Hook(target = dqz.class, method = "beI(Leqc;)V", at = At.ENTRY, id = "snap-drag-move")
    public static void dragMove(@This dqz input, @Arg(0) epZ event) {
        snap(input, event);
    }

    /** Dropped. */
    @Hook(target = dqz.class, method = "beI(Leqe;)V", at = At.ENTRY, id = "snap-drop")
    public static void drop(@This dqz input, @Arg(0) epZ event) {
        snap(input, event);
    }

    // ---------------------------------------------------------------- moving the drag onto the gap

    /** Whether the settings ask for this drag: files with the first tick, anything else with the second. */
    static boolean wanted(epZ event) {
        epE data = event.BBg();
        if (data == null) return false;
        Object content = data.Gef(aaq.class);
        boolean files = content instanceof aaq a && isFiles(a);
        return files ? filesOn() : clipsOn();
    }

    /** Whether the dragged content is files (from Finder or Bitwig's browser), directly or converted. */
    static boolean isFiles(aaq content) {
        if (content instanceof BRh) return true;
        try {
            List<?> files = content.byf(); // the files it carries, if any
            return files != null && !files.isEmpty();
        } catch (Throwable t) {
            return false;
        }
    }

    /** Moves a wanted drag near a track edge onto the gap between the tracks. Returns whether it moved it. */
    static boolean snap(dqz input, epZ event) {
        try {
            if (!(event instanceof eqm e) || !wanted(event)) return false;
            dwe root = input.byf.beI((TopLevelWindowHandle) e.SQL()); // the window's root widget
            if (root == null) return false;

            dKt hit = input.beI(root, event);
            dwF widget = hit == null ? null : hit.cCV();
            if (widget == null || widget instanceof bvp || widget instanceof bwx) return false; // nothing, or on the gap
            for (dwF p = widget.oRH(); p != null; p = p.oRH()) {
                if (p instanceof bvp list) return snapArranger(input, root, event, e, list);
                if (p instanceof bwx launcher) return snapLauncher(input, root, event, e, launcher);
            }
            return false;
        } catch (Throwable t) {
            logOnce("moving the drag onto the gap failed", t);
            return false;
        }
    }

    /**
     * The arranger: the track row under the mouse is measured, and within the zone of its top or bottom edge
     * the event moves to the nearest place, a few pixels around that edge, where the track list itself (not a
     * lane) takes the drag.
     */
    static boolean snapArranger(dqz input, dwe root, epZ event, eqm e, bvp list) throws IllegalAccessException {
        mLC across = list.wBT().sCA();             // the direction the rows are stacked in
        if (across.beI()) return false;            // rows side by side: not the arranger as we know it
        Axis y = Axis.Y.ready(e);
        if (y == null) return false;
        double original = y.read(e);
        IqI place = list.kKc();                    // the list's place in the window
        double at = original - place.Anf();        // the mouse in the list's coordinates
        // The track list keeps two columns of rows: main tracks (unz) and effect tracks (Anf).
        long[] row = rowAt(list, list.unz, at, across);
        if (row == null) row = rowAt(list, list.Anf, at, across);
        if (row == null) return false;
        long top = row[0], bottom = row[1];
        int z = zonePixels();
        long edge;
        if (at - top <= z && at - top <= bottom - at) edge = top;
        else if (bottom - at <= z) edge = bottom;
        else return false;                         // the middle of the track: left as it is

        double edgeInWindow = place.Anf() + edge;
        for (int d : PROBE) {
            y.set(e, edgeInWindow + d);
            dKt there = input.beI(root, event);
            if (there != null && there.cCV() == list) return true;
        }
        y.set(e, original);                        // no gap found: leave the event as it was
        return false;
    }

    /** The row of {@code rows} at {@code at} (list coordinates): {top, bottom}, or null if none. */
    static long[] rowAt(bvp list, dXL rows, double at, mLC across) {
        if (rows == null || !rows.vTn()) return null;           // missing or hidden
        long start = epr.beI(rows, 0L, list, across);
        long end = start + rows.byf(across);
        if (at < start || at > end) return null;
        int index = rows.beI(at - start);                        // negative: in a gap between rows
        if (index < 0) return null;
        dwF row = rows.n_(index);
        if (row == null) return null;
        long top = epr.beI(row, 0L, list, across);
        return new long[] {top, top + row.byf(across)};
    }

    /**
     * The clip launcher: its tracks are rows (Arranger view) or columns (Mix view). The event moves to the
     * nearest place, 1 px and up to the zone width either side of the mouse, where the launcher's track list
     * itself takes the drag.
     */
    static boolean snapLauncher(dqz input, dwe root, epZ event, eqm e, bwx launcher) throws IllegalAccessException {
        boolean columns = launcher.wBT().sCA().beI(); // tracks side by side (Mix view)
        Axis axis = (columns ? Axis.X : Axis.Y).ready(e);
        if (axis == null) return false;
        double original = axis.read(e);
        int z = zonePixels();
        try {
            for (int d = 1; d <= z; d++) {
                for (int sign = -1; sign <= 1; sign += 2) {
                    axis.set(e, original + sign * d);
                    dKt there = input.beI(root, event);
                    if (there != null && there.cCV() == launcher) return true;
                }
            }
        } catch (RuntimeException | IllegalAccessException t) {
            axis.set(e, original);
            throw t;
        }
        axis.set(e, original);                     // no gap within the zone: leave the event as it was
        return false;
    }

    /**
     * The x and y coordinates of an input event are final fields with no setter, so they are written by
     * reflection. Each field is found once, by its name and by holding the value of scr() or wGt().
     */
    static final class Axis {
        static final Axis X = new Axis("x", "unz", true), Y = new Axis("y", "Anf", false);

        private final String label, name;
        private final boolean isX;
        private volatile Field field;
        private volatile boolean failed;

        private Axis(String label, String name, boolean isX) {
            this.label = label;
            this.name = name;
            this.isX = isX;
        }

        /** This axis once its field is found, or null if it cannot be. */
        Axis ready(eqm event) {
            if (failed) return null;
            if (field == null) {
                synchronized (this) {
                    if (field == null && !failed) find(event);
                }
            }
            return field == null ? null : this;
        }

        double read(eqm event) {
            return isX ? event.scr() : event.wGt();
        }

        void set(eqm event, double v) throws IllegalAccessException {
            field.setDouble(event, v);
        }

        private void find(eqm event) {
            try {
                double mine = read(event), other = isX ? event.wGt() : event.scr();
                Field byName = null, byValue = null;
                for (Field f : eqm.class.getDeclaredFields()) {
                    if (f.getType() != double.class || Modifier.isStatic(f.getModifiers())) continue;
                    f.setAccessible(true);
                    double v = f.getDouble(event);
                    if (f.getName().equals(name) && v == mine) byName = f;
                    else if (byValue == null && v == mine && v != other) byValue = f;
                }
                field = byName != null ? byName : byValue;
                if (field == null) { failed = true; log("could not find the drag's " + label + " position", null); }
            } catch (Throwable t) {
                failed = true;
                log("could not reach the drag's " + label + " position", t);
            }
        }
    }

    // ---------------------------------------------------------------- logging (failures only)

    private static volatile boolean failedOnce;

    static void logOnce(String text, Throwable t) {
        if (failedOnce) return;
        failedOnce = true;
        log(text, t);
    }

    static void log(String text, Throwable t) {
        try {
            if (t == null) MOD.log(text); else MOD.log(text, t);
        } catch (Throwable ignored) {
        }
    }
}
