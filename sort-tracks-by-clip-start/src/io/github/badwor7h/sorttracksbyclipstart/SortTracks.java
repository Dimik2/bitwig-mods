package io.github.badwor7h.sorttracksbyclipstart;

import bitwig.obf.GRp; // a selection of document objects (here, of tracks)
import bitwig.obf.PiT; // a track; a group's own channel is one too
import bitwig.obf.VfZ; // a timed item on a lane (here a clip): ie() its start
import bitwig.obf.baQ; // a track list panel (the arranger's track headers)
import bitwig.obf.bju; // the view's selection object a selection menu opens on
import bitwig.obf.dwF; // a widget
import bitwig.obf.snd; // a lane's arranger contents: beI() its clips
import bitwig.obf.spA; // a track's lane: GGt() its arranger contents (IKw() would add the launcher's clips)
import bml.actions.ActionContext;
import bml.api.Bml;
import com.bitwig.flt.document.core.master.GJy; // a group of tracks; the project's top level is one too
import com.bitwig.flt.document.core.master.dEy; // an undoable change: beI(document, name) begins, Gef() finishes
import com.bitwig.flt.document.core.master.sJU; // an entry in a group's track list

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Arranger: Sort Tracks by Clip Start.
 *
 * The selected tracks trade places so that the one whose first arranger clip starts earliest is on top.
 * Each track list (the project's top level, or a group) is sorted on its own, so no track changes its
 * group. A selected group moves as one, by the earliest clip inside it. One Undo step.
 */
final class SortTracks {
    static final String ID = "sort-tracks-by-clip-start";
    static final String VERSION = "0.1.0";
    static final Bml.Mod MOD = Bml.mod(ID);

    private SortTracks() {
    }

    static boolean visible(ActionContext context) {
        try {
            GRp selection = selection(context);
            return selection != null && !lists(selection.MgQ()).isEmpty();
        } catch (RuntimeException | LinkageError failure) {
            fail("Couldn't read the track selection", failure);
            return false;
        }
    }

    static void run(ActionContext context) {
        try {
            GRp selection = selection(context);
            List<Object> selected = selection == null ? List.of() : new ArrayList<Object>(selection.MgQ());
            Map<GJy, List<sJU>> lists = lists(selected);
            if (lists.isEmpty()) {
                toast("Select two or more tracks to sort");
                return;
            }
            Map<GJy, List<sJU>> orders = new LinkedHashMap<>();
            lists.forEach((group, tracks) -> {
                List<sJU> now = tracks(group);
                Map<sJU, Double> starts = new IdentityHashMap<>();
                for (sJU track : tracks) starts.put(track, firstClip(track));
                List<sJU> order = SortPlan.<sJU>order(now, tracks, starts::get);
                if (!same(now, order)) orders.put(group, order);
            });
            if (orders.isEmpty()) {
                toast("The selected tracks are already in order");
                return;
            }
            dEy undo = new dEy();
            if (!undo.beI(orders.keySet().iterator().next().cc_(), "Sort Tracks by Clip Start")) {
                MOD.log("the Undo step couldn't be started");
                toast("Couldn't sort the tracks");
                return;
            }
            try {
                orders.forEach(SortTracks::apply);
            } finally {
                undo.Gef();
            }
            selection.beI(selected); // moving a track drops it from the selection, so Bitwig's own drag does this too
        } catch (Throwable failure) {
            fail("Couldn't sort the tracks", failure);
            toast("Couldn't sort the tracks. Undo puts back anything that moved");
        }
    }

    /** Moves tracks into the wanted order, as Bitwig's own drag does: out of the group's order, then back in at a place. */
    private static void apply(GJy group, List<sJU> order) {
        for (int i = 0; i < order.size(); i++) {
            sJU track = order.get(i);
            if (group.xDy().get(i) == track) continue; // everything above i is in place already
            group.Gef((sJU) track); // out of the order; the group still owns it
            group.beI((sJU) track, i); // back in at its place
        }
    }

    /** The start of the earliest arranger clip on the track, or on any track inside the group; infinite if there's none. */
    private static double firstClip(sJU track) {
        double first = Double.POSITIVE_INFINITY;
        if (track instanceof GJy group) {
            for (sJU child : tracks(group)) first = Math.min(first, firstClip(child));
            return first;
        }
        spA lane = track.bU_();
        snd clips = lane == null ? null : lane.GGt();
        if (clips == null) return first;
        for (Object item : clips.beI()) {
            if (item instanceof VfZ clip) first = Math.min(first, clip.ie());
        }
        return first;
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

    /** The selected tracks by the group they're in, only where there are two or more to sort. */
    private static Map<GJy, List<sJU>> lists(List<?> selected) {
        Map<GJy, List<sJU>> lists = new LinkedHashMap<>();
        for (Object item : selected) {
            if (!(item instanceof sJU track)) continue;
            GJy group = track.QJW(); // the group holding it
            if (group != null && item instanceof PiT && group.smz() == item) { // a group selected as its own channel
                track = group;
                group = group.QJW();
            }
            if (group == null) continue; // the project's top level or its master
            if (!group.xDy().contains(track)) continue; // an effect track
            List<sJU> tracks = lists.computeIfAbsent(group, g -> new ArrayList<>());
            if (!tracks.contains(track)) tracks.add(track);
        }
        lists.values().removeIf(tracks -> tracks.size() < 2);
        return lists;
    }

    /** The group's tracks and nested groups, top to bottom, without its effect tracks. */
    private static List<sJU> tracks(GJy group) {
        List<sJU> tracks = new ArrayList<>();
        for (Object child : group.xDy()) tracks.add((sJU) child);
        return tracks;
    }

    private static boolean same(List<sJU> a, List<sJU> b) {
        if (a.size() != b.size()) return false;
        for (int i = 0; i < a.size(); i++) if (a.get(i) != b.get(i)) return false;
        return true;
    }

    // ---------------------------------------------------------------- feedback and logging

    private static void toast(String text) {
        try {
            bml.notifications.Notifications.toast(text);
        } catch (Throwable failure) {
            fail("toast failed", failure);
        }
    }

    private static void fail(String what, Throwable failure) {
        MOD.log(what, failure);
    }
}
