package io.github.badwor7h.exportsections;

import bitwig.obf.eg; // a tempo map
import bitwig.obf.rll; // the render settings an export task runs with
import com.bitwig.flt.document.core.master.CmH; // the project document
import com.bitwig.ramona.core.ClS; // the document's host: runs work later on the document thread
import com.bitwig.ramona.core.oey; // the document's context, entered while that work runs

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * One export with the section tick on: Bitwig's own export, run once per ticked section, each
 * time with that section's range and file names. Everything else (formats, tracks, dither,
 * real-time, progress window, Cancel) is the export the dialog set up.
 */
final class SectionQueue {
    private static volatile SectionQueue active;

    final CmH document;
    final List tracks;
    final boolean wave;
    final List<Sections.Pass> passes;

    private final ClS host;
    private final oey context;
    private rll settings;
    private int index;
    private boolean cancelled;
    private boolean finished;

    private SectionQueue(ExportSections.Request request, List<Sections.Pass> passes) {
        this.document = request.document();
        this.tracks = request.tracks();
        this.wave = request.wave();
        this.passes = passes;
        this.host = document.waj();
        this.context = host.af();
    }

    /** The queue, or null when there's nothing to export (the user gets Bitwig's export error message). */
    static SectionQueue plan(ExportSections.Request request, SectionPanel panel) {
        if (active != null) {
            message(request.document(), "A section export is already running");
            return null;
        }
        if (request.paths() == null || request.tracks() == null || request.tracks().isEmpty()) {
            throw new IllegalStateException("the export has no tracks or files");
        }
        eg tempo = panel.tempo();
        List<Sections.Pass> passes = new ArrayList<>();
        int cueNumber = 0;
        for (SectionPanel.Row r : panel.rows) {
            cueNumber++; // every cue counts, ticked or not, so a cue keeps its number
            if (!r.tick.getBoolValue()) continue;
            if (r.custom && tempo == null) ExportSections.log("no tempo map: custom lengths assume 120 BPM");
            double to = panel.end(r);
            if (!(to > r.start)) {
                ExportSections.log("section '" + r.name + "' has no length (" + r.start + ".." + to + "); skipped");
                continue;
            }
            String[] paths = Sections.withSection(request.paths(), r.fileName, String.format("%02d", cueNumber));
            passes.add(new Sections.Pass(r.name, r.start, to, paths));
            ExportSections.log("pass '" + r.name + "': " + r.start + ".." + to + " beats -> " + Arrays.toString(paths));
        }
        if (passes.isEmpty()) {
            message(request.document(), "No cue sections are ticked");
            return null;
        }
        return new SectionQueue(request, passes);
    }

    private static void message(CmH document, String text) {
        ExportSections.log(text);
        try {
            document.dvk(text); // Bitwig's export error message
        } catch (Throwable t) {
            ExportSections.log("could not show the message", t);
        }
    }

    int count() {
        return passes.size();
    }

    boolean isLast(int pass) {
        return pass + 1 == passes.size();
    }

    void start(rll exportSettings) {
        active = this;
        settings = exportSettings;
        ExportSections.log("exporting " + passes.size() + " sections");
        try {
            run(0);
        } catch (Throwable t) {
            stop("could not start the section export", t);
        }
    }

    void cancel() {
        cancelled = true;
    }

    /** A pass ended (its task already did Bitwig's completion). True when the next one should run. */
    boolean passDone(int pass, boolean success) {
        if (finished || pass != index) return false;
        if (!success || cancelled || isLast(pass)) {
            finished = true;
            active = null;
            ExportSections.log("section export ended: pass " + (pass + 1) + " of " + passes.size()
                + (success ? "" : " failed") + (cancelled ? " (cancelled)" : ""));
            return false;
        }
        index++;
        return true;
    }

    /** The next pass, on the host's queue once the finished task has unwound. */
    void scheduleNext() {
        host.asyncExec(() -> {
            host.beI(context); // enter the document's context
            try {
                run(index);
            } catch (Throwable t) {
                stop("the section export stopped", t);
            } finally {
                host.kwH(); // leave it
            }
        });
    }

    private void run(int pass) {
        new SectionPassTask(this, pass).Gef(settings); // Bitwig's export task for this section
    }

    void ended() {
        finished = true;
        if (active == this) active = null;
    }

    private void stop(String what, Throwable t) {
        ExportSections.log(what, t);
        cancelled = true;
        ended();
        message(document, "Section export stopped: " + (t.getMessage() == null ? what : t.getMessage()));
    }
}
