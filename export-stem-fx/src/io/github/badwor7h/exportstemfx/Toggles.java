package io.github.badwor7h.exportstemfx;

import bitwig.obf.PiT; // a track
import com.bitwig.flt.document.core.master.CmH; // the project document

import java.io.File;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Which FX versions each track gets (Tracks.GROUP | RETURN | MASTER). Kept per track object while
 * Bitwig runs, and saved per project and track name, so they're back when the project is opened again.
 */
final class Toggles {
    private static final Map<PiT, Integer> LIVE = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<PiT, String> KEYS = Collections.synchronizedMap(new WeakHashMap<>());

    /** The project the dialog last showed (the start of its keys). */
    private static volatile String project = "";

    /** Repaints the open track list after a snapshot changed the toggles (set by FxColumn). */
    static volatile Runnable changed = () -> { };

    private Toggles() {
    }

    static int get(PiT track) {
        Integer v = LIVE.get(track);
        return v == null ? 0 : v;
    }

    /** A row of the dialog showed this track: read its saved toggles unless already known this session. */
    static int load(CmH doc, PiT track, String label) {
        String key = key(doc, label);
        project = key(doc, "");
        KEYS.put(track, key);
        Integer v = LIVE.get(track);
        if (v != null) return v;
        int saved = 0;
        try {
            saved = ExportStemFx.mod().settings().getInt(key, 0);
        } catch (Throwable t) {
            ExportStemFx.log("could not read the saved toggles", t);
        }
        LIVE.put(track, saved);
        return saved;
    }

    /** Turns one version on or off. */
    static int flip(PiT track, int kind) {
        int v = get(track) ^ kind;
        LIVE.put(track, v);
        String key = KEYS.get(track);
        if (key != null) {
            try {
                bml.api.Settings s = ExportStemFx.mod().settings();
                if (v == 0) s.remove(key); else s.putInt(key, v);
                s.flush();
            } catch (Throwable t) {
                ExportStemFx.log("could not save the toggles", t);
            }
        }
        return v;
    }

    /**
     * The first kind on in the project the dialog shows ("Group FX"), in the icons' order, or null.
     * shortcut: knows only the tracks the list has shown this session (as the export itself).
     */
    static String firstOn() {
        String p = project;
        int on = 0;
        synchronized (LIVE) {
            for (Map.Entry<PiT, Integer> e : LIVE.entrySet()) {
                String k = KEYS.get(e.getKey());
                if (k != null && k.startsWith(p)) on |= e.getValue();
            }
        }
        for (int kind : Tracks.KINDS) if ((on & kind) != 0) return Tracks.name(kind);
        return null;
    }

    /** For Export Snapshots: the open project's toggles, by track name ("Bass" -> "9"). */
    static java.util.Map<String, String> state() {
        java.util.Map<String, String> m = new java.util.TreeMap<>();
        String p = project;
        synchronized (LIVE) {
            for (Map.Entry<PiT, Integer> e : LIVE.entrySet()) {
                String k = KEYS.get(e.getKey());
                if (e.getValue() != 0 && k != null && k.startsWith(p)) m.put(k.substring(p.length()), String.valueOf(e.getValue()));
            }
        }
        return m;
    }

    /**
     * For Export Snapshots: puts a snapshot's toggles back. Tracks the list has shown and the snapshot
     * doesn't name are turned off; named tracks not shown yet get theirs when their row appears.
     */
    static void apply(java.util.Map<String, String> state) {
        String p = project;
        try {
            bml.api.Settings s = ExportStemFx.mod().settings();
            synchronized (LIVE) {
                for (Map.Entry<PiT, Integer> e : LIVE.entrySet()) {
                    String k = KEYS.get(e.getKey());
                    if (k == null || !k.startsWith(p)) continue;
                    int v = parse(state.get(k.substring(p.length())));
                    e.setValue(v);
                }
            }
            for (Map.Entry<PiT, Integer> e : new java.util.ArrayList<>(LIVE.entrySet())) {
                String k = KEYS.get(e.getKey());
                if (k != null && k.startsWith(p) && e.getValue() == 0) s.remove(k);
            }
            for (Map.Entry<String, String> e : state.entrySet()) {
                int v = parse(e.getValue());
                if (v == 0) s.remove(p + e.getKey()); else s.putInt(p + e.getKey(), v);
            }
            s.flush();
            ExportStemFx.log("snapshot toggles applied: " + state);
        } catch (Throwable t) {
            ExportStemFx.log("could not apply the snapshot's toggles", t);
        }
        changed.run();
    }

    private static int parse(String v) {
        try {
            return v == null ? 0 : Integer.parseInt(v.trim()) & (Tracks.GROUP | Tracks.RETURN | Tracks.MASTER | Tracks.DRY);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static String key(CmH doc, String label) {
        String project = "?";
        try {
            File folder = doc.PJ3().beI();
            if (folder != null) project = folder.getAbsolutePath();
        } catch (Throwable ignored) {
            // an unsaved project: the toggles last for this session
        }
        return "fx|" + project + "|" + label;
    }
}
