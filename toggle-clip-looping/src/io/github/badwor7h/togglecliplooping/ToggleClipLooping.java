package io.github.badwor7h.togglecliplooping;

import bitwig.obf.TKQ; // a note or audio event selected in an editor: UIe() its clip
import bitwig.obf.TKq; // any clip: Xit() its loop is on, unz(boolean) sets it (as Bitwig's controller API does)
import bitwig.obf.aCZ; // the project view: MzH() the Inspector's selection, ROS() the focused panel's
import bitwig.obf.bjJ; // the clip launcher's selection: iMb() the clips in its selected slots and scenes
import bitwig.obf.bju; // a panel's selection: TaR() its items
import bitwig.obf.cxg; // a list value: Gef() its size, Gef(int) an item
import bitwig.obf.dwF; // a widget: Bqk(class) the widgets of a class below it
import bml.actions.ActionContext;
import bml.api.Bml;
import com.bitwig.flt.document.core.master.dEy; // an undoable change: beI(on, name) begins, Gef() finishes
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/** Turns Looping on or off for the selected clips, in the arranger, the clip launcher and the Editor panel. */
final class ToggleClipLooping {
    static final String ID = "toggle-clip-looping";
    static final String VERSION = "0.1.0";
    static final Bml.Mod MOD = Bml.mod(ID);

    private ToggleClipLooping() {
    }

    static void run(ActionContext context) {
        try {
            List<TKq> clips = selectedClips(context.widget());
            if (clips.isEmpty()) {
                toast("Select a clip to turn its looping on or off");
                return;
            }
            boolean on = false; // off on any clip: on for all; on for all: off
            for (TKq clip : clips) on |= !clip.Xit();
            set(clips, on);
        } catch (Throwable t) {
            MOD.log("failed", t);
            toast("Couldn't toggle the clip's looping");
        }
    }

    /** One Undo step, however many clips. */
    private static void set(List<TKq> clips, boolean on) {
        dEy undo = new dEy();
        if (!undo.beI(clips.get(0), "Toggle Clip Looping")) {
            MOD.log("the Undo step couldn't be started");
            toast("Couldn't toggle the clip's looping");
            return;
        }
        try {
            for (TKq clip : clips) {
                if (clip.Xit() != on) clip.unz(on);
            }
        } finally {
            undo.Gef();
        }
    }

    /** The clips the Inspector shows, or else those selected in the focused panel. */
    private static List<TKq> selectedClips(Object widget) {
        Object view = widget instanceof dwF window ? window.Bqk(aCZ.class).findFirst().orElse(null) : null;
        if (!(view instanceof aCZ project)) return List.of();
        List<TKq> clips = clips(project.MzH());
        return clips.isEmpty() ? clips(project.ROS()) : clips;
    }

    private static List<TKq> clips(bju selection) {
        Set<Object> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        List<TKq> clips = new ArrayList<>();
        if (selection instanceof bjJ launcher) {
            for (Object clip : launcher.iMb()) add(clip, seen, clips);
        } else if (selection != null) {
            cxg items = selection.TaR();
            int n = items == null ? 0 : items.Gef();
            for (int i = 0; i < n; i++) add(items.Gef(i), seen, clips);
        }
        return clips;
    }

    private static void add(Object item, Set<Object> seen, List<TKq> clips) {
        TKq clip = item instanceof TKq selected ? selected : item instanceof TKQ event ? event.UIe() : null;
        if (clip != null && seen.add(clip)) clips.add(clip);
    }

    private static void toast(String text) {
        try {
            bml.notifications.Notifications.toast(text);
        } catch (Throwable t) {
            MOD.log("toast failed", t);
        }
    }
}
