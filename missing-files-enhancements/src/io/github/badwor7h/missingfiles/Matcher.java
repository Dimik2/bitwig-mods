package io.github.badwor7h.missingfiles;

import java.io.File;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Decides which file on disk is a missing one. Plain Java, no Bitwig classes: tested outside Bitwig. */
final class Matcher {
    /** Two copies of a file have the same length to the sample; lossy formats add up to about a tenth of a second. */
    static final double SAME = 0.002, SAME_LOSSY = 0.12;
    static final Set<String> LOSSLESS = Set.of("wav", "wave", "aif", "aiff", "aifc", "flac");
    static final Set<String> LOSSY = Set.of("mp3", "ogg", "opus", "m4a", "aac", "wma", "mka");
    /** The most files read in full for one missing file. */
    private static final int MOST_READ = 60;

    private Matcher() { }

    /** What the project knows about a missing file. {@code size} 0, {@code sum} null, {@code audio} null: not known. */
    record Wanted(String name, long size, byte[] sum, String oldPath, Audio audio) { }

    record Audio(double seconds, int rate, int channels) { }

    record Candidate(File file, long size) { }

    enum How {
        SAME_CONTENT, SAME_NAME_AND_SIZE, SAME_SIZE_AND_AUDIO, SAME_AUDIO, OTHER_FORMAT, ONLY_NAME;

        /** Whether looking further can't find a better one. */
        boolean certain() {
            return this == SAME_CONTENT || this == SAME_NAME_AND_SIZE || this == SAME_SIZE_AND_AUDIO;
        }
    }

    /** {@code file} null: nothing fits well enough; {@code suspects} are the files the user can choose from, best first. */
    record Match(File file, How how, List<Suspect> suspects) { }

    /** {@code seconds} 0: not known. */
    record Suspect(File file, double seconds) { }

    /** The most files the user is asked to choose from. */
    private static final int MOST_SUSPECTS = 8;

    /** Reads files; null when a file can't be read. */
    interface Reader {
        byte[] sum(File f);

        Audio audio(File f);
    }

    // ---- names

    /** The same name whatever its letter case, and however the disk writes letters such as й or é. */
    static String norm(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFC).toLowerCase(Locale.ROOT);
    }

    /** Letters and digits only: "My.Loop (1).wav" and "My_Loop__1_.wav" are the same. */
    static String loose(String s) {
        return norm(s).replaceAll("[^\\p{L}\\p{M}\\p{N}]+", "");
    }

    static String ext(String name) {
        int dot = name.lastIndexOf('.');
        return dot <= 0 ? "" : norm(name.substring(dot + 1));
    }

    static String stem(String name) {
        int dot = name.lastIndexOf('.');
        return norm(dot <= 0 ? name : name.substring(0, dot));
    }

    /** 0:26, or 1:02:05. */
    static String length(double seconds) {
        long s = Math.max(1, Math.round(seconds));
        return s >= 3600 ? String.format(Locale.ROOT, "%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60) : String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60);
    }

    static boolean isAudio(String name) {
        String e = ext(name);
        return LOSSLESS.contains(e) || LOSSY.contains(e);
    }

    /** Whether a file is worth a closer look. */
    static boolean relevant(Wanted w, String name, long size) {
        return sameName(w, name) || (w.size > 0 && size == w.size) || sameNameOtherFormat(w, name);
    }

    static boolean sameName(Wanted w, String name) {
        return norm(w.name).equals(norm(name));
    }

    static boolean sameNameOtherFormat(Wanted w, String name) {
        return isAudio(w.name) && isAudio(name) && !ext(w.name).equals(ext(name)) && stem(w.name).equals(stem(name));
    }

    // ---- choosing

    /**
     * {@code near}: audio files close to where the file was, whatever their names, for the user to choose from.
     * {@code nameIsEnough}: the user picked the folder, so the only file with the name is taken, as Bitwig does.
     */
    static Match choose(Wanted w, List<Candidate> all, List<Candidate> near, boolean nameIsEnough, Reader reader) {
        List<Candidate> named = new ArrayList<>(), sized = new ArrayList<>(), others = new ArrayList<>();
        for (Candidate c : all) {
            String n = c.file.getName();
            if (sameName(w, n)) named.add(c);
            if (w.size > 0 && c.size == w.size) sized.add(c);
            if (sameNameOtherFormat(w, n)) others.add(c);
        }

        // 1. the same content, whatever the file is called now
        if (w.sum != null && !sized.isEmpty()) {
            sized.sort((a, b) -> Boolean.compare(sameName(w, b.file.getName()), sameName(w, a.file.getName())));
            List<File> same = new ArrayList<>();
            for (Candidate c : sized.subList(0, Math.min(MOST_READ, sized.size()))) {
                if (Arrays.equals(w.sum, reader.sum(c.file))) same.add(c.file);
            }
            if (!same.isEmpty()) return new Match(best(w, same), How.SAME_CONTENT, List.of());
        }

        // 2. the content isn't known: the same size, and the same name (characters can have been replaced in it)
        if (w.sum == null && w.size > 0) {
            List<File> same = new ArrayList<>();
            for (Candidate c : sized) if (loose(w.name).equals(loose(c.file.getName()))) same.add(c.file);
            File f = oneOf(w, same, reader);
            if (f != null) return new Match(f, How.SAME_NAME_AND_SIZE, List.of());

            // a compressed file's size depends on its sound; a WAV's only on its length, so stems of one song all match
            String e = ext(w.name);
            if (w.audio != null && isAudio(w.name) && (LOSSY.contains(e) || e.equals("flac"))) {
                same.clear();
                for (Candidate c : sized) if (ext(c.file.getName()).equals(e) && sameAudio(w, c.file, reader)) same.add(c.file);
                f = oneOf(w, same, reader);
                if (f != null) return new Match(f, How.SAME_SIZE_AND_AUDIO, List.of());
            }
        }

        // 3. the same name and audio length: the file was changed (tags, bit depth), or rendered again
        if (w.audio != null && w.audio.seconds > 0) {
            List<File> same = new ArrayList<>();
            for (Candidate c : named) if (sameAudio(w, c.file, reader)) same.add(c.file);
            File f = oneOf(w, same, reader);
            if (f != null) return new Match(f, How.SAME_AUDIO, List.of());

            // 4. the same audio in another format. A lossy copy never takes the place of a lossless file by itself.
            boolean lossyWanted = LOSSY.contains(ext(w.name));
            List<File> converted = new ArrayList<>();
            for (Candidate c : others) {
                if (!lossyWanted && LOSSY.contains(ext(c.file.getName()))) continue;
                if (sameAudio(w, c.file, reader)) converted.add(c.file);
            }
            if (!converted.isEmpty() && same.isEmpty()) {
                File g = oneOf(w, converted, reader);
                if (g != null) return new Match(g, How.OTHER_FORMAT, List.of());
            }
        }

        // 5. what Bitwig does in a folder the user chose: the only file with that name
        if (nameIsEnough && named.size() == 1) return new Match(named.get(0).file, How.ONLY_NAME, List.of());

        // 6. nothing sure: what the user can choose from
        java.util.Set<File> suspects = new java.util.LinkedHashSet<>();
        if (w.audio != null && w.audio.seconds > 0) {
            for (Candidate c : named) if (sameAudio(w, c.file, reader)) suspects.add(c.file);
            for (Candidate c : others) if (sameAudio(w, c.file, reader)) suspects.add(c.file);
            for (Candidate c : sized) if (sameAudio(w, c.file, reader)) suspects.add(c.file);
            for (Candidate c : likeliest(w, near)) if (sameAudio(w, c.file, reader)) suspects.add(c.file);
        }
        for (Candidate c : named) suspects.add(c.file);
        List<Suspect> list = new ArrayList<>();
        for (File f : suspects) {
            if (list.size() == MOST_SUSPECTS) break;
            Audio a = isAudio(f.getName()) ? reader.audio(f) : null;
            list.add(new Suspect(f, a == null ? 0 : a.seconds));
        }
        return new Match(null, null, List.copyOf(list));
    }

    /** Of the audio files around, those worth reading: sizes that fit a converted file first, then the closest to the old folder. */
    static List<Candidate> likeliest(Wanted w, List<Candidate> near) {
        record Ranked(Candidate file, int rank) { }
        List<Ranked> fits = new ArrayList<>();
        for (Candidate c : near) {
            if (!plausible(w.audio, c)) continue;
            fits.add(new Ranked(c, (sizeOfConverted(w.audio, c) ? 0 : 1000) + Math.min(999, distance(w.oldPath, c.file))));
        }
        fits.sort(java.util.Comparator.comparingInt(Ranked::rank));
        List<Candidate> out = new ArrayList<>();
        for (Ranked r : fits.subList(0, Math.min(MOST_READ, fits.size()))) out.add(r.file);
        return out;
    }

    /** Whether an uncompressed file is as big as this audio at 16, 24 or 32 bits. */
    private static boolean sizeOfConverted(Audio a, Candidate c) {
        String e = ext(c.file.getName());
        if (!LOSSLESS.contains(e) || e.equals("flac")) return false;
        double second = (double) Math.max(1, a.rate) * Math.max(1, a.channels);
        for (int bytes = 2; bytes <= 4; bytes++) {
            if (Math.abs(c.size - a.seconds * second * bytes) < SAME_LOSSY * second * bytes + 20_000) return true;
        }
        return false;
    }

    /** How many folders up and down it is from the old folder to a file's folder. */
    static int distance(String oldPath, File f) {
        String[] a = norm(oldPath == null ? "" : oldPath).split("[/\\\\]+"), b = norm(f.getPath()).split("[/\\\\]+");
        int same = 0;
        while (same < a.length - 1 && same < b.length - 1 && a[same].equals(b[same])) same++;
        return (a.length - 1 - same) + (b.length - 1 - same);
    }

    /** Whether a file of this size can hold audio of this length at all. Reading a file takes far longer than asking this. */
    static boolean plausible(Audio a, Candidate c) {
        double samples = a.seconds * Math.max(1, a.rate) * Math.max(1, a.channels);
        String e = ext(c.file.getName());
        if (e.equals("flac")) return c.size > samples * 0.05 && c.size < samples * 4.5 + 5_000_000;
        if (LOSSLESS.contains(e)) return c.size > samples * 0.9 && c.size < samples * 8.5 + 5_000_000; // 8 to 64 bits
        return c.size > a.seconds * 1_000 && c.size < a.seconds * 70_000 + 5_000_000; // 8 to 560 kbit/s, and a picture
    }

    static boolean sameAudio(Wanted w, File f, Reader reader) {
        Audio a = reader.audio(f);
        return a != null && sameAudio(w.audio, a, LOSSY.contains(ext(w.name)) || LOSSY.contains(ext(f.getName())));
    }

    static boolean sameAudio(Audio a, Audio b, boolean lossy) {
        if (Math.abs(a.seconds - b.seconds) > (lossy ? SAME_LOSSY : SAME)) return false;
        if (a.channels > 0 && b.channels > 0 && a.channels != b.channels) return false;
        return lossy || a.rate <= 0 || b.rate <= 0 || a.rate == b.rate;
    }

    /** One of these files if it's the only one, if they're all copies, or if one's folders fit the old path best. */
    private static File oneOf(Wanted w, List<File> files, Reader reader) {
        if (files.isEmpty()) return null;
        if (files.size() == 1) return files.get(0);
        if (files.size() <= MOST_READ) {
            byte[] first = reader.sum(files.get(0));
            boolean copies = first != null;
            for (int i = 1; i < files.size() && copies; i++) copies = Arrays.equals(first, reader.sum(files.get(i)));
            if (copies) return best(w, files);
        }
        int top = 0, count = 0;
        File best = null;
        for (File f : files) {
            int s = sharedFolders(w.oldPath, f);
            if (s > top) {
                top = s;
                best = f;
                count = 1;
            } else if (s == top) {
                count++;
            }
        }
        return top > 0 && count == 1 ? best : null;
    }

    /** Of copies: the one whose folders are most like the old path's; then the same name; then the shortest path. */
    static File best(Wanted w, List<File> files) {
        File best = null;
        for (File f : files) if (best == null || better(w, f, best)) best = f;
        return best;
    }

    private static boolean better(Wanted w, File a, File b) {
        int s = Integer.compare(sharedFolders(w.oldPath, a), sharedFolders(w.oldPath, b));
        if (s != 0) return s > 0;
        boolean na = sameName(w, a.getName()), nb = sameName(w, b.getName());
        if (na != nb) return na;
        return a.getPath().length() < b.getPath().length();
    }

    /** How many folders right above the file have the same names as in the old path. */
    static int sharedFolders(String oldPath, File f) {
        if (oldPath == null || oldPath.isEmpty()) return 0;
        String[] a = norm(oldPath).split("[/\\\\]+"), b = norm(f.getPath()).split("[/\\\\]+");
        int n = 0;
        for (int i = a.length - 2, j = b.length - 2; i >= 0 && j >= 0; i--, j--) {
            if (a[i].isEmpty() || !a[i].equals(b[j])) break;
            n++;
        }
        return n;
    }
}
