package io.github.badwor7h.exportfilenames;

import bitwig.obf.YCD; // a track as Export Audio lists it
import bitwig.obf.cKJ; // the Export Audio dialog
import bitwig.obf.dBz; // a button
import bitwig.obf.dXL; // a column or row of widgets
import bitwig.obf.dvv; // Bitwig's dialog base: its bottom row holds Cancel / OK
import bitwig.obf.dwF; // a widget
import bml.api.Arg;
import bml.api.At;
import bml.api.Bml;
import bml.api.Hook;
import bml.api.This;
import com.bitwig.flt.document.core.iface.bMt; // a project, as the dialog sees it
import com.bitwig.flt.document.core.iface.uVN; // a group of tracks (or the project's top level)
import com.bitwig.flt.document.core.master.CmH; // the project document
import com.bitwig.windowing_system.Jpp; // Bitwig's file chooser

import java.io.File;
import java.util.Properties;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Export: Filename Patterns. Bitwig names exported files itself: with several tracks, each file is
 * "[NN]track name.ext" in the folder you pick (cKJ.beI(File, YCD, boolean)); with one track, the Save
 * dialog is filled with the track's name (or "Project date time" for the master). This mod puts a
 * "Filename…" button left of Cancel / OK, where a pattern of [Tags] is set, and names the files by it.
 */
public final class FilenamePatterns {
    static final Bml.Mod MOD = Bml.mod("export-filename-patterns");
    static final String VERSION = "1.1.0";
    static final String KEY_PATTERN = "pattern";

    private FilenamePatterns() {
    }

    // ---------- the patterns (for every project): one for the master alone, one for tracks ----------

    static final String KEY_MASTER = "pattern_master";

    /**
     * Lets Export Snapshots (1.2.0+) save and put back the two patterns. Mods load in separate class
     * loaders, so the link is plain JDK types in the system properties, as Cue Sections and Bus FX do it.
     * An empty value means Bitwig's own naming (the default). Keys: pattern, pattern_master (keep stable).
     */
    static {
        try {
            java.util.Properties p = System.getProperties();
            p.put("io.github.badwor7h.export-filename-patterns.state.get", (java.util.function.Supplier<java.util.Map<String, String>>) () -> {
                // The patterns as this project uses them; "" = it follows the user's default (1.1.0)
                java.util.Map<String, String> m = new java.util.LinkedHashMap<>();
                File folder = projectFolder();
                String t = ProjectPatterns.get(folder, KEY_PATTERN), ms = ProjectPatterns.get(folder, KEY_MASTER);
                m.put(KEY_PATTERN, t == null ? "" : t);
                m.put(KEY_MASTER, ms == null ? "" : ms);
                return m;
            });
            p.put("io.github.badwor7h.export-filename-patterns.state.set", (java.util.function.Consumer<java.util.Map<String, String>>) m -> {
                // A snapshot sets this project's patterns, never the user's default (1.1.0)
                if (m == null) return;
                File folder = projectFolder();
                if (folder == null) { log("snapshot patterns not applied: the project has no folder yet"); return; }
                Properties now = ProjectPatterns.read(folder);
                String t = m.containsKey(KEY_PATTERN) ? blankNull(m.get(KEY_PATTERN)) : now.getProperty(KEY_PATTERN);
                String ms = m.containsKey(KEY_MASTER) ? blankNull(m.get(KEY_MASTER)) : now.getProperty(KEY_MASTER);
                ProjectPatterns.write(folder, KEY_PATTERN, t == null ? null : NamePattern.normalize(t), KEY_MASTER, ms == null ? null : NamePattern.normalize(ms));
                log("snapshot set this project's patterns: tracks " + t + ", master " + ms);
            });
        } catch (Throwable t) {
            MOD.log("could not register the state link", t);
        }
    }

    static String bitwigDefault(boolean master) {
        return master ? NamePattern.BITWIG_MASTER : NamePattern.BITWIG_TRACKS;
    }

    /**
     * The default as shown: Bitwig's own naming, plus " - [Cue Name]" while Export: Cue Sections
     * exports cues (it adds the cue's name that way), so the default says what the files get.
     */
    static String shownDefault(boolean master) {
        String def = bitwigDefault(master);
        try {
            cKJ d = exporting;
            if (cueSectionsOn() && d != null && cueCount(d.fBD()) > 0) def += NamePattern.CUE_SUFFIX;
        } catch (Throwable ignored) { }
        if (!master && stemFxOn() != null) def += NamePattern.FX_SUFFIX;
        return def;
    }

    private static String blankNull(String s) {
        return s == null || s.isBlank() ? null : s;
    }

    /** The pattern in use: this project's own (1.1.0), else the user's default. */
    static String pattern(boolean master) {
        String own = projectPattern(master);
        return own != null ? NamePattern.normalize(own) : defaultPattern(master);
    }

    /** This project's own pattern, or null when it follows the default (or has no folder). */
    static String projectPattern(boolean master) {
        try {
            return ProjectPatterns.get(projectFolder(), master ? KEY_MASTER : KEY_PATTERN);
        } catch (Throwable t) {
            log("could not read the project's pattern", t);
            return null;
        }
    }

    /** The user's default (the mod's settings; before 1.1.0 the only pattern there was). */
    static String defaultPattern(boolean master) {
        String def = shownDefault(master);
        try {
            String p = MOD.settings().get(master ? KEY_MASTER : KEY_PATTERN, def);
            // Tags saved under their 0.1–0.2 names ([Project], [Track], [#]…) are shown by today's names,
            // and a pattern equal to Bitwig's own naming as the default writes it now
            if (p == null || p.isBlank() || NamePattern.isBitwigDefault(p, def)) return def;
            return NamePattern.normalize(p);
        } catch (Throwable t) {
            log("could not read the pattern", t);
            return def;
        }
    }

    /** Save for This Project: both patterns kept with the project; one equal to the default follows it. */
    static void saveForProject(String tracks, String masterP) {
        File folder = projectFolder();
        if (folder == null) { log("not saved for the project: it has no folder yet"); return; }
        String t = sameAsDefault(false, tracks) ? null : NamePattern.normalize(tracks.trim());
        String m = sameAsDefault(true, masterP) ? null : NamePattern.normalize(masterP.trim());
        ProjectPatterns.write(folder, KEY_PATTERN, t, KEY_MASTER, m);
        log("saved for this project (" + folder + "): tracks " + (t == null ? "= default" : t) + ", master " + (m == null ? "= default" : m));
    }

    /** Save as Default: both become the user's default; this project follows it again. */
    static void saveAsDefault(String tracks, String masterP) {
        setPattern(false, tracks);
        setPattern(true, masterP);
        File folder = projectFolder();
        if (folder != null) ProjectPatterns.write(folder, KEY_PATTERN, null, KEY_MASTER, null);
    }

    private static boolean sameAsDefault(boolean master, String p) {
        String d = defaultPattern(master);
        if (p == null || p.isBlank()) return true;
        String n = NamePattern.normalize(p.trim());
        return n.equals(d) || NamePattern.isBitwigDefault(n, bitwigDefault(master)) && NamePattern.isBitwigDefault(d, bitwigDefault(master));
    }

    /** Sets the user's default for one case. */
    static void setPattern(boolean master, String p) {
        try {
            String def = bitwigDefault(master);
            // A default (with or without the cue ending) is saved as Bitwig's own, so it follows Cue Sections
            boolean isDef = p == null || p.isBlank() || NamePattern.isBitwigDefault(p, def);
            MOD.settings().put(master ? KEY_MASTER : KEY_PATTERN, isDef ? def : NamePattern.normalize(p.trim()));
            MOD.settings().flush();
            log((master ? "master" : "tracks") + " pattern set: " + pattern(master));
        } catch (Throwable t) {
            log("could not save the pattern", t);
        }
    }

    private static cKJ folderDialog;
    private static File folderOfDialog;

    /**
     * The open project's folder, or null for a project never saved (no .bwproject in it):
     * CmH.PJ3() → qAF, .beI(). Remembered per Export dialog: while files are named the dialog may not
     * reach its project any more (as Cue Sections' state, found in 1.1.0 testing).
     */
    static synchronized File projectFolder() {
        cKJ d = exporting;
        try {
            if (d != null && d.fBD() instanceof CmH doc && doc.PJ3() != null) {
                File f = doc.PJ3().beI();
                String[] saved = f == null ? null : f.list((dir, n) -> n.toLowerCase(java.util.Locale.ROOT).endsWith(".bwproject"));
                File folder = saved != null && saved.length > 0 ? f : null;
                folderDialog = d;
                folderOfDialog = folder;
                return folder;
            }
        } catch (Throwable t) {
            log("project folder not read", t);
        }
        return d != null && d == folderDialog ? folderOfDialog : null;
    }

    /** Bitwig's own test for the master's name: the master track (YCD.FOm()) at the project's top level. */
    static boolean isTopMaster(YCD track) {
        try {
            return track != null && track.FOm() && track.oHY() != null && track.oHY().oHY() == null;
        } catch (Throwable t) {
            return false;
        }
    }

    // ---------- log: Bitwig's log ----------

    static void log(String s) {
        MOD.log(s);
    }

    static void log(String s, Throwable t) {
        MOD.log(s, t);
    }

    // ---------- 1. the Filename… button ----------

    @Hook(id = "dialog-bottom-row", target = dvv.class, method = "sCA(LdXL;)V", at = At.ENTRY)
    public static void bottomRow(@This dvv dialog, @Arg(0) dXL row) {
        if (!(dialog instanceof cKJ export)) return;
        try {
            dBz button = export.VNw("Filename…"); // Bitwig's own dialog button, as Cancel / OK
            button.sCA((Runnable) () -> {
                try {
                    new PatternPopup(export).open(button);
                } catch (Throwable t) {
                    log("Filename popup failed", t);
                    toast("Filename popup failed: " + t);
                }
            });
            try {
                button.zzi("Choose how exported files are named.");
            } catch (Throwable t) {
                log("could not set the button tooltip", t);
            }
            row.IvP(button);
            log("button added to Export Audio; tracks \"" + pattern(false) + "\", master \"" + pattern(true) + "\"");
        } catch (Throwable t) {
            log("could not add the Filename button", t);
        }
    }

    // ---------- 2. one track: the name the Save dialog opens with ----------

    static volatile cKJ exporting;

    @Hook(id = "note-export-click", target = cKJ.class, method = "beI(I)V", at = At.ENTRY)
    public static void noteExportClick(@This cKJ dialog) {
        exporting = dialog;
    }

    /** Bitwig fills the Save dialog with "track name.ext" here; we fill it with the pattern's name. */
    @Hook(id = "save-dialog-name", target = cKJ.class, method = "beI(I)V",
          at = At.REPLACE_CALL, callOwner = Jpp.class, call = "beI(Ljava/io/File;)V", occurrence = 1)
    public static void saveDialogName(Jpp chooser, File suggested) {
        File use = suggested;
        try {
            cKJ dialog = exporting;
            List<?> tracks = dialog == null ? null : dialog.fpX();
            if (suggested != null && tracks != null && tracks.size() == 1 && tracks.get(0) instanceof YCD track) {
                boolean master = isTopMaster(track);
                String p = pattern(master);
                // Bitwig's master name uses the folder's name: the default is ours too when the file is named otherwise
                boolean bitwigsOwn = NamePattern.isBitwigDefault(p, bitwigDefault(master))
                    && (!master || projectName(dialog.fBD()).equals(safe(dialog.fBD()::Fhl)));
                if (!bitwigsOwn) {
                    String old = suggested.getName();
                    int dot = old.lastIndexOf('.');
                    Map<String, String> v = values(dialog, track, 1, 1);
                    String name = nameFor(p, v, dialog, suggested.getParentFile());
                    if (!name.isEmpty()) use = new File(suggested.getParentFile(), name + (dot > 0 ? old.substring(dot) : ""));
                    prefilled = name.isEmpty() ? null : name;
                    prefilledPattern = p;
                    prefilledValues = v;
                }
                log("save dialog (" + (master ? "master" : "track") + "): \"" + suggested.getName() + "\" -> \"" + use.getName() + "\"");
            }
        } catch (Throwable t) {
            log("could not name the Save dialog's file", t);
            use = suggested;
        }
        chooser.beI(use);
    }

    // ---------- 3. several tracks: each file's name in the chosen folder ----------

    private static volatile List<?> batch;

    /** The name put in the Save dialog (one track), to re-check its version in the folder actually chosen. */
    private static volatile String prefilled;
    // The pattern and values the Save dialog's name came from: by the time the file is written, Cue
    // Sections' state no longer says "on", and values() then dropped the cue placeholder (found in 1.1.0 testing).
    private static volatile String prefilledPattern;
    private static volatile Map<String, String> prefilledValues;

    @Hook(id = "note-batch", target = cKJ.class, method = "beI(Ljava/io/File;Ljava/util/List;Ljava/util/List;)V", at = At.ENTRY)
    public static void noteBatch(@This cKJ dialog, @Arg(1) List<?> tracks) {
        exporting = dialog;
        batch = tracks;
    }

    /**
     * Bitwig's per-track path: the chosen file (one track) or folder/[NN]track name (several), with
     * no extension. Bitwig adds the extension for each format and "2", "3"… to repeated names after this.
     */
    @Hook(id = "track-file-name", target = cKJ.class, method = "beI(Ljava/io/File;Ljava/util/List;Ljava/util/List;)V",
          at = At.REPLACE_CALL, callOwner = cKJ.class, call = "beI(Ljava/io/File;LYCD;Z)Ljava/lang/String;", occurrence = 1)
    public static String trackFileName(File chosen, YCD track, boolean several) {
        String bitwig = cKJ.beI(chosen, track, several);
        if (!several) {
            // One track: the name typed in the Save dialog stands. But if it is still the name we
            // prefilled and the pattern has [File Version #], its version was picked for the dialog's
            // starting folder: pick it again for the folder chosen (1.1.0, it overwrote v1 before).
            try {
                String pre = prefilled, p = prefilledPattern;
                Map<String, String> v = prefilledValues;
                prefilled = null;
                File file = new File(bitwig);
                if (pre != null && p != null && v != null && file.getName().equals(pre) && file.getParentFile() != null) {
                    if (NamePattern.uses(p, "File Version #")) {
                        String name = nameFor(p, v, exporting, file.getParentFile());
                        if (!name.isEmpty() && !name.equals(pre)) {
                            log("version re-picked in " + file.getParent() + ": " + pre + " -> " + name);
                            return new File(file.getParentFile(), name).getPath();
                        }
                    }
                }
            } catch (Throwable t) {
                log("version not re-checked", t);
            }
            return bitwig;
        }
        try {
            String p = pattern(false);
            if (NamePattern.isBitwigDefault(p, NamePattern.BITWIG_TRACKS)) return bitwig;
            List<?> all = batch;
            int index = all == null ? 1 : Math.max(1, all.indexOf(track) + 1);
            int total = all == null ? 1 : all.size();
            String name = nameFor(p, exporting, track, index, total, chosen);
            if (name.isEmpty()) {
                log("pattern gave an empty name for " + safe(track::cb_) + "; Bitwig's is used");
                return bitwig;
            }
            String path = new File(chosen, name).getPath();
            log("file " + index + "/" + total + ": " + new File(bitwig).getName() + " -> " + name);
            return path;
        } catch (Throwable t) {
            log("could not name a file; Bitwig's name is used", t);
            return bitwig;
        }
    }

    // ---------- the tags' values ----------

    /** Every tag's value for one track. */
    static Map<String, String> values(cKJ dialog, YCD track, int index, int total) {
        Map<String, String> v = new HashMap<>();
        LocalDateTime now = LocalDateTime.now();
        for (String[] line : NamePattern.FORMAT_LINES) for (int i = 1; i < line.length; i++) v.put(line[i], NamePattern.format(line[i], now));
        v.putAll(timeValues(now));
        v.put("File #", NamePattern.number(index, total));
        v.put("Exported Tracks #", String.valueOf(total));
        v.put("File Version #", "v1");
        if (track != null) {
            v.put("Track Name", safe(track::cb_));
            v.put("Track Type", isTopMaster(track) ? "Master" : trackMember(track, "track_type"));
            v.put("Comment", trackMember(track, "comment"));
            try {
                uVN parent = track.oHY();
                if (parent != null) {
                    int i = parent.Gef(track);
                    if (i >= 0) v.put("Track #", NamePattern.number(i + 1, 1));
                    // Groups above the track, innermost first (the project's top level has no parent)
                    java.util.List<String> groups = new java.util.ArrayList<>();
                    uVN top = parent;
                    for (uVN g = parent; g != null && groups.size() < 32; g = g.oHY()) {
                        top = g;
                        if (g.oHY() == null) break;
                        YCD group = g.np2();
                        if (group != null) groups.add(group.cb_());
                    }
                    if (!groups.isEmpty()) {
                        v.put("Group Name", groups.get(0));
                        v.put("Top Group Name", groups.get(groups.size() - 1));
                        java.util.Collections.reverse(groups);
                        v.put("Group Path", String.join(" - ", groups));
                    }
                    // The whole track list, top to bottom (groups included, as the track list shows them)
                    java.util.List<Object> all = new java.util.ArrayList<>();
                    flatten(top, all, 0);
                    v.put("Total Tracks #", String.valueOf(all.size()));
                    int pos = indexOfTrack(all, track);
                    if (pos >= 0) v.put("Track Position", NamePattern.number(pos + 1, all.size()));
                    if (isGroupTrack(top, track, 0)) v.put("Track Type", "Group"); // groups report their mix type
                }
            } catch (Throwable t) {
                log("track place not read", t);
            }
        }
        if (dialog != null) {
            bMt project = dialog.fBD();
            v.put("Project Name", projectName(project));
            v.putAll(rangeValues(dialog, project));
            v.put("Length (s)", length(dialog));
            try {
                double from = dialog.wGt.raV(), to = dialog.Heb.raV();
                bitwig.obf.fJ time = project.vNR().MgQ().VNw();
                int sig = time.beI(from);
                int num = bitwig.obf.bMt.byf(sig), den = bitwig.obf.bMt.Heb(sig);
                if (num > 0 && den > 0) v.put("Time Signature", num + "-" + den);
                else if (logSigOnce) {
                    logSigOnce = false;
                    log("time signature at beat " + from + ": raw " + sig + " -> " + num + "/" + den + "; bars counted in 4/4");
                }
                int n = num > 0 && den > 0 ? num : 4, dd = num > 0 && den > 0 ? den : 4;
                double bars = Math.max(0, (to - from) / (n * 4.0 / dd));
                v.put("Length (Bars)", NamePattern.bpm(bars)); // the same trimming: 0, 16, 16.5
            } catch (Throwable t) {
                log("time signature not read", t);
            }
            try {
                if (project instanceof CmH doc) {
                    Map<?, ?> info = doc.cS_(); // Bitwig's project info: title, artist, album…
                    put(v, "Artist", info.get("artist"));
                    put(v, "Title", info.get("title"));
                    put(v, "Album", info.get("album"));
                    put(v, "Genre", info.get("genre"));
                    put(v, "Producer", info.get("producer"));
                    put(v, "Writer", info.get("writer"));
                }
            } catch (Throwable t) {
                log("project info not read", t);
            }
            try {
                v.put("Sample Rate", NamePattern.sampleRate(dialog.UnB().kwH().beI()));
            } catch (Throwable t) {
                log("sample rate not read", t);
            }
            try {
                Object d = dialog.ymo.getValue();
                if (d instanceof bitwig.obf.yvd depth) v.put("Bit Depth", NamePattern.bitDepth(depth.Gef()));
            } catch (Throwable t) {
                log("bit depth not read", t);
            }
        }
        // [Cue Name] / [Cue #]: placeholders Export: Cue Sections fills per section, while its list is on
        if (dialog != null && cuesActive(dialog)) {
            v.put("Cue Name", NamePattern.CUE_TOKEN);
            v.put("Cue #", NamePattern.CUE_NO_TOKEN);
        }
        // [Stem Version]: a placeholder Export Stems with Bus FX fills per version (and removes for the regular file)
        if (stemFxInstalled()) v.put(NamePattern.FX_TAG, NamePattern.FX_TOKEN);
        NamePattern.bracketCues = understands("io.github.badwor7h.export-cue-sections.cue-tokens", NamePattern.CUE_TAG_TOKEN);
        NamePattern.bracketFx = understands("io.github.badwor7h.export-stem-fx.fx-token", NamePattern.FX_TAG_TOKEN);
        return v;
    }

    // ---------- [Track Type] / [Comment] (0.11.1, dev): read from the track's named members ----------

    /**
     * A track's member value by name, read from Bitwig's property handles (com.bitwig.ramona.core
     * objects print as "X[member_name=comment,object=…,value=…]"). Only methods returning such
     * handles are called: they are plain accessors. Known members: track_type (B3U: AUDIO, HYBRID…;
     * the master reads HYBRID), comment (Vyh).
     */
    static String trackMember(Object track, String want) {
        try {
            for (java.lang.reflect.Method m : track.getClass().getMethods()) {
                if (m.getParameterCount() != 0 || !m.getReturnType().getName().startsWith("com.bitwig.ramona.core.")) continue;
                Object h;
                try { h = m.invoke(track); } catch (Throwable t) { continue; }
                if (h == null) continue;
                String s = String.valueOf(h);
                int at = s.indexOf("member_name=");
                if (at < 0) continue;
                int comma = s.indexOf(',', at);
                String name = s.substring(at + 12, comma < 0 ? s.length() : comma);
                if (!name.equals(want)) continue;
                int val = s.indexOf(",value=");
                if (val < 0) return "";
                String value = s.substring(val + 7, s.endsWith("]") ? s.length() - 1 : s.length()).trim();
                return want.equals("track_type") ? NamePattern.trackType(value) : value;
            }
        } catch (Throwable t) {
            log("track member '" + want + "' not read", t);
        }
        return "";
    }


    // ---------- BPM and key over the export range: sampled, so cached briefly (an export names every
    // track, and the popup recomputes on each edit; From/To can't change meanwhile) ----------

    private static cKJ rangeDialog;
    private static double rangeFrom = Double.NaN, rangeTo = Double.NaN;
    private static long rangeAt;
    private static Map<String, String> rangeCache = Map.of();

    private static synchronized Map<String, String> rangeValues(cKJ dialog, bMt project) {
        double from = dialog.wGt.raV(), to = dialog.Heb.raV();
        long now = System.currentTimeMillis();
        if (dialog == rangeDialog && from == rangeFrom && to == rangeTo && now - rangeAt < 2000) return rangeCache;
        Map<String, String> v = new HashMap<>();
        v.put("BPM", bpm(dialog));
        try {
            // The live key at the start and the end of the range (KeyAt), as [BPM] gives both
            if (project instanceof CmH doc) {
                double end = Math.max(from, to - 1e-3);
                Object[] a = KeyAt.key(doc, from, null), z = KeyAt.key(doc, end, null);
                if (a != null) {
                    String ka = NamePattern.keyName((int) a[0], (String) a[1]), ca = NamePattern.camelot((int) a[0], (String) a[2]);
                    String kz = z == null ? ka : NamePattern.keyName((int) z[0], (String) z[1]);
                    String cz = z == null ? ca : NamePattern.camelot((int) z[0], (String) z[2]);
                    v.put("Key", ka.equals(kz) ? ka : ka + "-" + kz);
                    v.put("Camelot", ca.equals(cz) || cz.isEmpty() ? ca : ca.isEmpty() ? cz : ca + "-" + cz);
                }
            }
        } catch (Throwable t) {
            log("key not read", t);
        }
        rangeDialog = dialog; rangeFrom = from; rangeTo = to; rangeAt = now; rangeCache = v;
        return v;
    }

    /** The Date & Time tags' values: the only ones that change while Export Audio is open. Cheap. */
    static Map<String, String> timeValues(LocalDateTime now) {
        Map<String, String> v = new HashMap<>();
        v.put("Year", String.valueOf(now.getYear()));
        v.put("Month", String.format("%02d", now.getMonthValue()));
        v.put("Month Name", now.getMonth().getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH));
        v.put("Day", String.format("%02d", now.getDayOfMonth()));
        v.put("Weekday", now.getDayOfWeek().getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH));
        v.put("Hour", String.format("%02d", now.getHour()));
        v.put("Minute", String.format("%02d", now.getMinute()));
        v.put("Second", String.format("%02d", now.getSecond()));
        return v;
    }

    private static void put(Map<String, String> v, String tag, Object value) {
        if (value != null && !value.toString().isBlank()) v.put(tag, value.toString().trim());
    }

    /** Every track under a group, depth first, as the track list shows them: a group, then what's in it. */
    private static void flatten(uVN group, List<Object> out, int depth) {
        if (group == null || depth > 32) return;
        for (Object child : group.bcT()) {
            if (child instanceof uVN g) {
                out.add(g.np2()); // the group's own track
                flatten(g, out, depth + 1);
            } else {
                out.add(child);
            }
        }
    }

    /** Whether the track is a group's own track (a nested container's np2()). */
    private static boolean isGroupTrack(uVN group, YCD track, int depth) {
        if (group == null || depth > 32) return false;
        for (Object child : group.bcT()) {
            if (child instanceof uVN g && (g.np2() == track || isGroupTrack(g, track, depth + 1))) return true;
        }
        return false;
    }

    private static int indexOfTrack(List<Object> all, YCD track) {
        for (int i = 0; i < all.size(); i++) if (all.get(i) == track) return i;
        return -1;
    }

    /** The project's cue markers (as Cue Sections reads them: the global track's cue collection). */
    static int cueCount(bMt p) {
        try {
            if (p instanceof CmH doc) {
                int n = 0;
                for (Object e : doc.jPe().juy().beI()) if (e instanceof bitwig.obf.Jvy) n++;
                return n;
            }
        } catch (Throwable t) {
            log("cue markers not counted", t);
        }
        return 0;
    }

    /**
     * The name for one file. With [Version], the first vN whose file doesn't exist yet in the folder
     * for any ticked format.
     */
    static String nameFor(String p, cKJ dialog, YCD track, int index, int total, File folder) {
        return nameFor(p, values(dialog, track, index, total), dialog, folder);
    }

    /** As above, with the tags' values given (the Save dialog's, kept for the folder finally chosen). */
    static String nameFor(String p, Map<String, String> v, cKJ dialog, File folder) {
        v = new HashMap<>(v);
        String name = NamePattern.render(p, v, FilenamePatterns::clean);
        if (!NamePattern.uses(p, "File Version #") || folder == null) return name;
        List<String> exts = extensions(dialog);
        String[] files = folder.list();
        if (files == null || files.length == 0) {
            v.put("File Version #", "v1");
            return NamePattern.render(p, v, FilenamePatterns::clean);
        }
        boolean cueAppends = !NamePattern.uses(p, "Cue Name") && !NamePattern.uses(p, "Cue #")
            && (v.containsKey("Cue Name") || cueSectionsOn()); // Cue Sections adds " - <cue>" itself
        for (int n = 1; n < 1000; n++) {
            v.put("File Version #", "v" + n);
            name = NamePattern.render(p, v, FilenamePatterns::clean);
            java.util.regex.Pattern taken = NamePattern.takenPattern(name, exts, cueAppends);
            boolean used = false;
            for (String f : files) if (taken.matcher(f).matches()) { used = true; break; }
            if (!used) return name;
        }
        return name;
    }

    /** ".wav", ".flac"… for the ticked formats, as Bitwig adds them. */
    static List<String> extensions(cKJ dialog) {
        List<String> out = new java.util.ArrayList<>();
        try {
            for (Object f : dialog.UnB().byf()) if (f instanceof bitwig.obf.Vwk w) out.add("." + w.MgQ());
        } catch (Throwable t) {
            log("formats not read", t);
        }
        return out;
    }

    /** The From / To range's length in seconds, through the tempo map (the fields hold beats). */
    static String length(cKJ dialog) {
        try {
            double from = dialog.wGt.raV(), to = dialog.Heb.raV();
            if (dialog.fBD() != null) {
                bitwig.obf.eg tempo = tempo(dialog.fBD());
                return NamePattern.length(tempo.beI(to) - tempo.beI(from));
            }
        } catch (Throwable t) {
            log("length not read", t);
        }
        return "";
    }




    /** Export: Cue Sections 0.11.0+ is installed (it announces the placeholders it fills). */
    static boolean cueSectionsInstalled() {
        try {
            return System.getProperties().get("io.github.badwor7h.export-cue-sections.cue-tokens") != null;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Export Stems with Bus FX is installed (it announces the [Stem Version] placeholder it fills). */
    /** The mod behind this property lists this placeholder as one it fills (comma-separated). */
    static boolean understands(String property, String token) {
        try {
            Object v = System.getProperties().get(property);
            if (v == null) return false;
            for (String t : String.valueOf(v).split(",")) if (t.trim().equals(token)) return true;
        } catch (Throwable ignored) { }
        return false;
    }

    static boolean stemFxInstalled() {
        try {
            return System.getProperties().get("io.github.badwor7h.export-stem-fx.fx-token") != null;
        } catch (Throwable t) {
            return false;
        }
    }

    /** The first icon of Export Stems with Bus FX on in the open project ("Group FX"), or null (its bridge). */
    static String stemFxOn() {
        try {
            if (System.getProperties().get("io.github.badwor7h.export-stem-fx.active") instanceof java.util.function.Supplier<?> s
                && s.get() instanceof String kind) return kind;
        } catch (Throwable t) {
            log("Bus FX state not read", t);
        }
        return null;
    }

    /** Cue Sections' state in the open Export window (its bridge), or null. */
    @SuppressWarnings("unchecked")
    static Map<String, String> cueState() {
        try {
            Object g = System.getProperties().get("io.github.badwor7h.export-cue-sections.state.get");
            if (g instanceof java.util.function.Supplier<?> s) return (Map<String, String>) s.get();
        } catch (Throwable t) {
            log("Cue Sections state not read", t);
        }
        return null;
    }

    /** Installed, and its Cue Sections button is on in this Export window. */
    private static cKJ cueDialog;
    private static boolean cueDialogActive;

    /**
     * Cue Sections is on and the project has cues. Remembered per Export dialog: while the files are
     * being named the dialog may no longer reach its project or Cue Sections' state (a 1.1.0 test's
     * log: "time signature not read" and the cue placeholder gone at that moment).
     */
    static synchronized boolean cuesActive(cKJ dialog) {
        try {
            Map<String, String> state = cueSectionsInstalled() ? cueState() : null;
            if (dialog.fBD() != null && state != null) { // readable: the live answer, remembered
                boolean now = "true".equalsIgnoreCase(state.get("enabled")) && cueCount(dialog.fBD()) > 0;
                cueDialog = dialog;
                cueDialogActive = now;
                return now;
            }
            if (!cueSectionsInstalled()) return false;
        } catch (Throwable ignored) { }
        return dialog == cueDialog && cueDialogActive; // not readable now: as last seen for this dialog
    }

    static boolean cueSectionsOn() {
        if (!cueSectionsInstalled()) return false;
        Map<String, String> m = cueState();
        return m != null && "true".equalsIgnoreCase(m.get("enabled"));
    }

    /** For the example: the first ticked cue's name in place of the placeholders. */
    static String showCues(String name) {
        String kind = stemFxOn(); // the example shows a version, with the kind that's on
        name = java.util.regex.Pattern.compile("__fx\\{([^|}]*)\\|([^}]*)\\}__").matcher(name)
            .replaceAll(m -> java.util.regex.Matcher.quoteReplacement(kind == null ? "" : m.group(1) + kind + m.group(2)));
        if (name.contains(NamePattern.FX_TAG_TOKEN)) {
            name = kind == null ? NamePattern.dropStemVersion(name) : name.replace(NamePattern.FX_TAG_TOKEN, kind);
        }
        if (name.indexOf(NamePattern.CUE_TOKEN) < 0 && name.indexOf(NamePattern.CUE_NO_TOKEN) < 0
            && name.indexOf(NamePattern.CUE_TAG_TOKEN) < 0 && name.indexOf(NamePattern.CUE_NO_TAG_TOKEN) < 0) return name;
        String cue = "Cue";
        Map<String, String> m = cueState();
        if (m != null) {
            for (Map.Entry<String, String> e : m.entrySet()) {
                if (e.getKey().startsWith("tick:") && "true".equalsIgnoreCase(e.getValue())) { cue = e.getKey().substring(5); break; }
            }
        }
        return name.replace(NamePattern.CUE_NO_TOKEN, "01").replace(NamePattern.CUE_TOKEN, cue)
            .replace(NamePattern.CUE_NO_TAG_TOKEN, "01").replace(NamePattern.CUE_TAG_TOKEN, cue);
    }

    /** As Bitwig names a project in its own default export name: its name, else its title, else "Project". */
    private static String nameFolder;
    private static long nameAt;
    private static String nameCache;

    /**
     * The project's name as its .bwproject file is called (0.11.3). Bitwig's own name (Fhl(), what its
     * master export uses) turned out to be the project folder's name. The file: the *.bwproject in the
     * project folder (CmH.PJ3() → qAF, .beI() → folder); with several, the one saved last. An unsaved
     * project has none: Bitwig's name then.
     */
    static String projectName(bMt p) {
        if (p == null) return "";
        String n = "";
        try { n = p.Fhl(); } catch (Throwable ignored) { }
        if (n == null || n.isEmpty()) try { n = p.odI(); } catch (Throwable ignored) { }
        String file = null;
        try {
            if (p instanceof CmH doc && doc.PJ3() != null) {
                java.io.File folder = doc.PJ3().beI();
                String key = folder == null ? null : folder.getAbsolutePath();
                long now = System.currentTimeMillis();
                synchronized (FilenamePatterns.class) {
                    if (key != null && key.equals(nameFolder) && now - nameAt < 2000) {
                        file = nameCache;
                    } else if (folder != null) {
                        java.io.File[] all = folder.listFiles((d, f) -> f.toLowerCase(java.util.Locale.ROOT).endsWith(".bwproject"));
                        java.io.File best = null;
                        if (all != null) for (java.io.File f : all) if (best == null || f.lastModified() > best.lastModified()) best = f;
                        file = best == null ? null : best.getName().substring(0, best.getName().length() - ".bwproject".length());
                        nameFolder = key; nameAt = now; nameCache = file;
                    }
                }
            }
        } catch (Throwable t) {
            log("project file not read", t);
        }
        if (file != null && !file.isBlank()) return file;
        return n == null || n.isEmpty() ? "Project" : n;
    }

    /**
     * The project's tempo map, made as Bitwig's arranger makes it (cR over the project). The
     * arranger's own (CmH.qtY().DYQ().lY_()) threw while Export Audio was open (0.1.0's log).
     */
    static bitwig.obf.eg tempo(bMt p) {
        return new bitwig.obf.cR(p);
    }

    /**
     * The tempo over the export range, from the tempo map: "128 BPM", or its lowest and highest in the
     * order they come ("120-128 BPM" speeding up, "140-107 BPM" slowing down)
     * (sampled every 16th note, at most 20,000 points).
     */
    static String bpm(cKJ dialog) {
        try {
            bMt p = dialog.fBD();
            if (p == null) return "";
            bitwig.obf.eg tempo = tempo(p);
            double from = 0, to = 0;
            try { from = dialog.wGt.raV(); to = dialog.Heb.raV(); } catch (Throwable ignored) { }
            double step = Math.max(0.25, (to - from) / 20000.0), d = 1.0 / 64;
            double lo = Double.MAX_VALUE, hi = 0, loAt = 0, hiAt = 0;
            int n = 0;
            for (double b = from; b <= to || n == 0; b += step, n++) { // a range of length 0: the tempo at From
                double spb = (tempo.beI(b + d) - tempo.beI(b)) / d; // seconds per beat here
                if (spb <= 0) continue;
                double bpm = Math.round(60.0 / spb * 10) / 10.0; // 0.1 BPM: the finite step gave 139.99 for 140 (0.4.0)
                if (bpm < lo) { lo = bpm; loAt = b; }
                if (bpm > hi) { hi = bpm; hiAt = b; }
                if (b > to) break;
            }
            if (hi <= 0) return "";
            String a = NamePattern.bpm(lo), z = NamePattern.bpm(hi);
            // In the order the tempo reaches them: a slowdown reads "140-107 BPM"
            return (a.equals(z) ? a : hiAt < loAt ? z + "-" + a : a + "-" + z) + " BPM";
        } catch (Throwable t) {
            log("tempo not read", t);
            return "";
        }
    }

    static volatile boolean logSigOnce = true;



    /** Bitwig's own file-name cleaner, then ours for anything it leaves that a file name can't hold. */
    static String clean(String s) {
        String out = s;
        try { out = com.bitwig.base.io.CUe.iMb(s); } catch (Throwable ignored) { }
        return NamePattern.basicClean(out);
    }

    static String safe(java.util.function.Supplier<String> s) {
        try {
            String v = s.get();
            return v == null ? "" : v;
        } catch (Throwable t) {
            return "";
        }
    }

    // ---------- shared ----------

    static final class Ui {
        static void later(Runnable r) {
            bitwig.obf.drf.EO().asyncExec(() -> {
                try { r.run(); } catch (Throwable t) { log("UI task failed", t); }
            });
        }
    }

    static void toast(String text) {
        log("notify: " + text);
        try {
            bml.notifications.Notifications.toast(text);
        } catch (Throwable t) {
            log("notification failed", t);
        }
    }

    /** The topmost widget above w: popups anchor there (anchoring to the button failed 1 time in 5). */
    static dwF root(dwF w) {
        for (int guard = 0; w != null && guard < 200; guard++) {
            dwF up;
            try {
                up = w.oRH();
            } catch (Throwable t) {
                break;
            }
            if (up == null) break;
            w = up;
        }
        return w;
    }
}
