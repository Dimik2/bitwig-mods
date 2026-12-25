package io.github.badwor7h.exportsections;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Pure logic, no Bitwig types: section ranges and file names. */
final class Sections {
    private Sections() {
    }

    /** A planned pass: which cue, its range in beats, and the files for each exported track. */
    record Pass(String name, double from, double to, String[] paths) {
    }

    /** A cue name made safe for a file name: no path separators or characters macOS/Windows refuse. */
    static String safe(String name) {
        String s = name == null ? "" : name.trim();
        s = s.replaceAll("[/\\\\:*?\"<>|\\p{Cntrl}]", "_");
        while (s.startsWith(".")) s = s.substring(1);
        return s.isEmpty() ? "Section" : s;
    }

    /** Unique names in timeline order: a repeated name gets " 2", " 3" ... */
    static List<String> uniqueNames(List<String> names) {
        List<String> out = new ArrayList<>();
        for (String n : names) {
            String base = safe(n);
            String candidate = base;
            int k = 2;
            while (containsIgnoreCase(out, candidate)) candidate = base + " " + k++;
            out.add(candidate);
        }
        return out;
    }

    private static boolean containsIgnoreCase(List<String> list, String s) {
        for (String x : list) if (x.equalsIgnoreCase(s)) return true;
        return false;
    }

    private static final String[] EXTENSIONS = {".wav", ".aif", ".aiff", ".flac", ".mp3", ".ogg", ".opus"};

    /**
     * Placeholders Export: Filename Patterns writes for its [Cue] and [Cue #] tags. When the file name
     * holds one, the cue's name (number) goes there instead of " - <cue>" at the end.
     */
    static final String CUE_TOKEN = "__cue__", CUE_NO_TOKEN = "__cueno__";
    /** 0.11.5: the same placeholders written as Filename Patterns' tags, so the Save dialog reads like the pattern. */
    static final String CUE_TAG = "[Cue Name]", CUE_NO_TAG = "[Cue #]";

    /** As withSection(path, section), with the cue's number for [Cue #]. */
    static String withSection(String path, String section, String number) {
        if (path == null) return null;
        int slash = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
        String dir = path.substring(0, slash + 1), file = path.substring(slash + 1);
        if (file.contains(CUE_TOKEN) || file.contains(CUE_NO_TOKEN) || file.contains(CUE_TAG) || file.contains(CUE_NO_TAG)) {
            String no = number == null ? "" : number;
            return dir + file.replace(CUE_NO_TOKEN, no).replace(CUE_TOKEN, section).replace(CUE_NO_TAG, no).replace(CUE_TAG, section);
        }
        return withSection(path, section);
    }

    static String[] withSection(String[] paths, String section, String number) {
        String[] out = new String[paths.length];
        for (int i = 0; i < paths.length; i++) out[i] = withSection(paths[i], section, number);
        return out;
    }

    /** "<dir>/<file> - <cue>[.ext]": the cue's name goes before a known extension, or at the end. */
    static String withSection(String path, String section) {
        if (path == null) return null;
        int slash = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
        String lower = path.toLowerCase(Locale.ROOT);
        for (String ext : EXTENSIONS) {
            if (lower.endsWith(ext) && path.length() - ext.length() > slash + 1) {
                return path.substring(0, path.length() - ext.length()) + " - " + section + path.substring(path.length() - ext.length());
            }
        }
        return path + " - " + section;
    }

    static String[] withSection(String[] paths, String section) {
        String[] out = new String[paths.length];
        for (int i = 0; i < paths.length; i++) out[i] = withSection(paths[i], section);
        return out;
    }

    /** The project's time signature at a position (in quarter-note beats). */
    interface Meter {
        int numerator(double position);

        int denominator(double position);

        Meter FOUR_FOUR = new Meter() {
            public int numerator(double p) { return 4; }
            public int denominator(double p) { return 4; }
        };
    }

    /** A bar's length in quarter-note beats at a position. */
    static double barLength(Meter m, double position) {
        int num = Math.max(1, m.numerator(position));
        int den = Math.max(1, m.denominator(position));
        return num * 4.0 / den;
    }

    /** A beat's length (the signature's beat: a quarter in x/4, an eighth in x/8) in quarter-note beats. */
    static double beatLength(Meter m, double position) {
        return 4.0 / Math.max(1, m.denominator(position));
    }

    private static final double EPS = 1.0e-7;

    /**
     * A length starting at `start` as {bars, beats, sixteenths, hundredths of a sixteenth}, counted
     * from 0 as Bitwig's lengths are, following the project's time signature (and its changes) from
     * the start. Rounded to the nearest hundredth of a sixteenth.
     */
    static int[] splitBars(double start, double length, Meter m) {
        double end = start + Math.round(Math.max(0, length) * 400.0) / 400.0;
        double pos = start;
        int bars = 0;
        for (int guard = 0; guard < 100000; guard++) {
            double bar = barLength(m, pos);
            if (pos + bar <= end + EPS) {
                pos += bar;
                bars++;
            } else {
                break;
            }
        }
        double beat = beatLength(m, pos);
        double rest = end - pos;
        int beats = (int) Math.floor((rest + EPS) / beat);
        rest -= beats * beat;
        long ticks = Math.max(0, Math.round(rest * 400.0));
        return new int[] {bars, beats, (int) (ticks / 100), (int) (ticks % 100)};
    }

    /** The length in quarter-note beats of bars.beats.sixteenths.hundredths starting at `start`. */
    static double barsLength(double start, double bars, double beats, double sixteenths, double hundredths, Meter m) {
        double pos = start;
        int whole = (int) Math.floor(Math.max(0, bars));
        for (int i = 0; i < whole && i < 100000; i++) pos += barLength(m, pos);
        pos += (bars - whole) * barLength(m, pos);
        pos += beats * beatLength(m, pos) + sixteenths / 4.0 + hundredths / 400.0;
        return pos - start;
    }

    /** "3.2.1.00": 3 bars, 2 beats, 1 sixteenth, 0 hundredths. */
    static String barsText(double start, double length, Meter m) {
        int[] p = splitBars(start, length, m);
        return p[0] + "." + p[1] + "." + p[2] + "." + String.format(java.util.Locale.ROOT, "%02d", p[3]);
    }

    /** "3.2.1.50", "3.2.1", "3.2", "3" (bars), with "." "," ":" or spaces between; the length, or the fallback. */
    static double parseBars(String text, double start, Meter m, double fallback) {
        return parseBars(text, start, m, fallback, 0);
    }

    /** As above; base 1 reads a position as Bitwig shows it (1.1.1.00 is the project start). */
    static double parseBars(String text, double start, Meter m, double fallback, int base) {
        try {
            String[] parts = text.trim().split("[.,:\\s\u2006]+");
            if (parts.length == 0 || parts[0].isEmpty()) return fallback;
            double bars = Math.max(0, Double.parseDouble(parts[0]) - base);
            double beats = parts.length > 1 ? Math.max(0, Double.parseDouble(parts[1]) - base) : 0;
            double six = parts.length > 2 ? Math.max(0, Double.parseDouble(parts[2]) - base) : 0;
            double hundredths = parts.length > 3 ? Double.parseDouble(parts[3]) : 0;
            double v = barsLength(start, bars, beats, six, hundredths, m);
            return Double.isFinite(v) ? v : fallback;
        } catch (Throwable t) {
            return fallback;
        }
    }

    /** Seconds as {whole, tenths, hundredths, thousandths}, rounded to the millisecond. */
    static int[] splitSeconds(double seconds) {
        long ms = Math.round(Math.max(0, seconds) * 1000.0);
        return new int[] {(int) (ms / 1000), (int) (ms / 100 % 10), (int) (ms / 10 % 10), (int) (ms % 10)};
    }
}
