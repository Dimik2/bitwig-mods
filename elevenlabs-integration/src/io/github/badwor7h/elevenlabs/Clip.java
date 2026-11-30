package io.github.badwor7h.elevenlabs;

import bitwig.obf.AwH; // something with a start ie() and an end oiY() on the timeline, in beats
import bitwig.obf.DyF; // an audio event: regions vws(), track vNR(), content offset dC_()
import bitwig.obf.Pb; // a timeline event
import bitwig.obf.ZSE; // a selection target: its selected objects bJ_()
import bitwig.obf.bju; // a view's selection: its target unz().ogS()
import bitwig.obf.eOj; // an arranger clip: its event qVz(), its shown title CKj()
import bitwig.obf.ogn; // a timeline object with editable content: zVC().kwH() its name
import bitwig.obf.poA; // a region of an audio event: sample GKF(), file start odI() and end oHY() in seconds, content start ie()
import bml.actions.ActionContext;
import com.bitwig.flt.document.core.master.fRJ; // a sample file: tWW() the file on disk
import com.bitwig.flt.document.core.master.sJU; // a track

import java.io.File;
import java.util.List;
import java.util.stream.Stream;

/**
 * The one audio clip a right-click menu was opened on (after Helper: Audio Analysis's AudioSelection,
 * names for Bitwig 6.1.7 macOS): its file, the part of the file it plays, where that part starts in
 * the arranger, its name and its track.
 */
record Clip(File source, double fromSec, double toSec, double startBeat, double endBeat, String name,
            sJU track, int regions, File projectDir, String note, Loop loop, List<Seg> segs) {

    /**
     * One shown piece of the file, in play order: content beats and file seconds. A clip made of
     * pieces of one file in another order (split and rearranged, then consolidated) is sent as
     * those pieces joined in play order, with silence for gaps; 0.9.22 sent one stretch from the
     * earliest second to the latest, so the result wasn't rearranged.
     */
    record Seg(double contentFrom, double contentTo, double fileFrom, double fileTo) {
        double secondsPerBeat() { return (fileTo - fileFrom) / (contentTo - contentFrom); }
    }

    /**
     * A looped clip: the sent part is the loop (from the play start if that is before it), and the
     * result is looped the same way. Beats are relative to the start of the sent part.
     */
    record Loop(double start, double end, double playStart, double length) { }

    static final List<String> KINDS = List.of("arranger_clip", "arranger_audio_note");

    /** The length of the audio that is sent: the pieces plus the gaps between them. */
    double seconds() {
        if (segs == null || segs.isEmpty()) return toSec - fromSec;
        double t = 0;
        for (int i = 0; i < segs.size(); i++) {
            Seg g = segs.get(i);
            t += g.fileTo() - g.fileFrom();
            if (i + 1 < segs.size()) t += gapSeconds(g, segs.get(i + 1));
        }
        return t;
    }

    /** Silence between two pieces, at the next piece's speed (seconds per beat). */
    static double gapSeconds(Seg a, Seg b) {
        double beats = b.contentFrom() - a.contentTo();
        return beats > 1e-9 ? beats * b.secondsPerBeat() : 0;
    }

    /** Whether the pieces are one continuous stretch of the file in order (then it is sent as one). */
    boolean continuous() {
        if (segs == null || segs.size() <= 1) return true;
        for (int i = 0; i + 1 < segs.size(); i++) {
            Seg a = segs.get(i), b = segs.get(i + 1);
            if (Math.abs(b.contentFrom() - a.contentTo()) > 1e-6 || Math.abs(b.fileFrom() - a.fileTo()) > 1e-4) return false;
        }
        return true;
    }

    /** At least one audio clip is selected. */
    static boolean isAudio(ActionContext c) {
        try {
            for (Object item : items(c)) if (event(item) != null) return true;
            return false;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Every selected audio clip that can be read, in arrangement order (others are logged and skipped). */
    static List<Clip> all(ActionContext c) {
        List<Clip> out = new java.util.ArrayList<>();
        try {
            for (Object item : items(c)) {
                Clip clip = of(item);
                if (clip != null) out.add(clip);
            }
        } catch (Throwable t) {
            VoiceChanger.log("could not read the selection", t);
        }
        out.sort(java.util.Comparator.comparingDouble(Clip::startBeat));
        return out;
    }

    /** The clicked clip, or null with the reason in the log. Bitwig's UI thread. */
    static Clip of(Object item) {
        try {
            if (item == null) return reject("nothing selected");
            DyF ev = event(item);
            if (ev == null) return reject("not an audio clip: " + item.getClass().getName());
            if (!(item instanceof AwH at)) return reject("no timeline position: " + item.getClass().getName());
            double start = at.ie(), end = at.oiY();
            if (!Double.isFinite(start) || !Double.isFinite(end) || end <= start) return reject("bad position " + start + " .. " + end);
            File file = null;
            double offset = 0;
            try {
                offset = ev.dC_(); // where the shown part starts in the event's content, in beats
            } catch (Throwable t) {
                VoiceChanger.log("no content offset", t);
            }
            // The part of the content the clip shows: from its offset, as long as the clip. A shortened
            // clip still has a region over the whole file (0.4.x sent all of it).
            double visFrom = offset, visTo = offset + (end - start);
            // A looped clip that plays past its loop end: send the loop once (from the play start, if
            // that is before the loop), not only the first pass as far as it fits (0.9.20)
            double loopStart = Double.NaN, loopEnd = Double.NaN;
            try {
                if (ev.Xit()) {
                    bitwig.obf.iC2 l = ev.vce();
                    loopStart = l.ie();
                    loopEnd = l.oiY();
                }
            } catch (Throwable t) {
                VoiceChanger.log("could not read the loop", t);
            }
            boolean looped = loopEnd > loopStart && offset < loopEnd && (end - start) > (loopEnd - offset) + 1e-6;
            if (looped) {
                visFrom = Math.min(offset, loopStart);
                visTo = loopEnd;
            }
            double from = Double.POSITIVE_INFINITY, to = Double.NEGATIVE_INFINITY, firstContent = Double.POSITIVE_INFINITY, lastContent = Double.NEGATIVE_INFINITY;
            int n = 0;
            StringBuilder note = new StringBuilder();
            List<Seg> segs = new java.util.ArrayList<>();
            try (Stream<?> regions = ev.vws()) {
                for (var it = regions.iterator(); it.hasNext(); ) {
                    Object o = it.next();
                    if (!(o instanceof poA r)) return reject("a region isn't a sample region: " + o);
                    fRJ res = r.GKF();
                    File f = res == null ? null : res.tWW();
                    if (f == null || !f.isFile()) return reject("sample file not found: " + f);
                    f = f.getCanonicalFile();
                    if (file != null && !file.equals(f)) return reject("the clip plays more than one file");
                    file = f;
                    double cs = r.ie(), ce = r.oiY(), fs = r.odI(), fe = r.oHY();
                    note.append(String.format(" region%d[content %.4f..%.4f beats, file %.4f..%.4f s]", n, cs, ce, fs, fe));
                    n++;
                    double a = Math.max(cs, visFrom), b = Math.min(ce, visTo);
                    if (!(b > a) || !(ce > cs)) continue; // not shown
                    double perBeat = (fe - fs) / (ce - cs); // file seconds per content beat in this region
                    from = Math.min(from, fs + (a - cs) * perBeat);
                    to = Math.max(to, fs + (b - cs) * perBeat);
                    segs.add(new Seg(a, b, fs + (a - cs) * perBeat, fs + (b - cs) * perBeat));
                    firstContent = Math.min(firstContent, a);
                    lastContent = Math.max(lastContent, b);
                }
            }
            if (file == null) return reject("the clip has no sample file");
            segs.sort(java.util.Comparator.comparingDouble(Seg::contentFrom)); // play order
            sJU track = ev.vNR();
            if (track == null) return reject("the clip has no track");
            if (!Double.isFinite(from) || !(to > from)) return reject("no part of the file is shown in the clip");
            // Where the sent part starts in the arranger: the clip's start, plus any gap before its first shown region.
            double place = start + Math.max(0, firstContent - visFrom);
            note.insert(0, String.format("item %s %.4f..%.4f beats, event offset %.4f, shown content %.4f..%.4f beats → file %.4f..%.4f s;",
                item.getClass().getSimpleName(), start, end, offset, visFrom, visTo, from, to));
            File projectDir = null;
            try {
                projectDir = track.cc_().PJ3().beI(); // the project's folder (Bitwig's temp folder while unsaved)
            } catch (Throwable t) {
                VoiceChanger.log("could not find the project's folder", t);
            }
            note.append(" project folder ").append(projectDir);
            Loop loop = null;
            if (looped) {
                loop = new Loop(loopStart - firstContent, loopEnd - firstContent, offset - firstContent, end - start);
                place = start;
                note.append(String.format(" looped: loop %.4f..%.4f, play start %.4f, length %.4f beats", loopStart, loopEnd, offset, end - start));
            }
            // endBeat: where the sent part ends in the arranger, so it spans the same beats as the original
            return new Clip(file, from, to, place, place + (lastContent - firstContent), name(item, file), track, n, projectDir, note.toString(), loop, List.copyOf(segs));
        } catch (Throwable t) {
            VoiceChanger.log("could not read the selected audio clip", t);
            return null;
        }
    }

    private static List<?> items(ActionContext c) {
        if (c == null || !KINDS.contains(c.selectionKind())) return List.of();
        if (!(c.selection() instanceof bju view)) return List.of();
        Object target = view.unz().ogS();
        if (!(target instanceof ZSE list)) return List.of();
        List<?> items = list.bJ_();
        return items == null ? List.of() : items;
    }

    private static DyF event(Object item) {
        if (item instanceof DyF e) return e;
        if (item instanceof eOj clip) {
            Pb inner = clip.qVz();
            if (inner instanceof DyF e) return e;
        }
        return null;
    }

    private static String name(Object item, File file) {
        String n = "";
        try {
            if (item instanceof ogn o && o.zVC() != null) n = o.zVC().kwH();
            if ((n == null || n.isBlank()) && item instanceof eOj clip) n = clip.CKj();
        } catch (Throwable t) {
            VoiceChanger.log("could not read the clip's name", t);
        }
        if (n == null || n.isBlank()) {
            String f = file.getName();
            int d = f.lastIndexOf('.');
            n = d > 0 ? f.substring(0, d) : f;
        }
        return n;
    }

    private static Clip reject(String why) {
        VoiceChanger.log("audio clip not usable: " + why);
        return null;
    }
}
