package io.github.badwor7h.missingfiles;

import bitwig.obf.DyF;  // an audio clip (or an audio event inside one)
import bitwig.obf.Epk;  // a clip's content, shared by linked clips
import bitwig.obf.GRp;  // a selection model
import bitwig.obf.aCZ;  // the project window's main widget, which runs arranger actions
import bitwig.obf.bjs;  // a timeline's clip selection
import bitwig.obf.bkb;  // the arranger's selection group
import bitwig.obf.bjw;  // a timeline's selection group (clips, time, and the arranger editor)
import bitwig.obf.cMk;  // the Project panel's file list (missing files and the rest)
import bitwig.obf.dMt;  // a context menu
import bitwig.obf.dom;  // a Bitwig action
import bitwig.obf.drf;  // Bitwig's UI
import bitwig.obf.dwF;  // a widget
import bitwig.obf.eoq;  // a row of the file list
import bitwig.obf.poA;  // an audio event that plays a sample
import bitwig.obf.spA;  // an arranger lane
import bitwig.obf.ZSE;  // a selection's list of objects
import com.bitwig.flt.document.core.iface.ClS; // a place a file is used, as the file list shows it
import com.bitwig.flt.document.core.iface.rMD; // a file the project uses
import com.bitwig.flt.document.core.master.fRJ; // a sample reference
import com.bitwig.flt.document.core.master.oeQ; // anything that points at one of the project's files
import com.bitwig.ramona.core.IqI;
import com.bitwig.ramona.core.m1k;
import com.bitwig.ramona.core.ytz;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Show Clips in Arrangement, in the right-click menu of the Project panel's file list: finds every
 * arranger audio clip that plays the clicked file (or the selected files), missing or not, selects
 * those clips, zooms the arranger to them and flashes them.
 */
final class ShowClips {
    static final String LABEL = "Show Clips in Arrangement";
    /** The action that gives the menu row its label and icon. Stored in users' shortcut settings: never change it. */
    static final String ACTION_ID = "missing_files_show_clips_in_arrangement";

    private ShowClips() { }

    static void addTo(dMt menu, cMk list, eoq row, List<?> rows) {
        List<rMD> files = files(row, rows);
        if (files.isEmpty()) return;
        menu.fpX();
        Runnable run = () -> show(list, files);
        dom action = drf.EO().mEL(ACTION_ID); // gives the row its label and icon
        if (action != null) menu.Gef(action, run);
        else menu.beI(LABEL, run);
        FindFiles.addTo(menu, list, files);
    }

    /** The clicked row's file, or every selected file when the clicked row is one of the selected rows. */
    static List<rMD> files(eoq row, List<?> rows) {
        List<rMD> out = new ArrayList<>();
        rMD clicked = file(row);
        boolean inSelection = false;
        if (rows != null && clicked != null) {
            for (Object r : rows) if (file(r) == clicked) inSelection = true;
        }
        if (inSelection) {
            for (Object r : rows) {
                rMD f = file(r);
                if (f != null && !containsSame(out, f)) out.add(f);
            }
        } else if (clicked != null) {
            out.add(clicked);
        }
        return out;
    }

    /** A row's file: the file itself, or the file of a "used by" row under it. */
    static rMD file(Object o) {
        if (o instanceof eoq q) o = q.Gef();
        if (o instanceof rMD f) return f;
        if (o instanceof ClS c) return c.BBg();
        return null;
    }

    // ---------------------------------------------------------------- finding the clips

    static void show(cMk list, List<rMD> files) {
        try {
            String name = files.size() == 1 ? name(files.get(0)) : files.size() + " files";
            ytz root = documentRoot(files.get(0));
            if (!(root instanceof IqI tree)) {
                toast("Couldn't find the project of " + name);
                return;
            }
            List<DyF> clips = clipsUsing(tree, files);
            if (clips.isEmpty()) {
                toast("No clips in the arrangement use " + name);
                return;
            }
            Arranger arranger = arranger(list);
            if (arranger == null) {
                toast(count(clips.size()) + " in the arrangement use " + name + ", but the arranger wasn't found to select them");
                return;
            }
            // after the menu has closed and the file list has handled the click
            drf.EO().asyncExec(() -> reveal(arranger, clips, name));
        } catch (RuntimeException | LinkageError failure) {
            fail(LABEL + " failed", failure);
            toast(LABEL + " failed: " + failure);
        }
    }

    /** Arranger clips that play any of these files, in the order the project holds them. */
    static List<DyF> clipsUsing(IqI tree, List<rMD> files) {
        Set<Object> targets = identitySet();
        targets.addAll(files);

        List<DyF> clips = new ArrayList<>();
        for (Object o : (List<?>) m1k.beI(tree, DyF.class, null)) if (o instanceof DyF d && lane(d) != null && !isPreview(d)) clips.add(d);

        Set<Object> found = identitySet();
        List<DyF> out = new ArrayList<>();

        // 1. the audio events each clip plays
        for (DyF clip : clips) {
            if (playsAny(clip, targets, files) && found.add(clip)) out.add(clip);
        }

        // 2. the file references in the project, traced up to their clip (or to the content a clip shares)
        Map<Object, List<DyF>> byContent = new IdentityHashMap<>();
        for (DyF clip : clips) {
            Object content = contentRoot(clip);
            if (content != null) byContent.computeIfAbsent(content, k -> new ArrayList<>()).add(clip);
        }
        for (Object o : (List<?>) m1k.beI(tree, oeQ.class, null)) {
            if (!(o instanceof oeQ ref) || !matches(ref.y3f(), targets, files)) continue;
            for (DyF clip : owners(ref, byContent)) if (found.add(clip)) out.add(clip);
        }
        return out;
    }

    /** Whether one of the clip's audio events plays one of the files. */
    static boolean playsAny(DyF clip, Set<Object> targets, List<rMD> files) {
        try (java.util.stream.Stream<?> events = clip.vws()) {
            for (var it = events.iterator(); it.hasNext(); ) {
                Object e = it.next();
                if (e instanceof poA event) {
                    fRJ sample = event.GKF();
                    if (sample != null && matches(sample.y3f(), targets, files)) return true;
                }
            }
        } catch (RuntimeException | LinkageError failure) {
            fail("reading a clip's events failed", failure);
        }
        return false;
    }

    /** The arranger clips a file reference belongs to: the clip above it, or every clip sharing its content. */
    static List<DyF> owners(ytz ref, Map<Object, List<DyF>> byContent) {
        List<DyF> out = new ArrayList<>();
        Object o = ref;
        for (int i = 0; i < 60 && o != null; i++) {
            if (o instanceof DyF d && lane(d) != null) {
                if (!isPreview(d)) out.add(d);
                return out;
            }
            List<DyF> sharing = byContent.get(o);
            if (sharing != null) {
                out.addAll(sharing);
                return out;
            }
            o = o instanceof ytz y ? y.K_() : null;
        }
        return out;
    }

    /** The object that holds a clip's content (linked clips share it). */
    static Object contentRoot(DyF clip) {
        try {
            Epk content = clip.xGy();
            if (content == null) return null;
            Object root = content.ct_();
            return root != null ? root : content.ni_();
        } catch (RuntimeException | LinkageError failure) {
            return null;
        }
    }

    static boolean matches(Object file, Set<Object> targets, List<rMD> files) {
        if (file == null) return false;
        if (targets.contains(file)) return true;
        if (!(file instanceof rMD f)) return false;
        File a = f.BBg();
        if (a == null) return false;
        for (rMD t : files) {
            File b = t.BBg();
            if (b != null && a.getAbsolutePath().equals(b.getAbsolutePath())) return true;
        }
        return false;
    }

    /** Whether a clip is on the hidden track that plays the browser's and this panel's file preview. */
    static boolean isPreview(ytz clip) {
        ytz o = clip;
        for (int i = 0; i < 40 && o != null; i++, o = o.K_()) {
            if (o instanceof com.bitwig.flt.document.core.master.file_preview.PPR) return true;
        }
        return false;
    }

    /** The arranger lane a clip is on (null for an event inside a clip). */
    static spA lane(DyF clip) {
        Object o = clip;
        for (int i = 0; i < 12 && o instanceof ytz y; i++) {
            o = y.K_();
            if (o instanceof spA lane) return lane;
            if (o instanceof DyF) return null;
        }
        return null;
    }

    static ytz documentRoot(rMD file) {
        if (!((Object) file instanceof ytz y)) return null;
        ytz top = y;
        for (int i = 0; i < 200 && top.K_() != null; i++) top = top.K_();
        return top;
    }

    // ---------------------------------------------------------------- selecting and zooming

    record Arranger(GRp model, dwF widget, bjs clips, List<dwF> views) { }

    /**
     * The arranger itself: its timeline widget and its own clip selection. The widget tree is walked
     * for the arranger's timeline (the one that carries the arranger's selection group), never a
     * window-level widget, whose selection is only whatever panel happens to be focused.
     */
    static Arranger arranger(dwF anyWidget) {
        dwF window = anyWidget;
        for (int i = 0; i < 500 && window.oRH() != null; i++) window = window.oRH();
        List<dwF> stack = new ArrayList<>();
        stack.add(window);
        int visits = 0;
        Arranger found = null;
        List<dwF> views = new ArrayList<>();
        while (!stack.isEmpty() && visits++ < 200_000) {
            dwF w = stack.remove(stack.size() - 1);
            try {
                if (w instanceof com.bitwig.flt.widget.core.timeline.SYP t) {
                    bjw group = w instanceof com.bitwig.flt.widget.core.timeline.Jpp j ? j.QDQ() : t.eNb();
                    bjs clips = group == null ? null : group.MgQ();
                    GRp model = clips == null ? null : clips.unz();
                    if (group instanceof bkb) views.add(w);
                    if (group instanceof bkb && model != null && found == null) found = new Arranger(model, w, clips, views);
                }
                int n = w.KkD();
                for (int i = n - 1; i >= 0; i--) {
                    dwF ch = w.n_(i);
                    if (ch != null) stack.add(ch);
                }
            } catch (RuntimeException | LinkageError ignored) {
                // a widget that can't be read is skipped
            }
        }
        return found;
    }

    /** Selects the clips as the arranger does it itself, zooms to them, then flashes them. */
    static void reveal(Arranger arranger, List<DyF> found, String name) {
        try {
            focus(arranger);
            List<DyF> clips = select(arranger, found);
            toast((clips.size() == found.size() ? "Selected " : "Found ") + count(clips.size()) + (clips.size() == 1 ? " that uses " : " that use ") + name);
            zoom(arranger.widget());
            repaint(arranger);
            Flash.start(clips);
        } catch (RuntimeException | LinkageError failure) {
            fail("Showing the clips failed", failure);
        }
    }

    /** The keyboard focus goes to the arranger, as with a click there. Without it, Bitwig draws selected clips dimmed. */
    static void focus(Arranger arranger) {
        dwF timeline = arranger.widget();
        for (dwF w : arranger.views()) if (w instanceof com.bitwig.flt.widget.core.timeline.Jpp) timeline = w;
        timeline.ju_();
    }

    /** The clips, the current clip and the time they span: what Bitwig sets when it turns a time selection into clips. */
    static List<DyF> select(Arranger arranger, List<DyF> clips) {
        double start = Double.MAX_VALUE, end = 0;
        DyF first = clips.get(0);
        for (DyF clip : clips) {
            if (clip.ie() < start) {
                start = clip.ie();
                first = clip;
            }
            end = Math.max(end, clip.oiY());
        }
        bjs selection = arranger.clips();
        selection.Gef(new ArrayList<>(clips));
        // only what the arranger took: anything else isn't a clip the user can see
        List<DyF> kept = new ArrayList<>();
        if (arranger.model().ogS() instanceof ZSE held) for (DyF clip : clips) if (containsSame(held.bJ_(), clip)) kept.add(clip);
        if (kept.isEmpty()) return clips;
        if (kept.size() < clips.size()) {
            return select(arranger, kept);
        }
        selection.BBg((IqI) first);
        selection.beI(start, end);
        return kept;
    }

    static void repaint(Arranger arranger) {
        List<dwF> stack = new ArrayList<>(arranger.views());
        int painted = 0;
        while (!stack.isEmpty() && painted < 60_000) {
            dwF w = stack.remove(stack.size() - 1);
            try {
                w.OCx();
                painted++;
                for (int i = w.KkD() - 1; i >= 0; i--) if (w.n_(i) != null) stack.add(w.n_(i));
            } catch (RuntimeException | LinkageError ignored) {
                // a widget that can't be repainted is skipped
            }
        }
    }

    /** Zoom to Selection, as the arranger's own command, run from the arranger itself. */
    static void zoom(dwF timeline) {
        if (timeline.BBg(aCZ.MzH) != null) return;
        aCZ window = com.bitwig.flt.app.Hvv.mEL().LRq().dYz();
        if (window != null) window.BBg(aCZ.MzH);
    }

    // ---------------------------------------------------------------- small helpers

    static String count(int n) {
        return n == 1 ? "1 clip" : n + " clips";
    }

    static String name(rMD f) {
        try {
            String s = f.sCA();
            if (s != null && !s.isEmpty()) return s;
            File file = f.BBg();
            return file == null ? "this file" : file.getName();
        } catch (RuntimeException e) {
            return "this file";
        }
    }

    static boolean containsSame(List<?> list, Object o) {
        for (Object x : list) if (x == o) return true;
        return false;
    }

    static Set<Object> identitySet() {
        return Collections.newSetFromMap(new IdentityHashMap<>());
    }

    private static void toast(String text) {
        MissingFiles.toast(text);
    }

    private static void fail(String what, Throwable failure) {
        MissingFiles.fail(what, failure);
    }
}
