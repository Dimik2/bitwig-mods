package io.github.badwor7h.exportfilenames;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

/**
 * A project's own patterns (1.1.0): {@code <project folder>/export-filename-patterns.properties},
 * next to Export Snapshots' folder, so they travel with the project. A key that's missing means the
 * project follows the user's default. Pure Java.
 */
final class ProjectPatterns {
    static final String FILE = "export-filename-patterns.properties";

    private ProjectPatterns() {
    }

    static Properties read(File folder) {
        Properties p = new Properties();
        if (folder == null) return p;
        File f = new File(folder, FILE);
        if (!f.isFile()) return p;
        try (InputStream in = Files.newInputStream(f.toPath())) {
            p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (Exception e) {
            FilenamePatterns.log("could not read " + f, e);
        }
        return p;
    }

    /** The project's own value for the key, or null (it follows the default). */
    static String get(File folder, String key) {
        return read(folder).getProperty(key);
    }

    /** Sets (value non-null) or removes (null) keys; deletes the file when nothing is left. */
    static void write(File folder, String key1, String value1, String key2, String value2) {
        if (folder == null) return;
        try {
            Properties p = read(folder);
            if (value1 == null) p.remove(key1); else p.setProperty(key1, value1);
            if (value2 == null) p.remove(key2); else p.setProperty(key2, value2);
            File f = new File(folder, FILE);
            if (p.isEmpty()) {
                Files.deleteIfExists(f.toPath());
                return;
            }
            File tmp = new File(folder, "." + FILE + ".tmp");
            try (OutputStream out = Files.newOutputStream(tmp.toPath())) {
                p.store(new OutputStreamWriter(out, StandardCharsets.UTF_8), "Project: Export Filename Patterns: this project's own naming");
            }
            Files.move(tmp.toPath(), f.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            FilenamePatterns.log("could not save the project's patterns", e);
        }
    }
}
