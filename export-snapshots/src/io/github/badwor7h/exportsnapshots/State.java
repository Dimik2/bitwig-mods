package io.github.badwor7h.exportsnapshots;

import bitwig.obf.Oo2; // the project's export range: beI() From, BBg() To (beats); beI(d) / Gef(d) set them
import bitwig.obf.YCD; // a track (zCn.mEL() gives it): cb_() its name
import bitwig.obf.cKJ; // the Export Audio dialog
import bitwig.obf.cxg; // a list selection: the ticked rows of the Tracks tree
import bitwig.obf.eoq; // a row of a tree: its object (Gef()) and its parent row (field Gef)
import bitwig.obf.lIU; // a boolean value
import bitwig.obf.uB1; // a value: getValue / setValue
import bitwig.obf.yvd; // WAV bit depth: 16 / 24 / 32
import com.bitwig.flt.app.Hvv; // Bitwig's application
import com.bitwig.flt.document.core.iface.bMt; // a project
import com.bitwig.flt.document.core.iface.uVN; // a group of tracks (the project's root, a group track)
import com.bitwig.flt.document.core.iface.zCn; // a track or group in the tracks tree
import com.bitwig.flt.prefs.NyT; // Export Audio's preferences: formats, settings, options, last folder

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Reads the whole Export Audio window into a Map (JSON), and puts one back. */
final class State {
    static final int FORMAT = 1;
    static final String CUE_GET = "io.github.badwor7h.export-cue-sections.state.get";
    static final String CUE_SET = "io.github.badwor7h.export-cue-sections.state.set";
    static final String FX_GET = "io.github.badwor7h.export-stem-fx.state.get";
    static final String FX_SET = "io.github.badwor7h.export-stem-fx.state.set";

    private State() {
    }

    private static NyT prefs() {
        return Hvv.mEL().oHY().wBT(); // what cKJ.UnB() returns
    }

    // ---------- the values, by name ----------

    /** Format ticks (Bitwig's own NyT getters, in the window's order). */
    private static Map<String, lIU> formats(NyT p) {
        Map<String, lIU> m = new LinkedHashMap<>();
        m.put("wav", p.neH());
        m.put("flac", p.BZt());
        m.put("opus", p.UIe());
        m.put("vorbis", p.cCV());
        m.put("mp3", p.jTT());
        return m;
    }

    /** The settings dropdowns next to the formats, and the sample rate. */
    private static Map<String, uB1> choices(NyT p) {
        Map<String, uB1> m = new LinkedHashMap<>();
        m.put("wav_flac", p.ogS()); // the dropdown next to FLAC (WAV's dither / format)
        m.put("opus", p.Bqd());
        m.put("mp3", p.zzi());
        m.put("vorbis", p.ccv());
        m.put("sample_rate", p.af());
        return m;
    }

    /** The Options ticks, in the window's order. */
    private static Map<String, lIU> options(NyT p) {
        Map<String, lIU> m = new LinkedHashMap<>();
        m.put("option_1", p.Hqm());
        m.put("option_2", p.PJ3());
        m.put("option_3", p.mEL());
        m.put("option_4", p.JTf());
        return m;
    }

    // ---------- capture ----------

    static Map<String, Object> capture(cKJ dialog) {
        Map<String, Object> s = new LinkedHashMap<>();
        s.put("export_states_format", FORMAT);
        s.put("saved_with", "Export: Snapshots " + ExportSnapshots.VERSION);
        s.put("saved_at", LocalDateTime.now().withNano(0).toString());
        NyT p = prefs();

        Map<String, Object> formats = new LinkedHashMap<>();
        for (Map.Entry<String, lIU> e : formats(p).entrySet()) {
            try { formats.put(e.getKey(), e.getValue().getBoolValue()); } catch (Throwable t) { ExportSnapshots.log("format " + e.getKey(), t); }
        }
        s.put("formats", formats);

        Map<String, Object> settings = new LinkedHashMap<>();
        try {
            Object depth = dialog.ymo.getValue();
            if (depth instanceof yvd d) settings.put("wav_bit_depth", d.name());
        } catch (Throwable t) {
            ExportSnapshots.log("wav bit depth", t);
        }
        for (Map.Entry<String, uB1> e : choices(p).entrySet()) {
            try {
                Object v = e.getValue().getValue();
                settings.put(e.getKey(), v instanceof Enum<?> en ? en.name() : String.valueOf(v));
                ExportSnapshots.log("choice " + e.getKey() + " = " + v + " (" + (v == null ? "null" : v.getClass().getName()) + ")");
            } catch (Throwable t) {
                ExportSnapshots.log("choice " + e.getKey(), t);
            }
        }
        s.put("settings", settings);

        Map<String, Object> options = new LinkedHashMap<>();
        for (Map.Entry<String, lIU> e : options(p).entrySet()) {
            try { options.put(e.getKey(), e.getValue().getBoolValue()); } catch (Throwable t) { ExportSnapshots.log("option " + e.getKey(), t); }
        }
        s.put("options", options);

        try {
            Oo2 r = range(dialog);
            Map<String, Object> range = new LinkedHashMap<>();
            range.put("from_beats", r.beI());
            range.put("to_beats", r.BBg());
            s.put("range", range);
        } catch (Throwable t) {
            ExportSnapshots.log("range", t);
        }

        try {
            s.put("destination_folder", p.fmw());
        } catch (Throwable t) {
            ExportSnapshots.log("destination folder", t);
        }

        s.put("tracks", tracks(dialog));

        try {
            Object g = System.getProperties().get(CUE_GET);
            if (g instanceof Supplier<?> sup) {
                Object m = sup.get();
                if (m instanceof Map<?, ?> map) s.put("cue_sections", new LinkedHashMap<>(map));
                ExportSnapshots.log("cue sections: " + (m instanceof Map<?, ?> mm ? mm.size() + " values" : "none open"));
            } else {
                ExportSnapshots.log("cue sections: Export: Cue Sections 0.10.5+ not loaded");
            }
        } catch (Throwable t) {
            ExportSnapshots.log("cue sections", t);
        }
        try {
            if (System.getProperties().get(FX_GET) instanceof Supplier<?> sup && sup.get() instanceof Map<?, ?> map) {
                s.put("stem_fx", new LinkedHashMap<>(map)); // Export Stems with Bus FX: its icons, by track name
            }
        } catch (Throwable t) {
            ExportSnapshots.log("stem fx", t);
        }
        ExportSnapshots.log("captured: " + s);
        return s;
    }

    /** The project's export range, as cKJ.Gef reads it (bMt.vNR().mYH()); the dialog's dYz() read 0 / 0. */
    private static Oo2 range(cKJ dialog) {
        Oo2 r = dialog.fBD().vNR().mYH();
        ExportSnapshots.log("range: " + r.beI() + " to " + r.BBg() + " beats");
        return r;
    }

    @SuppressWarnings("unchecked")
    private static List<Object> tracks(cKJ dialog) {
        List<Object> out = new ArrayList<>();
        try {
            cxg sel = dialog.iMb.fBD().TaR();
            Object v = sel.getValue();
            if (!(v instanceof List<?> rows)) return out;
            for (Object o : rows) {
                if (!(o instanceof eoq q)) continue;
                Object item = q.Gef();
                Map<String, Object> t = new LinkedHashMap<>();
                t.put("name", name(item));
                t.put("path", path(q));
                String id = id(item);
                if (id != null) t.put("id", id);
                out.add(t);
            }
            ExportSnapshots.log("tracks ticked: " + out);
        } catch (Throwable t) {
            ExportSnapshots.log("tracks", t);
        }
        return out;
    }

    static String name(Object item) {
        try {
            if (item instanceof zCn z) {
                YCD track = z.mEL();
                if (track != null) return track.cb_();
            }
        } catch (Throwable t) {
            ExportSnapshots.log("track name", t);
        }
        return String.valueOf(item);
    }

    /** The track's ID inside the project: it stays when the track is renamed or moved. */
    static String id(Object item) {
        try {
            if (item instanceof com.bitwig.flt.document.core.master.rMD r) {
                java.util.UUID u = r.iFu();
                return u == null ? null : u.toString();
            }
        } catch (Throwable t) {
            ExportSnapshots.log("track id", t);
        }
        return null;
    }

    /** "Group/Track": the names from the top, without the project's root. */
    static String path(eoq q) {
        List<String> names = new ArrayList<>();
        for (eoq r = q; r != null; r = r.Gef) {
            if (r.Gef == null) break; // the root (the project's top group)
            names.add(0, name(r.Gef()));
        }
        return String.join("/", names);
    }

    // ---------- apply ----------

    /** Puts a state back; returns the line shown under the window. */
    @SuppressWarnings("unchecked")
    static String apply(cKJ dialog, Map<String, Object> s, String stateName) {
        ExportSnapshots.log("apply " + stateName + ": " + s);
        List<String> problems = new ArrayList<>();
        NyT p = prefs();

        if (s.get("formats") instanceof Map<?, ?> f) {
            for (Map.Entry<String, lIU> e : formats(p).entrySet()) {
                if (f.get(e.getKey()) instanceof Boolean b) setBool(e.getValue(), b, "format " + e.getKey());
            }
        }
        if (s.get("settings") instanceof Map<?, ?> st) {
            // WAV's bit depth first: changing it resets the dropdown next to FLAC
            if (st.get("wav_bit_depth") instanceof String d) {
                try {
                    dialog.ymo.setValue(yvd.valueOf(d));
                } catch (Throwable t) {
                    ExportSnapshots.log("wav bit depth " + d, t);
                }
            }
            for (Map.Entry<String, uB1> e : choices(p).entrySet()) {
                if (st.get(e.getKey()) instanceof String v) setChoice(e.getValue(), v, e.getKey());
            }
        }
        if (s.get("options") instanceof Map<?, ?> o) {
            for (Map.Entry<String, lIU> e : options(p).entrySet()) {
                if (o.get(e.getKey()) instanceof Boolean b) setBool(e.getValue(), b, "option " + e.getKey());
            }
        }
        if (s.get("range") instanceof Map<?, ?> r && r.get("from_beats") instanceof Number from
            && r.get("to_beats") instanceof Number to) {
            try {
                Oo2 range = range(dialog);
                range.beI(from.doubleValue());
                range.Gef(to.doubleValue());
            } catch (Throwable t) {
                ExportSnapshots.log("range", t);
            }
        }
        if (s.get("destination_folder") instanceof String folder && !folder.isEmpty()) {
            try {
                p.beI(folder);
            } catch (Throwable t) {
                ExportSnapshots.log("destination folder", t);
            }
        }
        if (s.get("tracks") instanceof List<?> tracks) {
            int missing = applyTracks(dialog, (List<Object>) tracks);
            if (missing > 0) problems.add(missing + (missing == 1 ? " track" : " tracks") + " not found");
        }
        if (s.get("cue_sections") instanceof Map<?, ?> cue) {
            try {
                Object c = System.getProperties().get(CUE_SET);
                if (c instanceof Consumer<?> set) {
                    Map<String, String> m = new LinkedHashMap<>();
                    for (Map.Entry<?, ?> e : cue.entrySet()) m.put(String.valueOf(e.getKey()), String.valueOf(e.getValue()));
                    ((Consumer<Map<String, String>>) set).accept(m);
                } else {
                    problems.add("Cue Sections not loaded");
                }
            } catch (Throwable t) {
                ExportSnapshots.log("cue sections", t);
                problems.add("Cue Sections not set");
            }
        }
        if (System.getProperties().get(FX_SET) instanceof Consumer<?> set) {
            // a snapshot without icons turns them all off
            Map<String, String> m = new LinkedHashMap<>();
            if (s.get("stem_fx") instanceof Map<?, ?> fx) for (Map.Entry<?, ?> e : fx.entrySet()) m.put(String.valueOf(e.getKey()), String.valueOf(e.getValue()));
            try {
                ((Consumer<Map<String, String>>) set).accept(m);
            } catch (Throwable t) {
                ExportSnapshots.log("stem fx", t);
                problems.add("Bus FX icons not set");
            }
        } else if (s.get("stem_fx") instanceof Map<?, ?> fx && !fx.isEmpty()) {
            problems.add("Export Stems with Bus FX not loaded");
        }
        String line = "Opened snapshot “" + stateName + "”" + (problems.isEmpty() ? "" : " · " + String.join(" · ", problems));
        ExportSnapshots.log(line);
        return line;
    }

    private static void setBool(lIU v, boolean b, String what) {
        try {
            if (v.getBoolValue() != b) v.setBoolValue(b);
        } catch (Throwable t) {
            ExportSnapshots.log(what, t);
        }
    }

    /** A dropdown's value: the option with the saved name, from the same set as its current value. */
    private static void setChoice(uB1 v, String saved, String what) {
        try {
            Object cur = v.getValue();
            if (cur instanceof Enum<?> en) {
                for (Object c : en.getDeclaringClass().getEnumConstants()) {
                    if (((Enum<?>) c).name().equals(saved)) {
                        if (c != cur) v.setValue(c);
                        return;
                    }
                }
                ExportSnapshots.log("choice " + what + ": no option " + saved);
            } else if (cur instanceof String) {
                v.setValue(saved);
            } else {
                ExportSnapshots.log("choice " + what + ": can't set a " + (cur == null ? "null" : cur.getClass().getName()));
            }
        } catch (Throwable t) {
            ExportSnapshots.log("choice " + what, t);
        }
    }

    /** Ticks the saved tracks: by ID, or by Group/Track names when the ID isn't in this project. */
    private static int applyTracks(cKJ dialog, List<Object> saved) {
        try {
            bMt project = dialog.fBD();
            uVN root = project.EVg();
            List<eoq> all = new ArrayList<>();
            walk(root, new eoq(root), all);

            Set<String> ids = new HashSet<>();
            for (eoq q : all) { String id = id(q.Gef()); if (id != null) ids.add(id); }

            List<eoq> pick = new ArrayList<>();
            int missing = 0;
            for (Object o : saved) {
                if (!(o instanceof Map<?, ?> t)) continue;
                String id = t.get("id") instanceof String x ? x : null;
                String path = t.get("path") instanceof String x ? x : null;
                eoq found = null;
                for (eoq q : all) {
                    boolean hit = id != null && ids.contains(id) ? id.equals(id(q.Gef())) : path != null && path.equals(path(q));
                    if (hit) { found = q; break; }
                }
                if (found == null) { missing++; ExportSnapshots.log("track not found: " + t); }
                else if (!pick.contains(found)) pick.add(found);
            }
            ExportSnapshots.log("tracks: " + all.size() + " in the project, " + pick.size() + " to tick, " + missing + " missing");
            if (!pick.isEmpty()) {
                cxg sel = dialog.iMb.fBD().TaR();
                sel.setValue(pick);
                ExportSnapshots.log("tracks now: " + sel.getValue());
            }
            return missing;
        } catch (Throwable t) {
            ExportSnapshots.log("could not tick the tracks", t);
            return 0;
        }
    }

    private static void walk(uVN group, eoq row, List<eoq> out) {
        for (Object o : group.bcT()) {
            if (!(o instanceof zCn child)) continue;
            eoq q = new eoq(row, child);
            out.add(q);
            if (child instanceof uVN sub) walk(sub, q, out);
        }
    }
}
