package io.github.badwor7h.exportstemfx;

import bitwig.obf.PiT; // a track
import bitwig.obf.fmW; // one render target of the Export Audio task: a track and its file
import bitwig.obf.lKW; // the Export Audio task
import bitwig.obf.rll; // the render settings
import com.bitwig.flt.document.core.master.CmH; // the project document
import com.bitwig.ramona.core.ClS; // the document's host: runs work later on the document thread
import com.bitwig.ramona.core.oey; // the document's context

import java.util.ArrayList;
import java.util.List;

/**
 * One export as the user started it: Bitwig's single pass, or one pass per cue section (Export Cue Sections),
 * or whatever another mod runs. Each pass is noted when it starts. When a pass ends and no other one follows,
 * the export is over and the FX versions of every pass are rendered.
 */
final class Chain {
    /** One regular pass: its range, settings and the files it wrote. */
    record Pass(CmH doc, List<PiT> tracks, List<String> paths, boolean wave, double from, double to, rll settings) {
    }

    private static Chain current;

    final List<Pass> passes = new ArrayList<>();
    private int starts;
    private boolean cancelled;
    private boolean failed;
    private boolean done;

    static synchronized void started(lKW task, rll settings) {
        if (FxQueue.running()) return;
        if (current == null || current.done) current = new Chain();
        Chain c = current;
        c.starts++;
        List<PiT> tracks = new ArrayList<>();
        List<String> paths = new ArrayList<>();
        boolean wave = false;
        double from = 0, to = 0;
        for (Object o : task.byf()) { // the task's render targets
            if (!(o instanceof fmW target)) continue;
            PiT track = target.byf();
            String path = target.sCA;
            if (track == null || path == null) continue;
            tracks.add(track);
            paths.add(path);
            wave = target.Gef;
            from = target.Bqk();
            to = target.ymo();
        }
        if (tracks.isEmpty()) {
            ExportStemFx.log("pass " + c.starts + ": no tracks I can read; it gets no FX versions");
            return;
        }
        c.passes.add(new Pass(task.Anf(), tracks, paths, wave, from, to, settings));
        ExportStemFx.log("pass " + c.starts + ": " + from + ".." + to + " " + paths);
    }

    static synchronized void cancelled() {
        if (current != null && !current.done) current.cancelled = true;
    }

    static void ended(lKW task, boolean success) {
        Chain c;
        int mark;
        synchronized (Chain.class) {
            c = current;
            if (c == null || c.done) return;
            if (!success) c.failed = true;
            mark = c.starts;
        }
        CmH doc = task.Anf();
        ClS host = doc.waj();
        oey context = host.af();
        // Twice later: a mod that runs passes one after another (Cue Sections) starts the next one from
        // the host's queue too, right after this task has ended. Only when nothing started meanwhile is
        // the export over.
        host.asyncExec(() -> host.asyncExec(() -> {
            synchronized (Chain.class) {
                if (c.done || c.starts != mark) return;
                c.done = true;
            }
            if (c.cancelled || c.failed) {
                ExportStemFx.log("export " + (c.cancelled ? "cancelled" : "failed") + ": no FX versions");
                return;
            }
            host.beI(context); // enter the document's context
            try {
                FxQueue.startFor(c, doc);
            } catch (Throwable t) {
                ExportStemFx.log("could not start the FX versions", t);
            } finally {
                host.kwH(); // leave it
            }
        }));
    }
}
