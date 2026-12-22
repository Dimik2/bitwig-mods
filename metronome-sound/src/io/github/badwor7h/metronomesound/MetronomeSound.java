package io.github.badwor7h.metronomesound;

import bitwig.obf.SF;   // a named set of hidden preview players in a project
import bitwig.obf.PiT;  // a track
import bitwig.obf.cJw;  // Bitwig's Settings page: builds a labelled row
import bitwig.obf.drf;  // Bitwig's UI
import bitwig.obf.dwF;  // a widget
import bitwig.obf.fS;   // a track's monitor mode: beI = Off, Gef = Auto, sCA = On
import bitwig.obf.fV;   // a track's type: Gef = audio
import bitwig.obf.niU;  // the project's metronome
import bitwig.obf.sgf;  // a device
import bitwig.obf.wtA;  // something that puts out audio
import bitwig.obf.HIp;  // an output's routing (where it goes)
import bitwig.obf.n2W;  // a parameter that can be set
import bml.api.Arg;
import bml.api.At;
import bml.api.Bml;
import bml.api.Hook;
import bml.api.Return;
import bml.api.This;
import com.bitwig.ramona.core.ClS;                            // finds who edits a project
import com.bitwig.ramona.core.jyE;                            // a project object
import com.bitwig.ramona.core.oey;                            // who edits the project here (this Bitwig)
import com.bitwig.flt.document.core.master.CmH;               // the project
import com.bitwig.flt.document.core.master.sJU;               // a track of any kind
import com.bitwig.flt.document.core.master.device.k3K;        // a track's device chain
import com.bitwig.flt.document.core.master.file_preview.WNY;  // a preview player's hidden track group
import com.bitwig.flt.document.core.master.file_preview.bNN;  // a hidden preview player

import java.io.File;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * Transport: Metronome Sound.
 *
 * Bitwig's audio engine makes the click itself (a short square wave) and has no setting for its sound. The
 * project sends that click to the bus the browser preview uses. This mod sends it through a hidden track
 * with one of Bitwig's own devices first, so its timing, volume, ticks and pre-roll stay Bitwig's.
 * Projects are changed on Bitwig's UI thread only; {@link #TIMER} just waits.
 */
public final class MetronomeSound {
    static final String ID = "metronome-sound";
    static final String VERSION = "0.1.0";
    static final Bml.Mod MOD = Bml.mod(ID);

    static final String[] NAMES = {"Bitwig Default", "Filtered", "Resonant Ping"};
    /** The devices each sound uses, files in Bitwig's own library: Filtered cuts the lows, then the highs. */
    private static final String[][] DEVICES = {{}, {"Filter", "Filter"}, {"Resonator Bank"}};
    static final String SOUND_LABEL = "Metronome sound", ZONE_LABEL = "Frequency Range", HZ_LABEL = "Pitch (Hz)", MS_LABEL = "Length (ms)";
    private static final String SOUND = "sound", STARTING = "starting";

    /** What the mod added to one project. */
    private static final class Rig {
        bNN player;
        WNY group;
        final Map<Integer, PiT> tracks = new HashMap<>();
        boolean stockMoved; // the click no longer goes straight to the preview bus
        int request;
    }

    private static final Map<CmH, Rig> RIGS = new WeakHashMap<>();
    private static final ScheduledExecutorService TIMER = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, ID);
        t.setDaemon(true);
        return t;
    });

    /** Whether this session has looked at how the last one ended. */
    private static boolean checkedStart;

    private MetronomeSound() { }

    // ---------------------------------------------------------------- settings

    static int sound() {
        try {
            int s = MOD.settings().getInt(SOUND, 0);
            return s < 0 || s >= NAMES.length ? 0 : s;
        } catch (Throwable t) {
            return 0;
        }
    }

    static void setSound(int s) {
        put(SOUND, s);
        showRows();
        List<CmH> open;
        synchronized (RIGS) { open = new ArrayList<>(RIGS.keySet()); }
        for (CmH project : open) apply(project);
    }

    private static volatile Zone zone;
    private static volatile int ringHz, ringMs;

    static Zone zone() {
        Zone z = zone;
        if (z == null) zone = z = Zone.of(get("zone_centre", 0) == 0 ? Zone.DEFAULT.centre : get("zone_centre", 0),
            get("zone_width_x100", (int) (Zone.DEFAULT.octaves * 100)) / 100.0);
        return z;
    }

    static void setZone(Zone z, boolean save) {
        zone = z;
        tuneAll(1);
        if (!save) return;
        put("zone_centre", (int) Math.round(z.centre));
        put("zone_width_x100", (int) Math.round(z.octaves * 100));
    }

    static double ringHz() {
        if (ringHz == 0) ringHz = get("ring_hz", 880);
        return ringHz;
    }

    static void setRingHz(double v) {
        ringHz = (int) Math.round(v);
        putLater("ring_hz", ringHz);
        tuneAll(2);
    }

    static double ringMs() {
        if (ringMs == 0) ringMs = get("ring_ms", 150);
        return ringMs;
    }

    static void setRingMs(double v) {
        ringMs = (int) Math.round(v);
        putLater("ring_ms", ringMs);
        tuneAll(2);
    }

    private static int get(String key, int otherwise) {
        try {
            return MOD.settings().getInt(key, otherwise);
        } catch (Throwable t) {
            return otherwise;
        }
    }

    private static void put(String key, int v) {
        try {
            MOD.settings().putInt(key, v);
            MOD.settings().flush();
        } catch (Throwable t) {
            log("saving " + key + " failed", t);
        }
    }

    private static ScheduledFuture<?> flush;

    /** Keeps a value now and writes the file once a slider has rested, not at every step of a drag. */
    private static void putLater(String key, int v) {
        try {
            MOD.settings().putInt(key, v);
            if (flush != null) flush.cancel(false);
            flush = TIMER.schedule(() -> drf.EO().asyncExec(() -> {
                try {
                    MOD.settings().flush();
                } catch (Throwable t) {
                    log("saving the settings failed", t);
                }
            }), 500, TimeUnit.MILLISECONDS);
        } catch (Throwable t) {
            log("saving " + key + " failed", t);
        }
    }

    // ---------------------------------------------------------------- hooks

    /** The metronome joined a project: Bitwig has just sent it to the preview bus. */
    @Hook(target = niU.class, method = "beI(Lcom/bitwig/flt/document/core/master/CmH;)V", at = At.BEFORE_RETURN, id = "metronome-attached")
    public static void attached(@This Object metronome, @Arg(0) Object project) {
        try {
            if (!(project instanceof CmH p)) return;
            synchronized (RIGS) { RIGS.putIfAbsent(p, new Rig()); }
            applyLater(p, 1);
        } catch (Throwable t) {
            log("noting a project's metronome failed", t);
        }
    }

    /** The project is closing: give the bus its click back first, as Bitwig is about to remove it. */
    @Hook(target = niU.class, method = "beI(Lcom/bitwig/flt/document/core/master/CmH;Z)V", at = At.ENTRY, id = "metronome-detaching")
    public static void detaching(@This Object metronome, @Arg(0) Object project) {
        try {
            if (!(project instanceof CmH p)) return;
            Rig rig;
            synchronized (RIGS) { rig = RIGS.remove(p); }
            if (rig != null) {
                rig.request++;
                if (rig.stockMoved) stock(p, (niU) metronome, rig, true);
            }
        } catch (Throwable t) {
            log("giving a closing project its click back failed", t);
        }
    }

    private static final ThreadLocal<String> ROW = new ThreadLocal<>();

    /** Our section's rows after the sound's own, in the order MetronomeSettings declares them. */
    private static final String[] OUR_ROWS = {ZONE_LABEL, HZ_LABEL, MS_LABEL};
    /** Which of them comes next; -1 outside our section. */
    private static int nextRow = -1;

    /** Bitwig builds a labelled Settings row: is it one of ours? */
    @Hook(target = cJw.class, method = "BBg(Ljava/lang/String;LdwF;)LdwF;", at = At.ENTRY, id = "settings-row-label")
    public static void rowLabel(@Arg(0) String label) {
        // Other mods may use the same short labels, so a row is ours only in our section's own order
        if (SOUND_LABEL.equals(label)) nextRow = 0;
        else if (nextRow >= 0 && nextRow < OUR_ROWS.length && OUR_ROWS[nextRow].equals(label)) nextRow++;
        else nextRow = -1;
        ROW.set(nextRow > 0 ? label : null);
    }

    /** Our row is built: the pad's placeholder is replaced, with Bitwig's own row helper, and only the chosen sound's rows are shown. */
    @Hook(target = cJw.class, method = "BBg(Ljava/lang/String;LdwF;)LdwF;", at = At.WRAP_RETURN, id = "settings-row-pad")
    public static dwF rowPad(@Return dwF row) {
        String label = ROW.get();
        ROW.remove();
        if (label == null) return row;
        dwF shown = row;
        try {
            if (label.equals(ZONE_LABEL)) shown = cJw.Gef(cJw.unz(label), Pad.boxed());
        } catch (Throwable t) {
            log("Settings: the pad failed", t);
        }
        ROWS.put(label, new WeakReference<>(shown));
        showRows();
        return shown;
    }

    /** The Settings rows that belong to one sound, by label, as last built. */
    private static final Map<String, WeakReference<dwF>> ROWS = new HashMap<>();

    private static int soundOf(String label) {
        return ZONE_LABEL.equals(label) ? 1 : HZ_LABEL.equals(label) || MS_LABEL.equals(label) ? 2 : 0;
    }

    /** Shows only the chosen sound's rows. */
    private static void showRows() {
        for (Map.Entry<String, WeakReference<dwF>> e : ROWS.entrySet()) {
            dwF row = e.getValue().get();
            if (row == null) continue;
            try {
                row.t_(soundOf(e.getKey()) == sound()); // shown or hidden; a hidden row takes no room
            } catch (Throwable t) {
                log("showing or hiding a Settings row failed", t);
            }
        }
    }

    // ---------------------------------------------------------------- routing

    /** A project gets its folder a while after its metronome; until then it can't load devices. */
    private static void applyLater(CmH project, int attempt) {
        TIMER.schedule(() -> drf.EO().asyncExec(() -> {
            if (project.PJ3() != null) apply(project);
            else if (attempt < 10) applyLater(project, attempt + 1);
            // else: not a project of the user's, but one Bitwig loads browser samples into
        }), attempt == 1 ? 2 : 3, TimeUnit.SECONDS);
    }

    private static void apply(CmH project) {
        Rig rig;
        synchronized (RIGS) { rig = RIGS.get(project); }
        if (rig == null || project.PJ3() == null) return;
        int sound = sound();
        int request = ++rig.request;
        niU metronome = project.DpD();
        if (sound == 0) {
            if (rig.stockMoved) stock(project, metronome, rig, true);
            for (PiT t : rig.tracks.values()) disconnect(t);
            return;
        }
        try {
            boolean first = !checkedStart;
            checkedStart = true;
            if (first && MOD.settings().getInt(STARTING, 0) != 0) {
                log("Bitwig stopped while the last sound was being set up; back to " + NAMES[0], null);
                put(STARTING, 0);
                put(SOUND, 0);
                return;
            }
            put(STARTING, 1);
            TIMER.schedule(() -> put(STARTING, 0), 10, TimeUnit.SECONDS);
            if (rig.group == null) {
                oey here = ClS.Gef((jyE) project);
                if (here == null) throw new IllegalStateException("no local user in the project");
                SF set = project.jTs(here.Gef()); // this Bitwig's own set, the one its browser preview uses
                rig.player = set.byf();       // one more hidden player in it (Bitwig doesn't save players)
                rig.player.MgQ();             // referenced, so it stays
                rig.player.unz();             // in use
                rig.group = rig.player.n1g();
                rig.group.smz().pEy().sM3().beI(false); // the group's own track: not muted
                project.CjH().beI((HIp) rig.group.smz().kWU()); // its output: the preview bus, as the browser preview
            }
            PiT ready = rig.tracks.get(sound);
            if (ready != null) {
                connect(project, metronome, rig, sound);
                return;
            }
            PiT track = rig.group.sCA(fV.Gef); // makes a track for the group, without adding it
            rig.group.beI((sJU) track);        // adds it, as Bitwig's own Add Track does next
            load(track.YQe(), DEVICES[sound], 0, () -> {
                rig.tracks.put(sound, track);
                tune(track, sound, true);
                if (rig.request == request) connect(project, metronome, rig, sound);
            });
        } catch (Throwable t) {
            log("setting up " + NAMES[sound] + " failed: staying on Bitwig's click", t);
            put(STARTING, 0); // it failed, but Bitwig didn't stop
            if (rig.stockMoved) stock(project, metronome, rig, true);
        }
    }

    /** Loads the devices one after another, then runs {@code then}. */
    private static void load(k3K chain, String[] names, int i, Runnable then) {
        if (i == names.length) {
            then.run();
            return;
        }
        File file = device(names[i]);
        if (file == null) throw new IllegalStateException("no device file for " + names[i]);
        chain.beI(file.getPath(), i, new Loaded(result -> drf.EO().asyncExec(() -> {
            try {
                if (chain.IvP().size() != i + 1) log(names[i] + " didn't load: staying on Bitwig's click", null);
                else load(chain, names, i + 1, then);
            } catch (Throwable t) {
                log("after loading failed", t);
            }
        })));
    }

    /** The click into this sound's track, and no longer straight to the bus. */
    private static void connect(CmH project, niU metronome, Rig rig, int sound) {
        for (Map.Entry<Integer, PiT> e : rig.tracks.entrySet()) if (e.getKey() != sound) disconnect(e.getValue());
        PiT track = rig.tracks.get(sound);
        track.kT().beI((wtA) metronome.qJX()); // the track's input: the click
        track.beI(fS.sCA);                     // monitor On, so the input is heard
        if (track.kT().LYs() != metronome.qJX()) {
            log("the track didn't take the click as its input: staying on Bitwig's click", null);
            if (rig.stockMoved) stock(project, metronome, rig, true);
            return;
        }
        if (!rig.stockMoved) stock(project, metronome, rig, false);
    }

    private static void disconnect(PiT track) {
        try {
            track.kT().scr(); // no input
        } catch (Throwable t) {
            log("disconnecting a track failed", t);
        }
    }

    /** Bitwig's own route for the click: straight to the preview bus (on), or taken off it. */
    private static void stock(CmH project, niU metronome, Rig rig, boolean on) {
        wtA click = metronome.qJX();
        boolean there = project.CjH().Anf().contains(click);
        if (on && !there) project.CjH().beI(click);
        if (!on && there) project.CjH().Gef(click);
        rig.stockMoved = !on;
    }

    // ---------------------------------------------------------------- devices

    private static File device(String name) {
        List<File> roots = new ArrayList<>();
        for (File f = new File(System.getProperty("java.home", "")); f != null; f = f.getParentFile()) roots.add(f);
        try {
            for (File f = new File(CmH.class.getProtectionDomain().getCodeSource().getLocation().toURI()); f != null; f = f.getParentFile()) roots.add(f);
        } catch (Throwable ignored) { }
        roots.add(new File("/Applications/Bitwig Studio.app/Contents"));
        for (File r : roots) {
            for (String dir : new String[] {"Resources/Library/devices", "resources/Library/devices"}) {
                File f = new File(new File(r, dir), name + ".bwdevice");
                if (f.isFile()) return f;
            }
        }
        return null;
    }

    // ---------------------------------------------------------------- the sounds

    private static void tuneAll(int sound) {
        List<Rig> rigs;
        synchronized (RIGS) { rigs = new ArrayList<>(RIGS.values()); }
        for (Rig rig : rigs) {
            PiT track = rig.tracks.get(sound);
            if (track != null) tune(track, sound, false);
        }
    }

    private static void tune(PiT track, int sound, boolean first) {
        try {
            List<?> devices = track.YQe().IvP();
            if (sound == 1) {
                sgf cutLows = (sgf) devices.get(0), cutHighs = (sgf) devices.get(1);
                if (first) {
                    mode(cutLows, "high-pass");
                    mode(cutHighs, "low-pass");
                    set(cutLows, "RESONANCE", 0.25);
                    set(cutHighs, "RESONANCE", 0.25);
                }
                Zone z = zone();
                set(cutLows, "CUTOFF", cutoff(z.low()));
                set(cutHighs, "CUTOFF", cutoff(z.high()));
            } else if (sound == 2) {
                sgf bank = (sgf) devices.get(0);
                if (first) for (int band = 3; band <= 6; band++) set(bank, "GAIN" + band, 0);
                Ring.Bands t = Ring.tune(ringHz(), ringMs());
                double all = Math.max(-24, Math.min(24, Math.max(t.db1(), t.hz2() == 0 ? -99 : t.db2()) - 12));
                set(bank, "GAIN", 0.5 + all / 48);          // -24 to +24 dB
                band(bank, 1, t.hz1(), t.q1(), t.db1() - all);
                if (t.hz2() == 0) set(bank, "GAIN2", 0);
                else band(bank, 2, t.hz2(), t.q2(), t.db2() - all);
            }
        } catch (Throwable t) {
            log("tuning " + NAMES[sound] + " failed", t);
        }
    }

    private static void band(sgf bank, int n, double hz, double q, double db) {
        set(bank, "FREQ" + n, Math.log(hz / 20) / Math.log(1000));       // 20 Hz to 20 kHz
        set(bank, "Q" + n, (Math.log10(q) - Math.log10(0.2)) / (3 - Math.log10(0.2))); // 0.2 to 1000
        set(bank, "GAIN" + n, 0.5 * Math.pow(10, db / 60));              // the level's cube root, 0 to 2
    }

    /** The Filter's cutoff: a note number, 18 to 135. */
    private static double cutoff(double hz) {
        return (69 + 12 * Math.log(hz / 440) / Math.log(2) - 18) / 117;
    }

    private static n2W parameter(sgf device, String id) {
        return (n2W) device.Gef("CONTENTS/" + id);
    }

    /** Sets a parameter, normalised 0 to 1. */
    private static void set(sgf device, String id, double v) {
        parameter(device, id).MgQ(Math.max(0, Math.min(1, v)));
    }

    /** Sets the Filter's mode by its name, the steeper one when there are two. */
    private static void mode(sgf filter, String wanted) {
        n2W p = parameter(filter, "FILTER_TYPE");
        String last = null;
        double best = -1;
        for (int i = 0; i <= 60; i++) {
            p.MgQ(i / 60.0);
            String name = String.valueOf(p.sSO()); // the mode as Bitwig shows it
            if (name.equals(last)) continue;
            last = name;
            if (name.toLowerCase().startsWith(wanted) && (best < 0 || name.contains("4"))) best = i / 60.0;
        }
        if (best < 0) throw new IllegalStateException("no " + wanted + " mode");
        p.MgQ(best);
    }

    // ---------------------------------------------------------------- logging

    /** Failures only, to Bitwig's log. */
    static void log(String text, Throwable t) {
        try {
            if (t == null) MOD.log(text); else MOD.log(text, t);
        } catch (Throwable ignored) { }
    }
}
