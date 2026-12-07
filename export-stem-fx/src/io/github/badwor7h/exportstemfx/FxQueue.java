package io.github.badwor7h.exportstemfx;

import bitwig.obf.PiT; // a track
import bitwig.obf.rll; // the render settings
import bitwig.obf.vT; // where a render taps a track: PRE_FX, PRE_FADER, POST_FADER
import com.bitwig.flt.document.core.master.CmH; // the project document
import com.bitwig.ramona.core.ClS; // the document's host
import com.bitwig.ramona.core.oey; // the document's context

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The FX versions of one export, rendered one after another once the regular export is done. For each
 * regular pass (one per cue section with Export Cue Sections) and each track with toggles:
 * - Group FX and Master FX: the track soloed, its outermost group's and the master's output after the fader
 *   (one render, two files);
 * - Return FX: the track soloed, the master's input (before its devices): the track, its groups and returns;
 * - Dry: the track soloed, its own output before its devices.
 * Only solo (and Solo as Cue) is touched, and every solo is put back when the queue ends.
 */
final class FxQueue {
    private static volatile FxQueue active;

    record Job(PiT solo, List<PiT> targets, List<String> paths, vT tap, boolean wave, double from, double to,
               rll settings, String label) {
    }

    final CmH document;
    final List<Job> jobs;
    private final ClS host;
    private final oey context;
    private final Map<PiT, Boolean> solos = new LinkedHashMap<>();
    private final boolean soloAsCue;
    private int index;
    private boolean cancelled;
    private boolean finished;
    private boolean restored;

    private FxQueue(CmH document, List<Job> jobs) {
        this.document = document;
        this.jobs = jobs;
        this.host = document.waj();
        this.context = host.af();
        for (PiT t : Tracks.all(document)) {
            try {
                solos.put(t, Tracks.solo(t));
            } catch (Throwable e) {
                ExportStemFx.log("could not read a track's solo", e);
            }
        }
        this.soloAsCue = document.zs();
    }

    static boolean running() {
        return active != null;
    }

    static void startFor(Chain chain, CmH doc) {
        if (active != null) {
            ExportStemFx.log("FX versions already running");
            return;
        }
        List<Job> jobs = plan(chain, doc);
        if (jobs.isEmpty()) {
            ExportStemFx.log("no FX versions to export");
            return;
        }
        FxQueue q = new FxQueue(doc, jobs);
        active = q;
        ExportStemFx.log("exporting " + jobs.size() + " FX renders");
        try {
            q.run(0);
        } catch (Throwable t) {
            q.stop("could not start the FX versions", t);
        }
    }

    private static List<Job> plan(Chain chain, CmH doc) {
        PiT master = Tracks.master(doc);
        vT post = vT.valueOf("POST_FADER");
        vT pre = vT.valueOf("PRE_FX");
        List<Job> jobs = new ArrayList<>();
        for (Chain.Pass p : chain.passes) {
            for (int i = 0; i < p.tracks().size(); i++) {
                PiT track = p.tracks().get(i);
                int on = Toggles.get(track) & Tracks.applicable(doc, track);
                if (on == 0) continue;
                String path = p.paths().get(i);
                String original = FxNames.original(path);
                String name = FxNames.baseName(path);
                if ((on & Tracks.DRY) != 0) {
                    jobs.add(new Job(track, List.of(track), List.of(FxNames.version(original, path, "Dry")), pre, p.wave(), p.from(), p.to(),
                        p.settings(), name + " (Dry)"));
                }
                List<PiT> targets = new ArrayList<>();
                List<String> paths = new ArrayList<>();
                List<String> kinds = new ArrayList<>();
                if ((on & Tracks.GROUP) != 0) {
                    PiT group = Tracks.outerGroup(doc, track);
                    if (group != null) {
                        targets.add(group);
                        paths.add(FxNames.version(original, path, "Group FX"));
                        kinds.add("Group FX");
                    }
                }
                if ((on & Tracks.MASTER) != 0 && master != null) {
                    targets.add(master);
                    paths.add(FxNames.version(original, path, "Master FX"));
                    kinds.add("Master FX");
                }
                if (!targets.isEmpty()) {
                    jobs.add(new Job(track, targets, paths, post, p.wave(), p.from(), p.to(), p.settings(),
                        name + " (" + String.join(", ", kinds) + ")"));
                }
                if ((on & Tracks.RETURN) != 0 && master != null) {
                    jobs.add(new Job(track, List.of(master), List.of(FxNames.version(original, path, "Return FX")), pre, p.wave(), p.from(),
                        p.to(), p.settings(), name + " (Return FX)"));
                }
            }
        }
        for (Job j : jobs) ExportStemFx.log("plan: " + j.label() + " tap=" + j.tap() + " -> " + j.paths());
        return jobs;
    }

    int count() {
        return jobs.size();
    }

    boolean isLast(int pass) {
        return pass + 1 == jobs.size();
    }

    void cancel() {
        cancelled = true;
    }

    boolean passDone(int pass, boolean success) {
        if (finished || pass != index) return false;
        if (!success || cancelled || isLast(pass)) {
            finished = true;
            ExportStemFx.log("FX versions ended at " + (pass + 1) + " of " + jobs.size()
                + (success ? "" : " (failed)") + (cancelled ? " (cancelled)" : ""));
            return false;
        }
        index++;
        return true;
    }

    void scheduleNext() {
        host.asyncExec(() -> {
            host.beI(context);
            try {
                run(index);
            } catch (Throwable t) {
                stop("the FX versions stopped", t);
            } finally {
                host.kwH();
            }
        });
    }

    private void run(int pass) {
        Job job = jobs.get(pass);
        isolate(job.solo());
        job.settings().Gef(job.tap());
        new FxPassTask(this, pass).Gef(job.settings());
    }

    /** Solos only this track and turns Solo as Cue off (or solo wouldn't silence the rest on the master). */
    private void isolate(PiT track) {
        if (document.zs()) document.Jvg(false);
        for (PiT each : solos.keySet()) {
            try {
                if (each != track && Tracks.solo(each)) Tracks.solo(each, false);
            } catch (Throwable t) {
                ExportStemFx.log("could not unsolo a track", t);
            }
        }
        if (!Tracks.solo(track)) Tracks.solo(track, true);
    }

    /** Puts every solo and Solo as Cue back. Safe to call more than once. */
    void restore() {
        if (restored) return;
        restored = true;
        finished = true;
        if (active == this) active = null;
        for (Map.Entry<PiT, Boolean> e : solos.entrySet()) {
            try {
                if (Tracks.solo(e.getKey()) != e.getValue()) Tracks.solo(e.getKey(), e.getValue());
            } catch (Throwable t) {
                ExportStemFx.log("could not restore a track's solo", t);
            }
        }
        try {
            if (document.zs() != soloAsCue) document.Jvg(soloAsCue);
        } catch (Throwable t) {
            ExportStemFx.log("could not restore Solo as Cue", t);
        }
        ExportStemFx.log("solos restored");
    }

    private void stop(String what, Throwable t) {
        ExportStemFx.log(what, t);
        cancelled = true;
        finished = true;
        restore();
        try {
            document.dvk("FX versions stopped: " + (t.getMessage() == null ? what : t.getMessage()));
        } catch (Throwable ignored) {
            // the message is a courtesy
        }
    }
}
