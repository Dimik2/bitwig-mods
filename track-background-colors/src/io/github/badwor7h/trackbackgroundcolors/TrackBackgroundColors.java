package io.github.badwor7h.trackbackgroundcolors;

import bitwig.obf.SZB; // a color
import bitwig.obf.YDC; // what a timeline lane shows
import bitwig.obf.drf; // Bitwig's UI toolkit, with its UI thread
import bml.api.Arg;
import bml.api.At;
import bml.api.Bml;
import bml.api.Hook;
import bml.api.Return;
import bml.api.This;
import bml.preferences.Preferences;
import com.bitwig.flt.document.core.iface.uVN; // a group track
import com.bitwig.flt.document.core.iface.zCn; // a track or group track
import com.bitwig.flt.document.core.master.rMD; // a track's stored values
import com.bitwig.flt.document.core.master.sJU; // a track or group track, as the project holds it
import com.bitwig.flt.widget.core.timeline.btF; // a track's lane in the arranger
import com.bitwig.flt.widget.core.timeline.yT; // a group's own lane
import com.bitwig.flt.widget.core.timeline.zsx; // any timeline lane

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.WeakHashMap;

/** Arranger: chooses the color behind each track's clips. Only drawing: nothing in the project changes. */
public final class TrackBackgroundColors {
    static final String ID = "track-background-colors";
    static final String VERSION = "0.1.0";
    static final Bml.Mod MOD = Bml.mod(ID);

    /** Bitwig's own: 9% of the group's color over the lane's grey. */
    static final int STOCK_STRENGTH = 9;
    static final int MAX_STRENGTH = 50;

    private static volatile int mode = clamp(MOD.settings().getInt("mode", Pick.PARENT), Pick.PARENT, Pick.NONE);
    private static volatile int strength = clamp(MOD.settings().getInt("strength", STOCK_STRENGTH), 1, MAX_STRENGTH);
    private static volatile boolean groupsToo = MOD.settings().getBoolean("groups_too", false);

    /** The lanes drawn so far, to redraw them. */
    private static final Set<btF> LANES = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    private static final Set<String> FAILED = Collections.synchronizedSet(new HashSet<>());
    private static volatile boolean redrawing;

    private static final Pick.Tracks<zCn> TRACKS = new Pick.Tracks<>() {
        @Override
        public zCn group(zCn track) {
            zCn group = track.oHY(); // the group it's in
            return group == null || group.oHY() == null ? null : group; // the outermost one is the project itself
        }

        @Override
        public boolean isGroup(zCn track) {
            return track instanceof uVN && track.oHY() != null;
        }
    };

    private TrackBackgroundColors() {
    }

    /** A lane's background color, which Bitwig asks for each time it draws the lane. */
    @Hook(target = btF.class, method = "mI_()LSZB;", at = At.WRAP_RETURN, allReturns = true, id = "lane-background")
    public static SZB background(@Return SZB stock, @This btF lane) {
        try {
            LANES.add(lane);
            if (isStock()) return stock;
            YDC shown = lane.VmZ(); // what the lane shows
            zCn track = shown == null ? null : shown.ho_(); // the track it belongs to
            if (track == null) return stock;
            // A group's own row names the group's master track, which is inside the group: take the group itself
            if (lane instanceof yT && !TRACKS.isGroup(track) && TRACKS.group(track) != null) track = track.oHY();
            zCn source = Pick.source(mode, groupsToo, track, TRACKS);
            // In Bitwig's own mode an uncolored group tints its tracks grey; elsewhere no color means no tint
            boolean tint = source != null && (mode == Pick.PARENT || hasColor(source));
            SZB plain = zsx.Gef(lane); // the lane's grey, from the theme and Bitwig's Contrast settings
            return tint ? plain.beI(source.mYH(), strength / 100f) : plain; // mixed with the color Bitwig shows for the track
        } catch (RuntimeException | LinkageError failure) {
            fail("choosing a lane's color", failure);
            return stock;
        }
    }

    /** A track's shown color changed. Bitwig only redraws lanes for the colors it uses itself. */
    @Hook(target = sJU.class, method = "MgQ(LSZB;)V", at = At.ENTRY, id = "track-color-changed")
    public static void colorChanged(@Arg(0) SZB before) {
        if (!isStock()) redrawLanes();
    }

    private static boolean isStock() {
        return mode == Pick.PARENT && strength == STOCK_STRENGTH && !groupsToo;
    }

    /** Whether the track, or the group it takes its color from, has been given a color. */
    private static boolean hasColor(zCn track) {
        for (zCn t = track; t != null; t = t.oHY()) {
            if (!(t instanceof rMD)) return true;
            if (!((rMD) t).LdK()) return !((rMD) t).Gak().iMb(); // not its group's color: its own, unless that's the transparent "none"
        }
        return false;
    }

    // ---- Settings

    static int mode() { return mode; }

    static int strength() { return strength; }

    static boolean groupsToo() { return groupsToo; }

    static boolean tints() { return mode != Pick.NONE; }

    /** Tracks' own color and Group tracks only already say what group tracks do. */
    static boolean groupsTooApplies() { return mode == Pick.PARENT || mode == Pick.TOP; }

    static void setMode(int value) {
        mode = clamp(value, Pick.PARENT, Pick.NONE);
        MOD.settings().putInt("mode", mode);
        redrawLanes();
        try {
            Preferences.refreshSettings(); // greys out what doesn't apply
        } catch (LinkageError older) {
            // before Framework: Settings 1.3
        }
    }

    static void setStrength(double value) {
        strength = clamp((int) Math.round(value), 1, MAX_STRENGTH);
        MOD.settings().putInt("strength", strength);
        redrawLanes();
    }

    static void setGroupsToo(boolean value) {
        groupsToo = value;
        MOD.settings().putBoolean("groups_too", value);
        redrawLanes();
    }

    // ---- Redrawing

    /** Redraws the lanes once, however many colors changed before Bitwig's UI thread gets to it. */
    private static void redrawLanes() {
        if (redrawing) return;
        redrawing = true;
        try {
            drf.EO().asyncExec(() -> { // later, on Bitwig's UI thread
                redrawing = false;
                try {
                    for (btF lane : new ArrayList<>(LANES)) {
                        if (lane.vTn()) lane.OCx(); // on screen: redraw all of it
                    }
                } catch (RuntimeException | LinkageError failure) {
                    fail("redrawing the lanes", failure);
                }
            });
        } catch (RuntimeException | LinkageError failure) {
            redrawing = false;
            fail("asking for a redraw", failure);
        }
    }

    // ---- Helpers

    private static int clamp(int value, int low, int high) { return Math.max(low, Math.min(high, value)); }

    /** Each problem once: this runs while Bitwig draws. */
    private static void fail(String what, Throwable failure) {
        if (FAILED.add(what)) MOD.log(what + " failed", failure);
    }
}
