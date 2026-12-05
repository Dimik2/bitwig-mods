package io.github.badwor7h.looptotime;

import bitwig.obf.Exo; // the arranger's editor
import bitwig.obf.Pws; // an editor (arranger, Editor views, launcher): fQ_() its loop, nhI() its time selection
import bitwig.obf.bju;
import bitwig.obf.dwF; // a widget: oRH() its parent // a selection in an editor (what a selection menu is opened on); lU_() its model
import bitwig.obf.bjw; // an editor's model: mR_() the editor
import bitwig.obf.hmr; // an editor's time selection: beI(lanes), beI(start, end), MgQ() its lanes
import bitwig.obf.iC2; // a loop range: ie() start, oiY() end (beats)
import bml.actions.ActionContext;
import bml.api.Bml;
import com.bitwig.flt.document.core.iface.bMt; // a project
import com.bitwig.flt.document.core.iface.uVN; // a group of tracks (the project's root, a group track)
import com.bitwig.flt.document.core.master.CmH; // the project document
import com.bitwig.flt.document.core.master.sJU; // a track
import com.bitwig.flt.widget.core.timeline.SYP; // what every timeline editor widget extends
import java.util.ArrayList;
import java.util.List;

/**
 * The reverse of Bitwig's "Loop Time Selection": the editor's loop range becomes its time selection,
 * done the way Bitwig turns an object selection into a time selection (Pws.ogS): set the lanes, then the
 * range, then switch the editor to time selection.
 */
final class LoopToTime {
    static final String ID = "loop-to-time-selection";
    static final String VERSION = "0.1.0";
    static final Bml.Mod MOD = Bml.mod(ID);

    private LoopToTime() {
    }

    static void run(ActionContext context) {
        try {
            Object sel = context.selection();
            log("run: kind=" + context.selectionKind() + " selection=" + cls(sel) + " widget=" + cls(context.widget()));
            Pws editor = editorOf(context);
            if (editor == null) {
                log("no editor found: nothing to do");
                return;
            }
            iC2 loop = editor.fQ_();
            if (loop == null) {
                log("editor " + cls(editor) + " has no loop range");
                return;
            }
            double start = loop.ie();
            double end = loop.oiY();
            log("editor " + cls(editor) + " loop " + start + " .. " + end);
            if (!(end > start)) {
                log("empty loop: nothing to do");
                return;
            }
            hmr time = editor.nhI();
            List<?> current = time.MgQ();
            log("time selection before: " + time.scr() + " .. " + time.ZRB() + ", lanes " + describe(current));
            List<Object> lanes = new ArrayList<>(current == null ? List.of() : current);
            if (lanes.isEmpty() && editor instanceof Exo) {
                lanes.addAll(allTrackLanes(editor.Q1()));
                log("no lanes selected: using all " + lanes.size() + " track lanes " + describe(lanes));
            }
            if (lanes.isEmpty()) {
                log("no lanes to select");
                return;
            }
            time.beI(lanes);
            time.beI(start, end);
            editor.Bqk(true); // switch the editor to time selection, as Bitwig does after setting one
            log("time selection after: " + time.scr() + " .. " + time.ZRB() + ", lanes " + describe(time.MgQ()));
        } catch (Throwable t) {
            log("failed", t);
        }
    }

    /** From the right-click menu: the editor whose loop was clicked. From a shortcut: the focused timeline's. */
    private static Pws editorOf(ActionContext context) {
        bjw model = null;
        if (context.selection() instanceof bju selection) {
            model = selection.lU_();
        } else {
            SYP timeline = timelineOf(context.widget());
            if (timeline != null) {
                model = timeline.mB_();
            }
        }
        if (model == null) {
            log("no editor model");
            return null;
        }
        Object editor = model.mR_();
        log("model " + cls(model) + " editor " + cls(editor));
        return editor instanceof Pws pws ? pws : null;
    }

    /** The shortcut's widget, or the first timeline editor widget around it. */
    private static SYP timelineOf(Object widget) {
        Object w = widget;
        for (int i = 0; w != null && i < 64; i++) {
            if (w instanceof SYP timeline) {
                return timeline;
            }
            w = w instanceof dwF d ? d.oRH() : null;
        }
        log("no timeline widget around " + cls(widget));
        return null;
    }

    private static List<Object> allTrackLanes(CmH project) {
        List<Object> out = new ArrayList<>();
        try {
            uVN root = ((bMt) project).EVg();
            walk(root, out);
        } catch (Throwable t) {
            log("could not list the tracks", t);
        }
        return out;
    }

    private static void walk(uVN group, List<Object> out) {
        for (Object o : group.bcT()) {
            if (o instanceof sJU track) {
                Object lane = track.bU_();
                if (lane != null) {
                    out.add(lane);
                }
            }
            if (o instanceof uVN sub) {
                walk(sub, out);
            }
        }
    }

    private static String describe(List<?> list) {
        if (list == null) {
            return "null";
        }
        StringBuilder b = new StringBuilder().append(list.size()).append(" [");
        for (int i = 0; i < list.size() && i < 4; i++) {
            b.append(i == 0 ? "" : ", ").append(cls(list.get(i)));
        }
        return b.append(list.size() > 4 ? ", …]" : "]").toString();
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
