package io.github.badwor7h.consolidatenotes;

import bitwig.obf.Pb; // a note clip (arranger clip content); ie() its start in the arrangement
import bitwig.obf.Pws; // an editor (Tracks view: ho3), with the tempo map
import bitwig.obf.TKQ; // a selected note or event in an editor: LYs()/SQL() its start and end in the arrangement
import bitwig.obf.bju; // a selection in an editor (what a selection menu is opened on)
import bitwig.obf.bjw; // an editor's model
import bitwig.obf.cxg; // a list value: a selection's items
import bitwig.obf.spA; // a track's arranger lane
import bitwig.obf.vtX; // the arranger's time-range operations: beI(lanes, start, end, editor) is Consolidate
import bml.actions.ActionContext;
import bml.api.Bml;
import com.bitwig.flt.document.core.master.sJU; // a track
import com.bitwig.flt.widget.core.timeline.SYP; // what every timeline editor widget extends
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Consolidate on selected notes: the arrangement range from the first selected note's start to the last
 * one's end becomes one clip on each of their tracks, as Bitwig's Consolidate does on a time selection.
 */
final class ConsolidateNotes {
    static final String ID = "consolidate-notes";
    static final String VERSION = "0.2.0";
    static final Bml.Mod MOD = Bml.mod(ID);

    private ConsolidateNotes() {
    }

    static void run(ActionContext context) {
        try {
            log("run: kind=" + context.selectionKind() + " selection=" + cls(context.selection())
                + " widget=" + cls(context.widget()));
            bju selection = selectionOf(context);
            if (selection == null) {
                log("no editor selection: nothing to do");
                return;
            }
            List<TKQ> items = items(selection);
            double start = Double.POSITIVE_INFINITY;
            double end = Double.NEGATIVE_INFINITY;
            Pws editor = null;
            Map<sJU, spA> lanes = new LinkedHashMap<>();
            for (TKQ item : items) {
                Pb clip = item.UIe();
                if (clip == null) {
                    log("item without a clip, skipped: " + cls(item.BZt()));
                    continue;
                }
                Object launcher = null;
                try {
                    launcher = clip.udB();
                } catch (Throwable t) {
                    log("udB failed: " + t);
                }
                if (launcher != null) {
                    log("item in a launcher clip (" + cls(launcher) + "): skipped");
                    continue;
                }
                double s = item.LYs();
                double e = item.SQL();
                sJU track = clip.vNR();
                log("item " + cls(item.BZt()) + " " + s + " .. " + e + " clip start " + clip.ie()
                    + " track " + cls(track) + " editor " + cls(item.ccv()));
                if (!(e > s) || track == null) {
                    continue;
                }
                start = Math.min(start, s);
                end = Math.max(end, e);
                if (editor == null) {
                    editor = item.ccv();
                }
                if (!lanes.containsKey(track)) {
                    lanes.put(track, track.bU_());
                }
            }
            if (lanes.isEmpty() || !(end > start)) {
                log("nothing to consolidate (" + items.size() + " items)");
                return;
            }
            List<spA> list = new ArrayList<>(lanes.values());
            vtX ops = vtX.Gak();
            boolean can = ops.sCA(list, start, end);
            log("consolidate " + start + " .. " + end + " on " + list.size() + " track(s), can=" + can
                + ", editor " + cls(editor));
            if (!can) {
                return;
            }
            ops.beI(list, start, end, editor); // one Undo step: Bitwig's own
            log("done");
        } catch (Throwable t) {
            log("failed", t);
        }
    }

    /** From a right-click menu, the selection it was opened on; from a shortcut, the bound note editor's. */
    private static bju selectionOf(ActionContext context) {
        if (context.selection() instanceof bju selection) {
            return selection;
        }
        if (context.widget() instanceof SYP widget) {
            bjw model = widget.mB_(); // the editor's model
            return model != null ? model.MgQ() : null; // its selection
        }
        return null;
    }

    private static List<TKQ> items(bju selection) {
        List<TKQ> items = new ArrayList<>();
        cxg list = selection.TaR(); // the selected items
        int n = list.Gef();
        for (int i = 0; i < n; i++) {
            Object item = list.Gef(i);
            if (item instanceof TKQ tkq) {
                items.add(tkq);
            } else {
                log("selected item not a note/event: " + cls(item));
            }
        }
        log(n + " selected item(s), " + items.size() + " notes/events");
        return items;
    }

    static boolean hasItems(ActionContext context) {
        try {
            bju selection = selectionOf(context);
            return selection != null && selection.TaR().Gef() > 0;
        } catch (Throwable t) {
            return true;
        }
    }

    private static String cls(Object o) {
        return o == null ? "null" : o.getClass().getName();
    }

    static void log(String s) {
        MOD.log(s);
    }

    static void log(String s, Throwable t) {
        MOD.log(s, t);
    }
}
