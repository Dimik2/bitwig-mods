package io.github.badwor7h.elevenlabs;

import bitwig.obf.GRp; // a view context (none needed here)
import bitwig.obf.OUi; // where pasted or dropped content goes
import bitwig.obf.UXW; // a track list position: the neighbouring track
import bitwig.obf.Uuc; // clipboard content: audio files, as dropped from the browser
import bitwig.obf.ila; // a prepared insertion
import bitwig.obf.klW; // a lane for an insertion (none needed here)
import bitwig.obf.lYN; // how the content will be inserted
import bitwig.obf.rBG; // a display context for an insertion (none needed here)
import com.bitwig.base.async.PPR; // a result listener (none needed here)
import com.bitwig.base.io.Lpf; // a file, as clipboard content holds it
import com.bitwig.flt.document.core.iface.clipboard.track.ArrangerTrackInsertionPoint; // new tracks at a time in the arranger
import com.bitwig.flt.document.core.iface.clipboard.track.TrackInsertionPoint; // a place in the track list
import com.bitwig.flt.document.core.iface.uVN; // a track group (the list a track is in)
import com.bitwig.flt.document.core.master.sJU; // a track

import bitwig.obf.DyF; // an audio event
import bitwig.obf.spA; // a lane
import bitwig.obf.Exo; // the arranger's editor

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * A new audio track below the clip's track playing a file from a given beat: Bitwig's own drop of
 * files on the arranger, so it is one Undo step (after Helper: Audio Analysis's Insert.audioTracks).
 * Bitwig's UI thread.
 */
final class Insert {
    private Insert() { }

    /**
     * Inserts the file on a new track below and returns the tracks that were there before, so the
     * new one can be found ({@link #fit}).
     */
    static java.util.Set<Object> audioTrack(sJU track, double startBeat, Path file) {
        File f = file.toFile();
        if (!f.isFile()) throw new IllegalStateException("missing " + f);
        List<Lpf> content = new ArrayList<>();
        content.add(new Lpf(f));
        Uuc payload = new Uuc(content);
        ArrangerTrackInsertionPoint point = below(track, startBeat);
        java.util.Set<Object> before = tracks(track);
        lYN how = point.unz(payload);
        ila insertion = point.beI(payload, how);
        if (insertion == null) throw new IllegalStateException("Bitwig refused to insert the file");
        insertion.Gef((PPR) null);
        return before;
    }

    /** The tracks in the same group as {@code track}. */
    static java.util.Set<Object> tracks(sJU track) {
        java.util.Set<Object> s = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        try {
            OUi place = track.beI((GRp) null);
            if (place instanceof TrackInsertionPoint h && h.gNZ() != null) s.addAll(h.gNZ().CtA());
        } catch (Throwable t) {
            VoiceChanger.log("could not list the tracks", t);
        }
        return s;
    }

    /**
     * Bitwig gives a dropped file a tempo it guesses, and stretches it to that. Stretch the new
     * clip so it spans exactly the original's beats, and start it where the original's part starts,
     * as one Undo step. The original is not touched. Returns what it did, or null if the new clip
     * isn't there yet.
     */
    /** The track Bitwig added since {@code before} was taken, or null if it isn't there yet. */
    static sJU addedTrack(sJU track, java.util.Set<Object> before) {
        sJU added = null;
        for (Object o : tracks(track)) if (!before.contains(o) && o instanceof sJU t) added = t;
        return added;
    }

    /** The audio events on a lane. */
    static java.util.Set<Object> events(spA lane) {
        java.util.Set<Object> s = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        try (java.util.stream.Stream<?> events = lane.IKw()) {
            for (var it = events.iterator(); it.hasNext(); ) s.add(it.next());
        }
        return s;
    }

    /** The audio event Bitwig added to the lane since {@code before} was taken, or null. */
    static DyF addedEvent(spA lane, java.util.Set<Object> before) {
        for (Object o : events(lane)) if (!before.contains(o) && o instanceof DyF d) return d;
        return null;
    }

    /**
     * Puts the file on an existing track's lane at a beat (Bitwig's own drop of a file onto a track,
     * ArrangerClipInsertionPoint), for a second clip from the same source track. Returns the events
     * that were there before.
     */
    static java.util.Set<Object> onLane(spA lane, double beat, Path file) {
        File f = file.toFile();
        if (!f.isFile()) throw new IllegalStateException("missing " + f);
        List<Lpf> content = new ArrayList<>();
        content.add(new Lpf(f));
        Uuc payload = new Uuc(content);
        java.util.Set<Object> before = events(lane);
        com.bitwig.flt.document.core.iface.clipboard.clip.ArrangerClipInsertionPoint point =
            new com.bitwig.flt.document.core.iface.clipboard.clip.ArrangerClipInsertionPoint(lane, beat, (rBG) null, (klW) null);
        lYN how = point.unz(payload);
        ila insertion = point.beI(payload, how);
        if (insertion == null) throw new IllegalStateException("Bitwig refused to insert the file");
        insertion.Gef((PPR) null);
        return before;
    }

    /**
     * Bitwig gives a dropped file a tempo it guesses, and stretches it to that. Stretch the new
     * clip so it spans exactly the original's beats, and start it where the original's part starts,
     * looped as the original, as one Undo step. The original is not touched.
     */
    static String fit(DyF ev, spA lane, sJU track, Clip clip) {
        double startBeat = clip.startBeat(), endBeat = clip.endBeat();
        Clip.Loop loop = clip.loop();
        double s0 = ev.ie(), e0 = ev.oiY(), want = endBeat - startBeat;
        String was = String.format("new clip %.4f..%.4f beats (%.4f long, looping %s, offset %.4f), want %.4f..%.4f (%.4f long)",
            s0, e0, e0 - s0, ev.Xit(), ev.dC_(), startBeat, endBeat, want);
        Exo editor = editor(track);
        com.bitwig.flt.document.core.master.dEy undo = new com.bitwig.flt.document.core.master.dEy();
        undo.beI(lane, "Fit the voice-changed clip");
        try {
            // Bitwig gives a dropped file a whole-bar length at its guessed tempo, sometimes looped: the
            // stretch fixes the tempo (the content), not that length (0.9.18: 4 or 6 beats for 4.75)
            if (ev.Xit()) ev.PJ3(false);                                            // looping off
            double len = ev.ckt();
            double content = len;
            try (java.util.stream.Stream<?> regions = ev.vws()) {                 // the file's own length in beats
                double end = 0;
                for (var it = regions.iterator(); it.hasNext(); ) if (it.next() instanceof bitwig.obf.poA r) end = Math.max(end, r.oiY());
                if (end > 0) content = end;
            }
            if (Math.abs(content - want) >= 1e-6) ev.beI(s0, s0 + content, s0 + want, editor); // stretch the file to the original's beats
            if (Math.abs(ev.ckt() - want) >= 1e-6) ev.Bqk(want);                   // exactly as long as the original's part
            if (Math.abs(ev.ie() - startBeat) >= 1e-6) ev.scr(startBeat);           // at the original's start
            if (loop != null) {
                // Looped as the original: the same loop, play start and length (the file holds the loop once)
                ev.PJ3(true);
                bitwig.obf.iC2 l = ev.vce();
                l.scr(loop.start());
                l.Bqk(loop.end() - loop.start());
                ev.VNw(loop.playStart());
                ev.Bqk(loop.length());
            }
        } finally {
            undo.Gef();
        }
        String now = String.format(" → now %.4f..%.4f (length %.4f, looping %s", ev.ie(), ev.oiY(), ev.ckt(), ev.Xit());
        try {
            if (ev.Xit()) now += String.format(", loop %.4f..%.4f, play start %.4f", ev.vce().ie(), ev.vce().oiY(), ev.dC_());
        } catch (Throwable ignored) { }
        return was + now + ")";
    }

    /** The arranger's editor, which knows the tempo map. */
    private static Exo editor(sJU track) {
        try {
            return track.cc_().qtY().DYQ();
        } catch (Throwable t) {
            VoiceChanger.log("no arranger editor", t);
            return null;
        }
    }

    private static ArrangerTrackInsertionPoint below(sJU track, double startBeat) {
        OUi place = track.beI((GRp) null);
        if (!(place instanceof TrackInsertionPoint header)) throw new IllegalStateException("the track's place is unknown");
        uVN parent = header.gNZ();
        UXW neighbour = header.jTs();
        int index = header.ZRB();
        if (parent == null || index < 0) throw new IllegalStateException("the track's place is unknown");
        return new ArrangerTrackInsertionPoint(startBeat, parent, neighbour, index + 1, (klW) null, (rBG) null);
    }
}
