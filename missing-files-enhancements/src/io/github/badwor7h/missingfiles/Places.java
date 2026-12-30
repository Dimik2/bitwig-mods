package io.github.badwor7h.missingfiles;

import io.github.badwor7h.missingfiles.Matcher.Candidate;
import io.github.badwor7h.missingfiles.Matcher.Wanted;

import java.io.File;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Where missing files are looked for: near where they were, then around that. Plain Java, so the
 * same on every system. No Bitwig classes: tested outside Bitwig.
 */
final class Places {
    private static final Set<String> SKIPPED = Set.of(".trash", ".trashes", "$recycle.bin", "system volume information", ".git", "node_modules",
        ".spotlight-v100", ".fseventsd", ".documentrevisions-v100", ".temporaryitems");
    private static final int EVERYTHING = 64;

    private Places() { }

    /** A folder to look in, and how many levels of folders in it. {@code near}: its audio files can be offered under any name. */
    record Place(File folder, int levels, boolean near) { }

    /** What was found so far. A folder is only read again if more of its levels are wanted. */
    static final class Found {
        private final Map<String, Candidate> files = new LinkedHashMap<>();
        private final Map<String, Candidate> near = new LinkedHashMap<>();
        private final Map<Path, Integer> read = new java.util.HashMap<>();
        private final Set<Long> sizes = new HashSet<>();
        private final Set<String> stems = new HashSet<>(), loose = new HashSet<>(), folders = new HashSet<>();
        long seen;

        private final Collection<Wanted> wanted;

        Found(Collection<Wanted> wanted) {
            this.wanted = wanted;
            for (Wanted w : wanted) {
                stems.add(Matcher.stem(w.name()));
                loose.add(Matcher.loose(w.name()));
                if (w.size() > 0) sizes.add(w.size());
                File was = folderOf(w.oldPath());
                if (was != null && !was.getName().isEmpty()) folders.add(Matcher.norm(was.getName()));
            }
        }

        void add(File f, long size) {
            String name = f.getName();
            if (sizes.contains(size) || stems.contains(Matcher.stem(name)) || loose.contains(Matcher.loose(name))) {
                files.putIfAbsent(f.getPath(), new Candidate(f, size));
            }
        }

        /** An audio file under another name: kept if its size could be a wanted one's, in some format. */
        void addNear(Candidate c) {
            for (Wanted w : wanted) {
                if (w.audio() != null && w.audio().seconds() > 0 && Matcher.plausible(w.audio(), c)) {
                    near.putIfAbsent(c.file().getPath(), c);
                    return;
                }
            }
        }

        List<Candidate> forFile(Wanted w) {
            List<Candidate> out = new ArrayList<>();
            for (Candidate c : files.values()) {
                if (Matcher.relevant(w, c.file().getName(), c.size()) || Matcher.loose(w.name()).equals(Matcher.loose(c.file().getName()))) out.add(c);
            }
            return out;
        }

        List<Candidate> near() {
            return new ArrayList<>(near.values());
        }

        int count() {
            return files.size();
        }
    }

    /** The folder of a path from any system. Null when there's none. */
    static File folderOf(String path) {
        if (path == null) return null;
        String p = File.separatorChar == '/' ? path.replace('\\', '/') : path;
        int slash = Math.max(p.lastIndexOf('/'), p.lastIndexOf(File.separatorChar));
        return slash <= 0 ? null : new File(p.substring(0, slash));
    }

    /**
     * Rounds of folders, nearest first: where the files were, the project, the folders of the project's other files;
     * then the folders around those, twice.
     */
    static List<List<Place>> rounds(Collection<Wanted> wanted, File project, Collection<File> used, File home) {
        List<Place> one = new ArrayList<>(), two = new ArrayList<>(), three = new ArrayList<>();
        for (Wanted w : wanted) {
            File was = folderOf(w.oldPath());
            if (was == null) continue;
            File at = was;
            while (at != null && !at.isDirectory()) at = at.getParentFile(); // moved or renamed: the nearest folder that's still there
            if (at == null) continue;
            boolean itself = at.equals(was);
            if (tooWide(at, home)) continue;
            one.add(new Place(at, itself ? 3 : 4, true));
            File up = at.getParentFile();
            if (up != null && !tooWide(up, home)) {
                two.add(new Place(up, 4, true));
                File upper = up.getParentFile();
                if (upper != null && !tooWide(upper, home)) three.add(new Place(upper, 5, false));
            }
        }
        if (project != null && project.isDirectory()) {
            one.add(new Place(project, 6, true));
            File projects = project.getParentFile();
            if (projects != null && !tooWide(projects, home)) three.add(new Place(projects, 4, false));
        }
        for (File folder : used) {
            if (!folder.isDirectory() || tooWide(folder, home)) continue;
            one.add(new Place(folder, 1, true));
            File up = folder.getParentFile();
            if (up != null && !tooWide(up, home)) two.add(new Place(up, 3, true));
        }
        return List.of(one, two, three);
    }

    /** Folders that hold far more than sounds: the home folder and everything above it. Other disks are fine. */
    private static boolean tooWide(File folder, File home) {
        if (folder.getParentFile() == null) return home != null && home.getPath().startsWith(folder.getPath()) || folder.getPath().equals("/");
        String p = folder.getPath();
        if (p.equals("/Volumes") || p.equals("/media") || p.equals("/mnt")) return true;
        return home != null && (home.equals(folder) || home.getPath().startsWith(p + File.separator));
    }

    /** One round. Folders are read level by level, those called like a wanted file's old folder first. */
    static void look(Collection<Place> places, Found found, BooleanSupplier stop, Consumer<File> at) {
        record Step(Path folder, int levels, boolean near) { }
        Deque<Step> next = new ArrayDeque<>();
        for (Place p : places) next.add(new Step(p.folder.toPath(), p.levels, p.near));
        while (!next.isEmpty() && !stop.getAsBoolean()) {
            Step step = next.poll();
            if (step.levels <= 0) continue;
            Path real;
            try {
                real = step.folder.toRealPath(); // links can lead in circles
            } catch (IOException | RuntimeException gone) {
                continue;
            }
            Integer before = found.read.get(real);
            if (before != null && before >= step.levels) continue;
            found.read.put(real, step.levels);
            at.accept(step.folder.toFile());
            try (DirectoryStream<Path> entries = Files.newDirectoryStream(step.folder)) {
                for (Path entry : entries) {
                    if (stop.getAsBoolean()) return;
                    BasicFileAttributes what;
                    try {
                        what = Files.readAttributes(entry, BasicFileAttributes.class);
                    } catch (IOException | RuntimeException unreadable) {
                        continue;
                    }
                    String name = entry.getFileName().toString();
                    if (what.isDirectory()) {
                        if (SKIPPED.contains(Matcher.norm(name)) || Matcher.norm(name).endsWith(".app")) continue;
                        if (found.folders.contains(Matcher.norm(name))) next.addFirst(new Step(entry, Math.max(step.levels - 1, 3), step.near));
                        else next.addLast(new Step(entry, step.levels - 1, step.near));
                    } else if (what.isRegularFile()) {
                        if (before == null) found.seen++;
                        File f = entry.toFile();
                        found.add(f, what.size());
                        if (step.near && Matcher.isAudio(name)) found.addNear(new Candidate(f, what.size()));
                    }
                }
            } catch (IOException | RuntimeException unreadable) {
                // a folder that can't be read is skipped
            }
        }
    }

    /** Everything in a folder the user chose. */
    static void lookInAll(File folder, Found found, BooleanSupplier stop, Consumer<File> at) {
        look(List.of(new Place(folder, EVERYTHING, true)), found, stop, at);
    }
}
