package io.github.badwor7h.exportsnapshots;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The export snapshots of one project: one JSON file each, in {@code <project folder>/export-snapshots}. Pure Java. */
final class Store {
    static final String FOLDER = "export-snapshots";
    static final String EXT = ".json";

    final File dir;

    Store(File projectFolder) {
        this.dir = new File(projectFolder, FOLDER);
    }

    /** The names of the saved states, A to Z. */
    List<String> names() {
        List<String> out = new ArrayList<>();
        File[] files = dir.listFiles((d, n) -> n.toLowerCase().endsWith(EXT) && !n.startsWith("."));
        if (files == null) return out;
        for (File f : files) out.add(f.getName().substring(0, f.getName().length() - EXT.length()));
        out.sort(String.CASE_INSENSITIVE_ORDER);
        return out;
    }

    boolean exists(String name) {
        return file(name).isFile();
    }

    File file(String name) {
        return new File(dir, clean(name) + EXT);
    }

    @SuppressWarnings("unchecked")
    Map<String, Object> read(String name) throws IOException {
        String text = Files.readString(file(name).toPath(), StandardCharsets.UTF_8);
        Object v = Json.parse(text);
        if (!(v instanceof Map)) throw new IOException("not a saved state: " + file(name));
        return (Map<String, Object>) v;
    }

    /** Writes through a temporary file, so a crash never leaves half a state. */
    File write(String name, Map<String, Object> state) throws IOException {
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("could not create " + dir);
        File f = file(name);
        File tmp = new File(dir, "." + f.getName() + ".tmp");
        Files.writeString(tmp.toPath(), Json.write(state), StandardCharsets.UTF_8);
        Files.move(tmp.toPath(), f.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        return f;
    }

    boolean delete(String name) {
        return file(name).delete();
    }

    /** A name that works as a file name on macOS and Windows: no path or reserved characters. */
    static String clean(String name) {
        String s = name == null ? "" : name.strip();
        s = s.replaceAll("[/\\\\:*?\"<>|\\p{Cntrl}]", "-");
        while (s.startsWith(".")) s = s.substring(1);
        s = s.strip();
        if (s.length() > 120) s = s.substring(0, 120).strip();
        return s;
    }

    /** "Snapshot 1", "Snapshot 2", ...: the first that isn't taken. */
    String nextName() {
        List<String> taken = names();
        for (int i = 1; ; i++) {
            String n = "Snapshot " + i;
            boolean used = false;
            for (String t : taken) if (t.equalsIgnoreCase(n)) used = true;
            if (!used) return n;
        }
    }
}
