package io.github.badwor7h.newtrackmonitoring;

import bitwig.obf.PiT; // a track in the project
import bitwig.obf.fS;  // a track's monitor mode: beI = Off, Gef = Auto, sCA = On
import bitwig.obf.fV;  // a track's type: beI = instrument, Gef = audio, sCA = hybrid
import bitwig.obf.oKd; // the action that adds a new track next to the selected one
import bml.api.Bml;
import bml.api.Hook;
import com.bitwig.flt.document.core.master.GJy; // a list of tracks (the project's, or a group's)

/**
 * Inspector: Default Track Monitoring.
 *
 * Bitwig gives every new track the monitor mode Auto, so an audio track starts monitoring its input as soon
 * as it's armed. Bitwig sets a new track's type right after making it, in every place that makes a brand-new
 * track (not when a project loads, tracks are pasted or duplicated, or a track is converted). This mod replaces
 * that call: it sets the type as Bitwig does, then the monitor mode chosen in Settings for that type.
 */
public final class NewTrackMonitoring {
    static final String ID = "new-track-monitoring";
    static final String VERSION = "0.1.0";
    static final Bml.Mod MOD = Bml.mod(ID);

    /** Settings: the option's position, 0 = Off, 1 = Auto (Bitwig's own), 2 = On. */
    static final String AUDIO_KEY = "audio_mode", HYBRID_KEY = "hybrid_mode";
    static final int OFF = 0, AUTO = 1, ON = 2;
    static final int AUDIO_DEFAULT = OFF, HYBRID_DEFAULT = AUTO;

    private static volatile int audioMode = -1, hybridMode = -1;

    private NewTrackMonitoring() { }

    // ---------------------------------------------------------------- settings

    static int audioMode() {
        int m = audioMode;
        if (m < 0) audioMode = m = read(AUDIO_KEY, AUDIO_DEFAULT);
        return m;
    }

    static void setAudioMode(int m) {
        audioMode = clamp(m);
        save(AUDIO_KEY, audioMode);
    }

    static int hybridMode() {
        int m = hybridMode;
        if (m < 0) hybridMode = m = read(HYBRID_KEY, HYBRID_DEFAULT);
        return m;
    }

    static void setHybridMode(int m) {
        hybridMode = clamp(m);
        save(HYBRID_KEY, hybridMode);
    }

    private static int clamp(int m) {
        return m < OFF || m > ON ? AUTO : m;
    }

    private static int read(String key, int fallback) {
        try {
            return clamp(MOD.settings().getInt(key, fallback));
        } catch (Throwable t) {
            return fallback;
        }
    }

    private static void save(String key, int m) {
        try {
            MOD.settings().putInt(key, m);
            MOD.settings().flush();
        } catch (Throwable t) {
            log("saving the " + key + " setting failed", t);
        }
    }

    // ---------------------------------------------------------------- hooks

    /** A new track made in a track list (Create Audio Track, controller scripts, new project, bounces, ...). */
    @Hook(target = GJy.class, method = "Gef(LfV;)LPiT;", at = bml.api.At.REPLACE_CALL,
          callOwner = PiT.class, call = "beI(LfV;)V", occurrence = 1, id = "new-track-in-list")
    public static void newTrackInList(PiT track, fV type) {
        setType(track, type);
    }

    /** The same, without Bitwig's default volume (used when Bitwig makes a project's first tracks). */
    @Hook(target = GJy.class, method = "sCA(LfV;)LPiT;", at = bml.api.At.REPLACE_CALL,
          callOwner = PiT.class, call = "beI(LfV;)V", occurrence = 1, id = "new-track-in-list-plain")
    public static void newTrackInListPlain(PiT track, fV type) {
        setType(track, type);
    }

    /** A new track added next to the selected one (the track header's add-track actions). */
    @Hook(target = oKd.class, method = "Gef(LfV;)V", at = bml.api.At.REPLACE_CALL,
          callOwner = PiT.class, call = "beI(LfV;)V", occurrence = 1, id = "new-track-next-to-selected")
    public static void newTrackNextToSelected(PiT track, fV type) {
        setType(track, type);
    }

    private static void setType(PiT track, fV type) {
        track.beI(type); // what Bitwig does here
        try {
            int wanted = type == fV.Gef ? audioMode() : type == fV.sCA ? hybridMode() : AUTO;
            fS before = track.PBq();
            fS mode = wanted == OFF ? fS.beI : wanted == ON ? fS.sCA : fS.Gef;
            if (mode != before) track.beI(mode);
        } catch (Throwable t) {
            log("setting a new track's monitor mode failed", t);
        }
    }

    // ---------------------------------------------------------------- logging (failures only, once)

    private static volatile boolean failedOnce;

    static void log(String text, Throwable t) {
        if (failedOnce) return;
        failedOnce = true;
        try {
            if (t == null) MOD.log(text); else MOD.log(text, t);
        } catch (Throwable ignored) {
        }
    }
}
