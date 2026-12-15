package io.github.badwor7h.solothroughmutedgroups;

import bitwig.obf.CHK; // a boolean parameter: its value and its gui (button) value
import bitwig.obf.Q2A; // a track's mixer module (volume, pan, mute, solo)
import bitwig.obf.nCQ; // a track's mixer module, the one a solo click toggles
import bitwig.obf.oKd; // the panel whose Solo toggles the selected tracks
import bitwig.obf.t2z; // a mixer's Mute parameter, with its automation state
import bml.api.At;
import bml.api.Bml;
import bml.api.Hook;
import bml.api.This;
import com.bitwig.flt.document.core.master.CmH; // the project's track tree
import com.bitwig.flt.document.core.master.GJy; // a group of tracks; the project's top level is one too
import com.bitwig.flt.document.core.master.sJU; // an entry in a group's track list (a track or a group)

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Mixer: Solo Plays Through Muted Groups.
 *
 * Bitwig keeps a soloed track silent when a group around it is muted, because the group's mute
 * sits on the group's own channel, which the track's audio passes through. After every solo
 * toggle this mod walks the project's groups: a muted group with a soloed track (or soloed
 * group) anywhere inside it is unmuted and remembered; a remembered group with nothing soloed
 * inside it anymore is muted again. The changes are made in the same step as the solo click.
 */
public final class SoloThroughMutedGroups {
    static final String ID = "solo-through-muted-groups";
    static final String VERSION = "0.1.0";
    static final Bml.Mod MOD = Bml.mod(ID);
    private static final boolean DEBUG = VERSION.contains("dev");

    /**
     * Groups this mod unmuted, to mute again when their solo ends, each with whether its Mute was
     * following automation then (so automation control is restored too). Weak, so closed projects drop out.
     */
    private static final Map<GJy, Boolean> LIFTED = new WeakHashMap<>();

    /** Mute parameters set to muted just for the file being written, with their own values to put back. */
    private static final List<Saved> SAVING = new ArrayList<>();

    private record Saved(t2z mute, boolean value, boolean gui) {
    }

    /** The two stored values of a boolean parameter, written directly during a save so nothing else hears it. */
    private static Field valueField;
    private static Field guiField;
    private static boolean fieldsLooked;

    private static boolean busy;
    private static boolean failureLogged;

    private SoloThroughMutedGroups() {
    }

    /** A solo click, the Solo commands (exclusive or not) and a controller's solo button all end here. */
    @Hook(target = nCQ.class, method = "beI(Z)V", at = At.BEFORE_RETURN, id = "solo-toggled")
    public static void soloToggled(@This nCQ mixer) {
        try {
            sJU entry = mixer.HGy(); // the track this mixer belongs to
            if (entry == null) return;
            update(entry.cc_().svk(), "solo toggle");
        } catch (RuntimeException | LinkageError failure) {
            fail("Couldn't update the groups after a solo", failure);
        }
    }

    /** Solo on the panel of the selected tracks. */
    @Hook(target = oKd.class, method = "jTs()V", at = At.BEFORE_RETURN, id = "selection-solo-toggled")
    public static void selectionSoloToggled(@This oKd panel) {
        try {
            CmH tree = panel.gH_();
            if (tree == null) return;
            update(tree.svk(), "selection solo");
        } catch (RuntimeException | LinkageError failure) {
            fail("Couldn't update the groups after a solo of the selection", failure);
        }
    }

    /**
     * Saving the project writes the open project as it is. So that the file keeps the groups'
     * own Mute, the stored Mute values of the groups this mod unmuted are set back to muted just
     * while the file is written. They're written directly, not through the parameter, so the
     * audio, the mixer, undo history and the project's unsaved state never see the change.
     */
    @Hook(target = com.bitwig.flt.app.y.class, method = "BCC()V", at = At.ENTRY, id = "save-start")
    public static void saveStarting() {
        try {
            SAVING.clear();
            if (!fields()) {
                debug("save: stored Mute values not reachable, the file keeps these groups unmuted");
                return;
            }
            for (GJy group : new ArrayList<>(LIFTED.keySet())) {
                t2z mute = muteOf(group);
                if (mute == null || mute.dvk()) continue; // muted again by hand or by undo: saved as it is
                SAVING.add(new Saved(mute, valueField.getBoolean(mute), guiField.getBoolean(mute)));
                guiField.setBoolean(mute, true);
                valueField.setBoolean(mute, true);
            }
            if (!SAVING.isEmpty()) debug("save: " + SAVING.size() + " group(s) written as muted");
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            putBack();
            fail("Couldn't keep the groups muted in the saved file", failure);
        }
    }

    /** ...and put back once it's written. */
    @Hook(target = com.bitwig.flt.app.y.class, method = "BCC()V", at = At.BEFORE_RETURN, id = "save-end")
    public static void saveFinished() {
        putBack();
    }

    private static void putBack() {
        try {
            for (Saved saved : SAVING) {
                guiField.setBoolean(saved.mute(), saved.gui());
                valueField.setBoolean(saved.mute(), saved.value());
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            fail("Couldn't put the groups' Mute back after the save", failure);
        } finally {
            SAVING.clear();
        }
    }

    private static boolean fields() {
        if (!fieldsLooked) {
            fieldsLooked = true;
            try {
                Field value = CHK.class.getDeclaredField("unz");
                Field gui = CHK.class.getDeclaredField("Bqk");
                if (value.getType() == boolean.class && gui.getType() == boolean.class) {
                    value.setAccessible(true);
                    gui.setAccessible(true);
                    valueField = value;
                    guiField = gui;
                }
            } catch (ReflectiveOperationException | RuntimeException failure) {
                fail("Couldn't reach the stored Mute values", failure);
            }
        }
        return valueField != null;
    }

    private static t2z muteOf(GJy group) {
        Q2A mixer = group.fxI();
        return mixer == null ? null : mixer.sM3();
    }

    private static void update(GJy root, String why) {
        if (root == null || busy) return;
        busy = true;
        try {
            walk(root, root, why);
        } finally {
            busy = false;
        }
    }

    /** Lifts or restores the groups inside {@code group}; true if anything inside it is soloed. */
    private static boolean walk(GJy group, GJy root, String why) {
        boolean soloInside = false;
        Object ownChannel = group.smz(); // the group's own channel: its solo doesn't lift its own mute
        for (Object child : group.xDy()) { // the group's track list
            if (child == ownChannel) continue;
            if (child instanceof GJy nested) {
                boolean nestedSolo = walk(nested, root, why);
                if (soloed(nested)) nestedSolo = true; // the nested group itself is soloed
                if (nestedSolo) soloInside = true;
            } else if (child instanceof sJU track && soloed(track)) {
                soloInside = true;
            }
        }
        if (group != root) settle(group, soloInside, why);
        return soloInside;
    }

    private static void settle(GJy group, boolean soloInside, String why) {
        t2z mute = muteOf(group);
        if (mute == null) return;
        boolean muted = mute.dvk();
        if (soloInside && muted) {
            boolean automated = mute.ckt() && !mute.Fhl(); // has automation, and it's in control
            mute.Gef(false);
            LIFTED.put(group, automated);
            debug(why + ": unmuted " + name(group) + (automated ? " (automated)" : ""));
        } else if (!soloInside && LIFTED.containsKey(group)) {
            boolean automated = Boolean.TRUE.equals(LIFTED.remove(group));
            if (!muted) mute.Gef(true);
            if (automated) mute.LXi(); // Restore Automation Control, as its button does
            debug(why + ": muted " + name(group) + " again" + (automated ? ", automation restored" : ""));
        }
    }

    private static boolean soloed(sJU entry) {
        Q2A mixer = entry.fxI();
        return mixer != null && mixer.tWW();
    }

    private static String name(GJy group) {
        try {
            return "group " + Integer.toHexString(System.identityHashCode(group)) + " (" + group + ")";
        } catch (RuntimeException e) {
            return "group " + Integer.toHexString(System.identityHashCode(group));
        }
    }

    private static void fail(String what, Throwable failure) {
        if (failureLogged) return;
        failureLogged = true;
        MOD.log(what, failure);
        debug(what + ": " + failure);
    }

    /** Test builds only: a line in ~/Developer/bitwig-jar/solo-through-muted-groups-debug.log. */
    static void debug(String line) {
        if (!DEBUG) return;
        try {
            Path dir = Path.of(System.getProperty("user.home"), "Developer", "bitwig-jar");
            Files.createDirectories(dir);
            try (PrintWriter out = new PrintWriter(new FileWriter(dir.resolve(ID + "-debug.log").toFile(), true))) {
                out.println(LocalTime.now() + " " + line);
            }
        } catch (IOException | RuntimeException ignored) {
            // the log is only for testing
        }
    }
}
