package io.github.badwor7h.selectgrouptracks;

import bitwig.obf.GRp; // a selection of document objects (here, of tracks)
import bitwig.obf.PiT; // a track; a group's own channel is one too
import bitwig.obf.baQ; // a track list panel (the arranger's track headers)
import bitwig.obf.bju; // the view's selection object a selection menu opens on
import bitwig.obf.dwF; // a widget
import bml.actions.ActionContext;
import bml.api.Bml;
import com.bitwig.flt.document.core.master.GJy; // a group of tracks; the project's top level is one too
import com.bitwig.flt.document.core.master.sJU; // an entry in a group's track list

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Arranger: Select All Tracks in this Group.
 *
 * From the track menu of a group, the selection becomes every track inside it, at any depth:
 * its tracks, the groups nested in it and their tracks. The group itself is left out. From the
 * menu of a track inside a group, "this group" is the group holding it. With several tracks
 * selected, the tracks of each of their groups are selected together.
 */
final class SelectGroupTracks {
    static final String ID = "select-group-tracks";
    static final String VERSION = "0.1.0";
    static final Bml.Mod MOD = Bml.mod(ID);

    private static boolean failureLogged;

    private SelectGroupTracks() {
    }

    static boolean visible(ActionContext context) {
        try {
            GRp selection = selection(context);
            if (selection == null) return false;
            List<GJy> groups = groups(selection);
            return !groups.isEmpty();
        } catch (RuntimeException | LinkageError failure) {
            fail("Couldn't read the track selection", failure);
            return false;
        }
    }

    static void run(ActionContext context) {
        try {
            GRp selection = selection(context);
            if (selection == null) {
                debug("run: no track selection (menu " + context.menu() + ", widget " + name(context.widget()) + ")");
                return;
            }
            List<?> before = selection.MgQ();
            List<GJy> groups = groups(selection);
            if (groups.isEmpty()) {
                debug("run: no group in " + describe(before));
                return;
            }
            boolean asChannels = groupsSelectedAsChannels(before);
            Set<Object> tracks = new LinkedHashSet<>();
            for (GJy group : groups) collect(group, asChannels, tracks);
            if (tracks.isEmpty()) {
                debug("run: the group has no tracks");
                return;
            }
            selection.beI(new ArrayList<>(tracks)); // replace the selection with these
        } catch (RuntimeException | LinkageError failure) {
            fail("Couldn't select the group's tracks", failure);
        }
    }

    /** The track selection: of the menu, or of the window's track list for a shortcut or the Commander. */
    private static GRp selection(ActionContext context) {
        if (context.selection() instanceof bju view) return view.unz(); // the selection behind the view
        if (context.widget() instanceof dwF window) {
            Object list = window.Bqk(baQ.class).findFirst().orElse(null); // first track list below the window
            if (list instanceof baQ tracks) return tracks.vlg(); // the project's track selection
        }
        return null;
    }

    /** The groups the selected items stand for, each once, in selection order. */
    private static List<GJy> groups(GRp selection) {
        List<GJy> groups = new ArrayList<>();
        for (Object item : selection.MgQ()) {
            GJy group = groupOf(item);
            if (group != null && !groups.contains(group)) groups.add(group);
        }
        return groups;
    }

    /** A group item, a group's own channel, or a track inside a group: that group. Otherwise null. */
    private static GJy groupOf(Object item) {
        if (!(item instanceof sJU entry)) return null;
        GJy root = entry.cc_().svk(); // the project's top level
        if (item instanceof GJy group) return group == root ? null : group;
        GJy parent = entry.QJW(); // the group holding it
        if (parent == null || parent == root) return null;
        return parent;
    }

    /** True if a selected group shows in the selection as its own channel rather than as the group. */
    private static boolean groupsSelectedAsChannels(List<?> items) {
        for (Object item : items) {
            if (item instanceof PiT track && track.QJW() != null && track.QJW().smz() == track) return true;
        }
        return false;
    }

    /** Every track inside the group, nested groups and their tracks included, in arranger order. */
    private static void collect(GJy group, boolean asChannels, Set<Object> out) {
        for (Object child : group.xDy()) { // the group's track list
            if (child instanceof GJy nested) {
                out.add(asChannels && nested.smz() != null ? nested.smz() : nested); // smz: the group's own channel
                collect(nested, asChannels, out);
            } else if (child != null) {
                out.add(child);
            }
        }
    }

    private static void fail(String what, Throwable failure) {
        if (failureLogged) return;
        failureLogged = true;
        MOD.log(what, failure);
    }

    private static String describe(List<?> items) {
        StringBuilder text = new StringBuilder().append(items.size()).append(" [");
        for (int i = 0; i < items.size() && i < 8; i++) {
            if (i > 0) text.append(", ");
            text.append(name(items.get(i)));
        }
        return text.append(items.size() > 8 ? ", ...]" : "]").toString();
    }

    private static String name(Object o) {
        return o == null ? "null" : o.getClass().getName();
    }

    /** A note in Bitwig's log, for when something doesn't work as expected. */
    static void debug(String line) {
        MOD.log(line);
    }
}
