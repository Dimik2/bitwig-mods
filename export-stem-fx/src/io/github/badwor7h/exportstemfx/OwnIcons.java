package io.github.badwor7h.exportstemfx;

import java.util.HashMap;
import java.util.Map;

/** The mod's own icon files (in its icons folder), loaded by Framework: Panels, which already serves mods' SVGs to Bitwig. */
final class OwnIcons {
    private static final Map<String, String> NAMES = new HashMap<>();

    private OwnIcons() {
    }

    /** The icon name Bitwig loads for one of this mod's icon resources, or Bitwig's own icon if that can't be used. */
    static synchronized String name(String resource, String fallback) {
        String n = NAMES.get(resource);
        if (n != null) return n;
        try {
            n = bml.panels.Views.icon("export-stem-fx", resource);
        } catch (Throwable t) {
            ExportStemFx.log("own icon " + resource + " unavailable", t);
        }
        if (n == null) n = fallback;
        else ExportStemFx.log("own icon " + resource + " -> " + n);
        NAMES.put(resource, n);
        return n;
    }
}
