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
    private static final Pattern PLACEHOLDER = Pattern.compile("__fx(?:\\{([^|}]*)\\|([^}]*)\\})?__");
    private static final String[] EXTENSIONS = {".wav", ".flac", ".opus", ".ogg", ".mp3", ".aiff", ".aif"};

    /** Regular path (placeholder removed) -> the path as it came, with the placeholder. */
    private static final Map<String, String> ORIGINAL = new ConcurrentHashMap<>();

    private FxNames() {
    }

    static boolean has(String path) {
        return path != null && PLACEHOLDER.matcher(path).find();
    }

    /** The regular file's path: the placeholder removed (and remembered, for the FX versions). */
    static String regular(String path) {
        if (!has(path)) return path;
        String r = PLACEHOLDER.matcher(path).replaceAll("");
        ORIGINAL.put(r, path);
        if (ORIGINAL.size() > 2000) ORIGINAL.clear();
        return r;
    }

    static String original(String regularPath) {
        return regularPath == null ? null : ORIGINAL.get(regularPath);
    }

    /** An FX version's path: in the placeholder's place, or " (<what>)" before the extension. */
    static String version(String original, String regularPath, String what) {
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
        System.out.println("ok");
    }

    private static void check(String got, String want) {
        if (!got.equals(want)) throw new AssertionError(got + " != " + want);
    }
}
