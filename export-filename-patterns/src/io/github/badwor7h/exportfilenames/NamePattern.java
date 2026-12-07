package io.github.badwor7h.exportfilenames;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A file-name pattern: literal text with [Tag]s in it, e.g. "[Project] - [Track]". Pure logic (no
 * Bitwig classes), tested in the container.
 *
 * <p>When a tag has no value (a track that isn't in a group has no [Group]), the separator next to it
 * goes too, so "[Group] - [Track]" gives "Kick", not " - Kick".
 */
final class NamePattern {
    /**
     * Ready-made date and time formats (0.5–0.7), no longer offered in the popup but still read in
     * saved patterns. The standard pattern syntax (Java's DateTimeFormatter, as
     * ICU): yyyy / yy year, MM month, dd day, HH hours, mm minutes, ss seconds. One line per separator,
     * with the same order of columns on every line: year first, day first, month first, short year
     * first, short year with day first, then the times.
     */
    static final String[][] FORMAT_LINES = {
        {"Dashes", "yyyy-MM-dd", "dd-MM-yyyy", "MM-dd-yyyy", "yy-MM-dd", "dd-MM-yy", "HH-mm", "HH-mm-ss"},
        {"Dots", "yyyy.MM.dd", "dd.MM.yyyy", "MM.dd.yyyy", "yy.MM.dd", "dd.MM.yy", "HH.mm", "HH.mm.ss"},
        {"Underscores", "yyyy_MM_dd", "dd_MM_yyyy", "MM_dd_yyyy", "yy_MM_dd", "dd_MM_yy", "HH_mm", "HH_mm_ss"},
        {"None", "yyyyMMdd", "ddMMyyyy", "MMddyyyy", "yyMMdd", "ddMMyy", "HHmm", "HHmmss"},
    };

    /** Every tag with what it gives (the popup adds the value it has now to each tooltip). */
    /** The tag Export Stems with Bus FX fills. */
    static final String FX_TAG = "Stem Version";
    static final Map<String, String> TAGS = new LinkedHashMap<>();
    static {
        // Project
        TAGS.put("Project Name", "The project's name.");
        TAGS.put("BPM", "The tempo over the export range, with \"BPM\": 128 BPM, or 120-128 BPM when it changes.");
        TAGS.put("Key", "The project's key over the export range, short; start and end key when it changes.");
        TAGS.put("Camelot", "The key on the Camelot wheel DJs use. Modes read as their relative major (B) or minor (A).");
        TAGS.put("Time Signature", "The time signature at the start of the export range: 4-4 (a file name can't hold \"/\").");
        TAGS.put("Length (s)", "How long the export is: its From \u2013 To range, the same for every file of one export. 32s, 3m05s.");
        TAGS.put("Length (Bars)", "The export range in bars, at its starting time signature.");
        TAGS.put("Total Tracks #", "How many tracks the project has (groups included, the master not).");
        // Project info: Bitwig's own project metadata
        TAGS.put("Artist", "The Artist in the project's info.");
        TAGS.put("Title", "The Title in the project's info.");
        TAGS.put("Album", "The Album in the project's info.");
        TAGS.put("Genre", "The Genre in the project's info.");
        TAGS.put("Producer", "The Producer in the project's info.");
        TAGS.put("Writer", "The Writer in the project's info.");
        // Track
        TAGS.put("Track Name", "The exported track's name.");
        TAGS.put("Track #", "The track's number in its group: 01, 02\u2026");
        TAGS.put("Track Position", "The track's place in the whole track list, top to bottom: 01, 02\u2026 The same in every export.");
        TAGS.put("Track Type", "The track's kind: Audio, Instrument, Hybrid, Group, FX or Master.");
        TAGS.put("Comment", "The track's comment, as written in its Inspector.");
        TAGS.put("Group Name", "The name of the group the track is in. Empty outside a group.");
        TAGS.put("Group Path", "The names of every group above the track, outermost first: Drums - Kicks. Empty outside a group.");
        TAGS.put("Top Group Name", "The name of the outermost group above the track. Empty outside a group.");
        // Export
        TAGS.put("File #", "The file's number in this export (01, 02\u2026), in the order of the tracks list.");
        TAGS.put("Exported Tracks #", "How many tracks this export has.");
        TAGS.put("File Version #", "v1, or v2, v3\u2026 when a file with the name already exists in the folder: nothing is overwritten.");
        TAGS.put("Sample Rate", "The export's sample rate: 44.1 kHz or 48 kHz. Empty when it's set to the project's rate.");
        TAGS.put("Bit Depth", "The WAV bit depth: 16-bit, 24-bit or 32-bit.");
        // Date & Time: when the export starts
        TAGS.put("Year", "The year.");
        TAGS.put("Month", "The month's number.");
        TAGS.put("Month Name", "The month's name.");
        TAGS.put("Day", "The day of the month.");
        TAGS.put("Weekday", "The day of the week.");
        TAGS.put("Hour", "The hour (24-hour clock).");
        TAGS.put("Minute", "The minute.");
        TAGS.put("Second", "The second.");
        for (String[] line : FORMAT_LINES) {
            for (int i = 1; i < line.length; i++) {
                String f = line[i];
                TAGS.put(f, f.startsWith("HH") ? "The time: HH hours, mm minutes, ss seconds." : "The date: yyyy year (yy: its last two digits), MM month, dd day.");
            }
        }
        // Cue Sections
        TAGS.put("Cue Name", "The cue section's name (Export: Cue Sections). With it in the pattern, the cue's name goes here instead of after the name. Obligatory when the mod is active: without [Cue Name] or [Cue #], it adds \" - <cue>\" at the end.");
        TAGS.put("Cue #", "The cue's number in the cue list (Export: Cue Sections). Obligatory when the mod is active: without [Cue Name] or [Cue #], it adds \" - <cue>\" at the end.");
        // Export Stems with Bus FX
        TAGS.put(FX_TAG, "The additional version of the track exported by Export Stems with Bus FX: Dry, Group FX, Return FX or Master FX. Without this tag, the version's name is added at the end, e.g.: Bass (Group FX).");
    }

    /** Names used by 0.1–0.2.3, still read in saved patterns and typed text. */
    static final Map<String, String> ALIASES = new LinkedHashMap<>();
    static {
        ALIASES.put("Project", "Project Name");
        ALIASES.put("Track", "Track Name");
        ALIASES.put("Group", "Group Name");
        ALIASES.put("Top Group", "Top Group Name");
        ALIASES.put("#", "File #");
        ALIASES.put("Version", "File Version #");
        ALIASES.put("File Version", "File Version #");
        ALIASES.put("Total", "Exported Tracks #");
        ALIASES.put("Exported Tracks", "Exported Tracks #");
        ALIASES.put("Total Tracks", "Total Tracks #");
        ALIASES.put("Length", "Length (s)");
        ALIASES.put("Bars", "Length (Bars)");
        ALIASES.put("Cue", "Cue Name");
        ALIASES.put("Date", "yyyy-MM-dd");
        ALIASES.put("Time", "HHmm");
        // 0.5–0.6.1 wrote formats in capitals ([DD.MM.YYYY]): tag names match without case, so they
        // read as today's [dd.MM.yyyy] with no alias
    }

    /** The popup's categories; Cue Sections shows only with Export: Cue Sections 0.11.0+ and cue markers. */
    static final String CUE_CATEGORY = "Cue Sections";
    /** Shows only while an icon of Export Stems with Bus FX is on. */
    static final String FX_CATEGORY = "Bus FX";
    static final String DATE_TIME = "Date & Time";
    /** In CATEGORIES: the next tags go on a new line of the same category. */
    static final String LINE = "\n";
    static final String[][] CATEGORIES = {
        {"Project", "Project Name", "BPM", "Key", "Camelot", "Time Signature", "Length (s)", "Length (Bars)", "Total Tracks #"},
        {"Project Info", "Artist", "Title", "Album", "Genre", "Producer", "Writer"},
        {"Track", "Track Name", "Track Type", "Comment", "Track #", "Track Position", "Group Name", "Group Path", "Top Group Name"},
        {"Export", "File #", "Exported Tracks #", "File Version #", "Sample Rate", "Bit Depth"},
        {DATE_TIME, "Year", "Month", "Month Name", "Day", "Weekday", "Hour", "Minute", "Second"},
        {CUE_CATEGORY, "Cue Name", "Cue #"},
        {FX_CATEGORY, FX_TAG},
    };

    /**
     * Each category's underline colour in the text field (RGB), so the eye groups the tags. Picked to
     * stay apart from each other and readable on the field's black.
     */
    static final Map<String, int[]> CATEGORY_RGB = new LinkedHashMap<>();
    static {
        // The tag text colours exactly as drawn (0.10.3: no lift in TagField any more).
        // Project: #33BAFF, the transport panel's blue; orange is Bitwig's accent.
        CATEGORY_RGB.put("Project", new int[] {0x33, 0xBA, 0xFF});    // #33BAFF
        CATEGORY_RGB.put("Project Info", new int[] {161, 139, 205}); // dusty violet
        CATEGORY_RGB.put("Track", new int[] {96, 181, 190});         // teal (hue ~186°)
        CATEGORY_RGB.put("Export", new int[] {150, 190, 102});       // yellow-green, hue ~93° (0.10.6: 124° sat too close to the teal)
        CATEGORY_RGB.put(DATE_TIME, new int[] {211, 186, 114});     // sand
        CATEGORY_RGB.put(CUE_CATEGORY, new int[] {208, 122, 139});  // dusty rose
        CATEGORY_RGB.put(FX_CATEGORY, new int[] {196, 146, 104});   // copper
    }

    /** A tag's category colour; the old ready-made date/time tags count as Date & Time. */
    static int[] rgb(String tag) {
        if (tag != null) {
            for (String[] cat : CATEGORIES) for (int i = 1; i < cat.length; i++) if (cat[i].equals(tag)) return CATEGORY_RGB.get(cat[0]);
        }
        return CATEGORY_RGB.get(DATE_TIME);
    }

    /** Tags that mean nothing for the master exported alone: the popup hides them in Master mode. */
    static final java.util.Set<String> TRACKS_ONLY = java.util.Set.of(
        "Track Name", "Track Type", "Comment", "Track #", "Track Position", "Group Name", "Group Path", "Top Group Name", "File #", "Exported Tracks #", FX_TAG);

    /** Placeholders Export: Cue Sections (0.11.0+) fills with the cue's name and number. */
    static final String CUE_TOKEN = "__cue__", CUE_NO_TOKEN = "__cueno__";
    /**
     * What Export Stems with Bus FX fills: the [Stem Version] tag's value. In the file name it becomes
     * "__fx{<before>|<after>}__", holding the separator the tag owns, so the regular file can drop both.
     */
    static final String FX_TOKEN = "__fx__";

    /** Bitwig's own naming, written as patterns: tracks get their name; the master alone gets the
     *  project's name, the date and the time ("My Song 2026-11-30 1452"). */
    static final String BITWIG_TRACKS = "[Track Name]";
    static final String BITWIG_MASTER = "[Project Name] [Year]-[Month]-[Day] [Hour][Minute]";
    /** The master default as 0.5–0.7 wrote it: the same name, read as Bitwig's default too. */
    /** What Export: Cue Sections adds to Bitwig's names (" - <cue>"), as tags: the defaults end with it while cues export. */
    static final String CUE_SUFFIX = " - [Cue Name]";
    /** The default's ending while an Export Stems with Bus FX icon is on: "Bass (Group FX)", as without the tag. */
    static final String FX_SUFFIX = " ([" + FX_TAG + "])";
    static final String BITWIG_MASTER_OLD = "[Project Name] [yyyy-MM-dd] [HHmm]";

    static final Pattern TAG = Pattern.compile("\\[([^\\[\\]\\n]{1,60})\\]");

    /** A regular expression matching only known tags (for tinting them in the text field). */
    static final Pattern KNOWN;
    static {
        StringBuilder sb = new StringBuilder("\\[(?:");
        boolean first = true;
        java.util.List<String> names = new java.util.ArrayList<>(TAGS.keySet());
        names.addAll(ALIASES.keySet());
        names.sort((x, y) -> y.length() - x.length()); // longest first: [Track #] before [Track]
        for (String t : names) {
            if (!first) sb.append('|');
            sb.append(Pattern.quote(t));
            first = false;
        }
        KNOWN = Pattern.compile(sb.append(")(?::[A-Za-z0-9_\\-]+)*\\]").toString(), Pattern.CASE_INSENSITIVE);
    }

    private NamePattern() {
    }

    /** The tag's name as written in TAGS (case ignored), or null when it isn't a known tag. */
    static String known(String name) {
        String n = name.trim();
        int colon = n.indexOf(':');
        if (colon > 0) n = n.substring(0, colon).trim(); // [Track Name:upper] is [Track Name]
        for (String t : TAGS.keySet()) if (t.equalsIgnoreCase(n)) return t;
        for (Map.Entry<String, String> e : ALIASES.entrySet()) if (e.getKey().equalsIgnoreCase(n)) return e.getValue();
        return null;
    }

    /** The pattern with every tag written by its current name ([Project] → [Project Name]). */
    static String normalize(String pattern) {
        if (pattern == null) return null;
        StringBuilder sb = new StringBuilder();
        for (Part p : parse(pattern)) sb.append(p.tag() ? "[" + p.text() + p.mods() + "]" : p.text());
        return sb.toString();
    }

    /** True when the pattern names files exactly as Bitwig does (so the mod leaves Bitwig alone). */
    static boolean isBitwigDefault(String pattern, String bitwig) {
        if (pattern == null || pattern.isBlank()) return true;
        String n = normalize(pattern.trim());
        if (n.endsWith(FX_SUFFIX)) n = n.substring(0, n.length() - FX_SUFFIX.length()).trim();
        if (n.endsWith(CUE_SUFFIX)) n = n.substring(0, n.length() - CUE_SUFFIX.length()).trim(); // Cue Sections adds the same
        return n.equalsIgnoreCase(bitwig) || bitwig.equals(BITWIG_MASTER) && n.equals(BITWIG_MASTER_OLD);
    }

    static boolean uses(String pattern, String tag) {
        for (Part p : parse(pattern)) if (p.tag() && p.text().equals(tag)) return true;
        return false;
    }

    /** 32.4 → "32s", 185 → "3m05s", 3725 → "1h02m05s". */
    static String length(double seconds) {
        if (!(seconds > 0)) return "0s";
        long s = Math.round(seconds);
        if (s < 60) return s + "s";
        if (s < 3600) return String.format(java.util.Locale.ROOT, "%dm%02ds", s / 60, s % 60);
        return String.format(java.util.Locale.ROOT, "%dh%02dm%02ds", s / 3600, (s % 3600) / 60, s % 60);
    }

    /** A piece of a pattern: literal text, or a tag. */
    record Part(String text, boolean tag, String mods) {
        Part(String text, boolean tag) { this(text, tag, ""); }
    }

    /**
     * Modifiers (power feature, 0.11.1): [Tag:mod:mod…]. upper, lower, title (Each Word Capital),
     * nospace (spaces removed), _ (spaces to underscores), - (spaces to hyphens), a number N (the first
     * N characters). Applied left to right after the value is cleaned. "" when any part is not one.
     */
    static String mods(String spec) {
        if (spec == null || spec.isEmpty()) return "";
        StringBuilder out = new StringBuilder();
        for (String m : spec.split(":")) {
            String k = m.trim().toLowerCase(java.util.Locale.ROOT);
            if (k.isEmpty()) continue;
            if (!(k.equals("upper") || k.equals("lower") || k.equals("title") || k.equals("nospace") || k.equals("_") || k.equals("-")
                || k.matches("\\d{1,3}"))) return null;
            out.append(':').append(k);
        }
        return out.toString();
    }

    static String applyMods(String v, String mods) {
        if (mods == null || mods.isEmpty() || v.isEmpty()) return v;
        for (String k : mods.substring(1).split(":")) {
            switch (k) {
                case "upper" -> v = v.toUpperCase(java.util.Locale.ROOT);
                case "lower" -> v = v.toLowerCase(java.util.Locale.ROOT);
                case "title" -> {
                    StringBuilder b = new StringBuilder(v.length());
                    boolean start = true;
                    for (char c : v.toCharArray()) {
                        b.append(start ? Character.toUpperCase(c) : Character.toLowerCase(c));
                        start = !Character.isLetterOrDigit(c);
                    }
                    v = b.toString();
                }
                case "nospace" -> v = v.replace(" ", "");
                case "_" -> v = v.replace(' ', '_');
                case "-" -> v = v.replace(' ', '-');
                default -> {
                    int n = Integer.parseInt(k);
                    if (n > 0 && v.length() > n) v = v.substring(0, n).trim();
                }
            }
        }
        return v;
    }

    static List<Part> parse(String pattern) {
        List<Part> parts = new ArrayList<>();
        if (pattern == null) return parts;
        Matcher m = TAG.matcher(pattern);
        int at = 0;
        while (m.find()) {
            String inner = m.group(1);
            int colon = inner.indexOf(':');
            String name = known(colon > 0 ? inner.substring(0, colon) : inner);
            String mods = colon > 0 ? mods(inner.substring(colon + 1)) : "";
            if (name == null || mods == null) continue; // unknown "[...]" or modifier stays literal text
            if (m.start() > at) parts.add(new Part(pattern.substring(at, m.start()), false));
            parts.add(new Part(name, true, mods));
            at = m.end();
        }
        if (at < pattern.length()) parts.add(new Part(pattern.substring(at), false));
        return parts;
    }

    /**
     * The file name for these tag values (no folder, no extension). Characters a file name can't hold
     * are replaced by {@code clean}. Returns "" when nothing is left.
     */
    static String render(String pattern, Map<String, String> values, java.util.function.UnaryOperator<String> clean) {
        List<Part> parts = parse(pattern);
        int n = parts.size();
        String[] out = new String[n];
        boolean[] empty = new boolean[n];
        for (int i = 0; i < n; i++) {
            Part p = parts.get(i);
            if (p.tag()) {
                String v = values.get(p.text());
                v = v == null ? "" : applyMods(clean.apply(v.replace('\n', ' ').trim()), p.mods());
                out[i] = v;
                empty[i] = v.isEmpty();
            } else {
                out[i] = p.text().replace('\n', ' ');
            }
        }
        // [Stem Version] (Export Stems with Bus FX): handled as an empty tag here; the separator it takes is kept in
        // its placeholder, so each version can put the separator back with its name
        int fx = -1;
        for (int i = 0; i < n; i++) {
            if (parts.get(i).tag() && FX_TAG.equals(parts.get(i).text()) && !out[i].isEmpty()) {
                if (fx < 0) fx = i;
                out[i] = "";
                empty[i] = true;
            }
        }
        String fxBefore = "", fxAfter = "";
        // An empty tag takes one separator with it: the one before it when something comes before,
        // else the one after it
        for (int i = 0; i < n; i++) {
            if (!parts.get(i).tag() || !empty[i]) continue;
            int before = i - 1, after = i + 1;
            // A tag in brackets takes both: "Bass ([Group Name])" is "Bass", not "Bass)"
            if (before >= 0 && after < n && !parts.get(before).tag() && !parts.get(after).tag()
                && !hasWord(out[before]) && !hasWord(out[after]) && pair(out[before], out[after])) {
                if (i == fx) { fxBefore = out[before]; fxAfter = out[after]; }
                out[before] = "";
                out[after] = "";
                continue;
            }
            boolean somethingBefore = false;
            for (int j = i - 1; j >= 0; j--) if (!out[j].isEmpty() && (parts.get(j).tag() || hasWord(out[j]))) { somethingBefore = true; break; }
            if (somethingBefore && before >= 0 && !parts.get(before).tag() && !hasWord(out[before])) {
                if (i == fx) fxBefore = out[before];
                out[before] = "";
            } else if (after < n && !parts.get(after).tag() && !hasWord(out[after])) {
                if (i == fx) fxAfter = out[after];
                out[after] = "";
            }
        }
        if (fx >= 0) out[fx] = "\uE002";
        StringBuilder sb = new StringBuilder();
        for (String s : out) sb.append(s);
        String name = clean.apply(sb.toString());
        // The cue placeholders ("__cue__") are filled later; their underscores must survive the trimming
        // of separators at either end below (0.9.9 showed "cue__" for a pattern starting with [Cue Name])
        name = name.replace(CUE_TOKEN, "\uE000").replace(CUE_NO_TOKEN, "\uE001");
        name = name.replaceAll("\\s{2,}", " ").trim();
        // No separators left dangling at either end
        name = name.replaceAll("^[\\s\\-_.,;:–—]+", "").replaceAll("[\\s\\-_,;:–—]+$", "");
        name = name.replace("\uE002", "__fx{" + fxBefore.replace("|", "").replace("}", "") + "|" + fxAfter.replace("}", "") + "}__");
        return name.replace("\uE000", CUE_TOKEN).replace("\uE001", CUE_NO_TOKEN);
    }

    private static boolean pair(String before, String after) {
        String b = before.stripTrailing(), a = after.stripLeading();
        return !b.isEmpty() && !a.isEmpty() && "([{".indexOf(b.charAt(b.length() - 1)) >= 0
            && a.charAt(0) == ")]}".charAt("([{".indexOf(b.charAt(b.length() - 1)));
    }

    private static boolean hasWord(String s) {
        for (int i = 0; i < s.length(); i++) if (Character.isLetterOrDigit(s.charAt(i))) return true;
        return false;
    }

    /** Characters macOS and Windows file names can't hold, as Bitwig itself replaces them: with "_". */
    static String basicClean(String s) {
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            b.append("/\\:*?\"<>|".indexOf(c) >= 0 || c < 32 ? '_' : c);
        }
        return b.toString();
    }

    /** A number padded to two digits, or to the width of {@code total}. */
    static String number(int n, int total) {
        int width = Math.max(2, String.valueOf(Math.max(total, n)).length());
        return String.format(java.util.Locale.ROOT, "%0" + width + "d", n);
    }

    /** 128.0 → "128", 92.5 → "92.5", 119.999 → "120". */
    static String bpm(double bpm) {
        double r = Math.round(bpm * 100) / 100.0;
        if (Math.abs(r - Math.rint(r)) < 0.005) return String.valueOf((long) Math.rint(r));
        String s = String.format(java.util.Locale.ROOT, "%.2f", r);
        return s.replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    static String sampleRate(int hz) {
        if (hz <= 0) return "";
        if (hz % 1000 == 0) return (hz / 1000) + " kHz";
        String s = String.format(java.util.Locale.ROOT, "%.1f", hz / 1000.0);
        return s.replaceAll("\\.0$", "") + " kHz";
    }

    /** A date or time in a ready-made format (DateTimeFormatter syntax: yyyy, yy, MM, dd, HH, mm, ss). */
    static String format(String f, java.time.LocalDateTime t) {
        try {
            return java.time.format.DateTimeFormatter.ofPattern(f, java.util.Locale.ROOT).format(t);
        } catch (Throwable e) {
            return "";
        }
    }

    static final String[] NOTES = {"C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B"};
    /** Camelot numbers by root pitch class (C = 0): major keys are "B", minor keys "A". */
    private static final int[] CAMELOT_MAJOR = {8, 3, 10, 5, 12, 7, 2, 9, 4, 11, 6, 1};
    private static final int[] CAMELOT_MINOR = {5, 12, 7, 2, 9, 4, 11, 6, 1, 8, 3, 10};

    /** "Gmaj": the root, then the scale's short name in lower case (Bitwig's short name: "Maj"). */
    static String keyName(int root, String shortScale) {
        if (root < 0) return "";
        String scale = shortScale == null ? "" : shortScale.replace(" ", "").toLowerCase(java.util.Locale.ROOT);
        return NOTES[root % 12] + scale;
    }

    /**
     * The Camelot code. Major and minor scales (pentatonic, triad, blues, harmonic, melodic, double
     * harmonic) read directly; modes by their relative major's notes, lettered A when minor-sounding
     * (Dorian, Phrygian, Locrian) and B when major-sounding (Lydian, Mixolydian). F# Dorian = E major's
     * notes = C# minor: 12A. "" for symmetric scales (whole tone, diminished).
     */
    static String camelot(int root, String longScale) {
        if (root < 0 || longScale == null) return "";
        String s = longScale.trim().toLowerCase(java.util.Locale.ROOT);
        int r = root % 12;
        // semitones from the root down to the relative major's tonic, and the letter
        int down; boolean minor;
        if (s.equals("major") || s.equals("ionian") || s.startsWith("major ") || s.equals("blues major")
            || s.equals("harmonic major") || s.equals("double harmonic major") || s.equals("dh major")) { down = 0; minor = false; }
        else if (s.equals("minor") || s.equals("natural minor") || s.equals("aeolian") || s.startsWith("minor ")
            || s.equals("blues minor") || s.equals("harmonic minor") || s.equals("jazz minor") || s.equals("melodic minor")
            || s.equals("double harmonic minor") || s.equals("dh minor")) { down = 9; minor = true; }
        else if (s.equals("dorian")) { down = 2; minor = true; }
        else if (s.equals("phrygian")) { down = 4; minor = true; }
        else if (s.equals("lydian")) { down = 5; minor = false; }
        else if (s.equals("mixolydian") || s.equals("overtone") || s.equals("overtone scale")) { down = 7; minor = false; }
        else if (s.equals("locrian") || s.equals("half-diminished") || s.equals("half diminished")) { down = 11; minor = true; }
        else return "";
        int major = ((r - down) % 12 + 12) % 12;
        return minor ? CAMELOT_MINOR[(major + 9) % 12] + "A" : CAMELOT_MAJOR[major] + "B";
    }

    /** Bitwig's track type id in words (Audio, Instrument, Hybrid, Group, FX…); unknown ids as given. */
    static String trackType(String id) {
        if (id == null) return "";
        String k = id.trim().toLowerCase(java.util.Locale.ROOT).replace("_track", "").replace("track", "").replace('_', ' ').trim();
        return switch (k) {
            case "audio" -> "Audio";
            case "instrument", "note", "midi" -> "Instrument";
            case "hybrid" -> "Hybrid";
            case "group" -> "Group";
            case "effect", "fx", "return" -> "FX";
            case "master" -> "Master";
            default -> k.isEmpty() ? "" : Character.toUpperCase(k.charAt(0)) + k.substring(1);
        };
    }

    /** Bitwig's bit-depth ids (int16, int24, float32) in words. */
    static String bitDepth(String id) {
        if (id == null) return "";
        return switch (id.toLowerCase(java.util.Locale.ROOT)) {
            case "int16" -> "16-bit";
            case "int24" -> "24-bit";
            case "float32" -> "32-bit";
            default -> id;
        };
    }
}
