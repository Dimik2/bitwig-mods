package io.github.badwor7h.exportstemfx;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * File names. Export: Filename Patterns writes the [Stem Version] tag as a placeholder, "__fx{<before>|<after>}__", where
 * before / after are the separators the tag owns (so "Bass - [Stem Version]" is "Bass__fx{ - |}__"). The regular files
 * get the placeholder removed; the FX versions get "<before><Group FX><after>" in its place. Without the tag a
 * version is named "<file> (Group FX)".
 */
final class FxNames {
    static final String PROPERTY = "io.github.badwor7h.export-stem-fx.fx-token";
    /** A Supplier<String>: the first FX icon on in the open project ("Group FX"), or null. */
    static final String ACTIVE = "io.github.badwor7h.export-stem-fx.active";
    static final String TOKEN = "__fx__";
    /**
     * 1.0.1: Filename Patterns (1.1.0+) writes the tag as itself, "[Stem Version]", once it sees it listed in
     * PROPERTY. The regular file drops it with the separators it owns (dropTag, the same rule as Filename
     * Patterns' empty tags); a version puts its name in the tag's place and keeps them.
     */
    static final String TAG = "[Stem Version]";
    private static final Pattern PLACEHOLDER = Pattern.compile("__fx(?:\\{([^|}]*)\\|([^}]*)\\})?__");
    private static final String[] EXTENSIONS = {".wav", ".flac", ".opus", ".ogg", ".mp3", ".aiff", ".aif"};

    /** Regular path (placeholder removed) -> the path as it came, with the placeholder. */
    private static final Map<String, String> ORIGINAL = new ConcurrentHashMap<>();

    private FxNames() {
    }

    static boolean has(String path) {
        return path != null && (PLACEHOLDER.matcher(path).find() || path.contains(TAG));
    }

    /** The regular file's path: the placeholder removed (and remembered, for the FX versions). */
    static String regular(String path) {
        if (!has(path)) return path;
        String r = PLACEHOLDER.matcher(path).replaceAll("");
        if (r.contains(TAG)) r = dropTagInName(r);
        ORIGINAL.put(r, path);
        if (ORIGINAL.size() > 2000) ORIGINAL.clear();
        return r;
    }

    static String original(String regularPath) {
        return regularPath == null ? null : ORIGINAL.get(regularPath);
    }

    /** An FX version's path: in the placeholder's place, or " (<what>)" before the extension. */
    static String version(String original, String regularPath, String what) {
        if (original != null && original.contains(TAG)) {
            return PLACEHOLDER.matcher(original.replace(TAG, what)).replaceAll("");
        }
        if (original != null) {
            Matcher m = PLACEHOLDER.matcher(original);
            if (m.find()) {
                String before = m.group(1) == null ? "" : m.group(1);
                String after = m.group(2) == null ? "" : m.group(2);
                String filled = original.substring(0, m.start()) + before + what + after + original.substring(m.end());
                return PLACEHOLDER.matcher(filled).replaceAll("");
            }
        }
        return suffix(regularPath, what);
    }

    /** dropTag on the file's own name (not its folder, not its extension). */
    private static String dropTagInName(String path) {
        int slash = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
        String dir = path.substring(0, slash + 1), file = path.substring(slash + 1), ext = "";
        String lower = file.toLowerCase(Locale.ROOT);
        for (String e : EXTENSIONS) if (lower.endsWith(e)) { ext = file.substring(file.length() - e.length()); file = file.substring(0, file.length() - e.length()); break; }
        return dir + dropTag(file) + ext;
    }

    /**
     * The name with "[Stem Version]" and the separators it owns removed: both sides when it sits in
     * brackets ("Bass ([Stem Version])" → "Bass"), else the run before it when a word comes before, else
     * the run after it. A copy of Filename Patterns' NamePattern.dropStemVersion: keep the two the same.
     */
    static String dropTag(String name) {
        int at = name.indexOf(TAG);
        while (at >= 0) {
            int end = at + TAG.length();
            int b = at, a = end;
            while (b > 0 && sep(name.charAt(b - 1))) b--;
            while (a < name.length() && sep(name.charAt(a))) a++;
            String before = name.substring(b, at), after = name.substring(end, a);
            boolean wordBefore = false;
            for (int k = b - 1; k >= 0 && name.charAt(k) != '/'; k--) if (!sep(name.charAt(k))) { wordBefore = true; break; }
            if (!before.isEmpty() && !after.isEmpty() && pair(before, after)) {
                // only the brackets go, with the space before the opening one: "Bass ([x]) - Verse" → "Bass - Verse"
                int open = b + before.stripTrailing().length() - 1, close = end + (after.length() - after.stripLeading().length());
                int from = open;
                while (from > b && Character.isWhitespace(name.charAt(from - 1))) from--;
                name = name.substring(0, from) + name.substring(close + 1);
            }
            else if (wordBefore && !before.isEmpty()) name = name.substring(0, b) + name.substring(end);
            else name = name.substring(0, at) + name.substring(a);
            at = name.indexOf(TAG);
        }
        return name;
    }

    private static boolean sep(char c) {
        return !Character.isLetterOrDigit(c) && c != '/' && c != '[' && c != ']';
    }

    private static boolean pair(String before, String after) {
        String b = before.stripTrailing(), a = after.stripLeading();
        return !b.isEmpty() && !a.isEmpty() && "([{".indexOf(b.charAt(b.length() - 1)) >= 0
            && a.charAt(0) == ")]}".charAt("([{".indexOf(b.charAt(b.length() - 1)));
    }

    static String suffix(String path, String what) {
        int slash = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
        String lower = path.toLowerCase(Locale.ROOT);
        for (String ext : EXTENSIONS) {
            if (lower.endsWith(ext) && path.length() - ext.length() > slash + 1) {
                return path.substring(0, path.length() - ext.length()) + " (" + what + ")" + path.substring(path.length() - ext.length());
            }
        }
        return path + " (" + what + ")";
    }

    static String baseName(String path) {
        int slash = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
        String n = path.substring(slash + 1);
        String lower = n.toLowerCase(Locale.ROOT);
        for (String ext : EXTENSIONS) if (lower.endsWith(ext)) return n.substring(0, n.length() - ext.length());
        return n;
    }

    public static void main(String[] a) {
        String o = "/x/Bass__fx{ - |}__ - Verse.wav";
        String r = regular(o);
        check(r, "/x/Bass - Verse.wav");
        check(version(original(r), r, "Group FX"), "/x/Bass - Group FX - Verse.wav");
        check(version(null, "/x/Bass.wav", "Dry"), "/x/Bass (Dry).wav");
        check(regular("/x/__fx{| }__Bass.wav"), "/x/Bass.wav");
        check(version(original("/x/Bass.wav"), "/x/Bass.wav", "Dry"), "/x/Dry Bass.wav");
        check(regular("/x/Bass __fx__.wav"), "/x/Bass .wav");
        String t = "/x/Bass ([Stem Version]) - Verse.wav";
        String tr = regular(t);
        check(tr, "/x/Bass - Verse.wav");
        check(version(original(tr), tr, "Group FX"), "/x/Bass (Group FX) - Verse.wav");
        check(regular("/x/[Stem Version] Bass.wav"), "/x/Bass.wav");
        check(regular("/x/[Cue Name]_[Stem Version]_v1.wav"), "/x/[Cue Name]_v1.wav");
        check(regular("/x/Bass_[Stem Version].wav"), "/x/Bass.wav");
        System.out.println("ok");
    }

    private static void check(String got, String want) {
        if (!got.equals(want)) throw new AssertionError(got + " != " + want);
    }
}
