package io.github.badwor7h.exportstemfx;

import bitwig.obf.PiT; // a track (audio, instrument, group channel, effect track, master)
import bitwig.obf.ZWV; // a track's mixer section (volume, pan, mute, solo)
import com.bitwig.flt.document.core.iface.uVN; // a group, as the Export dialog's track tree lists it
import com.bitwig.flt.document.core.master.CmH; // the project document
import com.bitwig.flt.document.core.master.GJy; // a group (also the project's top group)

import java.util.ArrayList;
import java.util.List;

/** What the mod needs from Bitwig's track model. */
final class Tracks {
    static final int GROUP = 1;
    static final int RETURN = 2;
    static final int MASTER = 4;
    static final int DRY = 8;
    /** Left to right in a row. */
    static final int[] KINDS = {DRY, GROUP, RETURN, MASTER};

    private Tracks() {
    }

    /** The track a row of the Export dialog's track tree stands for (a group row: its own channel). */
    static PiT of(Object item) {
        try {
            if (item instanceof uVN group) item = group.np2();
            return item instanceof PiT t ? t : null;
        } catch (Throwable t) {
            return null;
        }
    }

    static PiT master(CmH doc) {
        try {
            Object m = doc.EVg().np2();
            return m instanceof PiT t ? t : null;
        } catch (Throwable t) {
            return null;
        }
    }

    /** Every track in the project, groups' contents, effect tracks and the master included. */
    static List<PiT> all(CmH doc) {
        List<PiT> out = new ArrayList<>();
        try {
            for (Object o : doc.svk().vlg()) if (o instanceof PiT t) out.add(t);
        } catch (Throwable t) {
            ExportStemFx.log("could not list the project's tracks", t);
        }
        PiT m = master(doc);
        if (m != null && !out.contains(m)) out.add(m);
        return out;
    }

    /** The outermost group around a track (for a group's own channel: the groups around that group), or null. */
    static PiT outerGroup(CmH doc, PiT track) {
        try {
            GJy root = doc.svk();
            GJy g = track.QJW();
            if (g != null && g.smz() == track) g = g.QJW(); // the track is a group's own channel
            GJy top = null;
            int guard = 0;
            while (g != null && g != root && guard++ < 64) {
                top = g;
                g = g.QJW();
            }
            PiT channel = top == null ? null : top.smz();
            return channel == track || channel == master(doc) ? null : channel;
        } catch (Throwable t) {
            ExportStemFx.log("could not find the group around a track", t);
            return null;
        }
    }

    static boolean effectTrack(PiT track) {
        try {
            return track.C2c();
        } catch (Throwable t) {
            return false;
        }
    }

    /** The toggles that make sense for a track: none on the master, Group only inside a group, Dry and Master only on effect tracks. */
    static int applicable(CmH doc, PiT track) {
        if (doc == null || track == null || track == master(doc)) return 0;
        int k = MASTER | DRY;
        if (effectTrack(track)) return k; // an effect track has no sends to return and isn't in a group's chain
        k |= RETURN;
        if (outerGroup(doc, track) != null) k |= GROUP;
        return k;
    }

    static String name(int kind) {
        return kind == DRY ? "Dry" : kind == GROUP ? "Group FX" : kind == RETURN ? "Return FX" : "Master FX";
    }

    static ZWV mixer(PiT track) {
        return track.LYs();
    }

    static boolean solo(PiT track) {
        return mixer(track).tWW();
    }

    static void solo(PiT track, boolean on) {
        mixer(track).Gef(on);
    }
}
