package io.github.badwor7h.missingfiles;

import io.github.badwor7h.missingfiles.Matcher.*;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.*;

/** Runs in plain Java: real files in a temporary folder, audio facts made up per file. */
public final class MatcherTest {
    static final Map<String, Audio> AUDIO = new HashMap<>();
    static final Matcher.Reader READER = new Matcher.Reader() {
        public byte[] sum(File f) {
            try { return MessageDigest.getInstance("MD5").digest(Files.readAllBytes(f.toPath())); } catch (Exception e) { return null; }
        }
        public Audio audio(File f) { return AUDIO.get(f.getName()); }
    };
    static Path root;

    static File put(String path, String content) throws Exception {
        Path p = root.resolve(path);
        Files.createDirectories(p.getParent());
        Files.writeString(p, content);
        return p.toFile();
    }

    static byte[] md5(String s) throws Exception { return MessageDigest.getInstance("MD5").digest(s.getBytes()); }

    static Match find(Wanted w) { return find(w, false); }

    /** As in a folder the user chose, or as Find All does it. */
    static Match find(Wanted w, boolean chosen) {
        Places.Found found = new Places.Found(List.of(w));
        Places.lookInAll(root.toFile(), found, () -> false, d -> { });
        return Matcher.choose(w, found.forFile(w), found.near(), chosen, READER);
    }

    /** The round that finds it, or 0. */
    static int around(Wanted w, File project, List<File> used, File home, File expected) {
        Places.Found found = new Places.Found(List.of(w));
        int round = 0;
        for (List<Places.Place> r : Places.rounds(List.of(w), project, used, home)) {
            round++;
            Places.look(r, found, () -> false, d -> { });
            Match m = Matcher.choose(w, found.forFile(w), List.of(), false, READER);
            if (m.file() != null) { check(m.file().equals(expected), "found " + m.file() + " instead of " + expected); return round; }
        }
        return 0;
    }

    static File home0() { return new File(root.toFile(), "crowd"); }

    static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    public static void main(String[] args) throws Exception {
        root = Files.createTempDirectory("matcher");
        Audio four = new Audio(4.0, 44100, 2);

        File moved = put("a/Drums/kick.wav", "KICK-1");
        put("b/Other/kick.wav", "OTHER!");
        Match m = find(new Wanted("kick.wav", 6, md5("KICK-1"), "/old/Drums/kick.wav", four));
        check(m.file().equals(moved) && m.how() == How.SAME_CONTENT, "two files of one name: the checksum tells");

        put("c/kick.wav", "KICK-1"); // a copy
        check(find(new Wanted("kick.wav", 6, md5("KICK-1"), "/old/Drums/kick.wav", four)).file().equals(moved), "copies: the most similar folder");

        File renamed = put("d/totally new name.wav", "RENAMED-CONTENT");
        m = find(new Wanted("before.wav", 15, md5("RENAMED-CONTENT"), "", four));
        check(m.file().equals(renamed) && m.how() == How.SAME_CONTENT, "a renamed file");

        File nfd = put("e/Мій трек.wav".replace("Мій", java.text.Normalizer.normalize("Мій", java.text.Normalizer.Form.NFD)), "CYR");
        m = find(new Wanted("Мій трек.wav", 0, null, "", null), true);
        check(m.file() != null && m.file().equals(nfd), "й written as two characters");

        File under = put("f/My_Loop__1_.wav", "LOOP");
        m = find(new Wanted("My.Loop (1).wav", 4, null, "", null));
        check(m.file() != null && m.file().equals(under) && m.how() == How.SAME_NAME_AND_SIZE, "characters replaced in the name");

        File flac = put("g/vocal.flac", "FLAC");
        AUDIO.put("vocal.flac", four);
        Wanted vocal = new Wanted("vocal.wav", 999, md5("gone"), "/x/vocal.wav", four);
        m = find(vocal);
        check(m.file().equals(flac) && m.how() == How.OTHER_FORMAT, "wav converted to flac");
        AUDIO.put("vocal.flac", new Audio(3.9, 44100, 2));
        check(find(vocal).file() == null, "another length isn't the same audio");
        AUDIO.put("vocal.flac", new Audio(4.0, 48000, 2));
        check(find(vocal).file() == null, "another sample rate isn't the same data");

        put("h/bass.mp3", "MP3");
        AUDIO.put("bass.mp3", new Audio(4.05, 44100, 2));
        m = find(new Wanted("bass.wav", 1, null, "", four));
        check(m.file() == null && m.suspects().size() == 1, "a lossy copy is offered, not linked by itself");
        File wavOfMp3 = put("i/pad.wav", "PADWAV");
        AUDIO.put("pad.wav", new Audio(4.05, 44100, 2));
        check(find(new Wanted("pad.mp3", 1, null, "", four)).file().equals(wavOfMp3), "mp3 converted to wav");

        put("j/one/hat.wav", "AAAA");
        put("j/two/hat.wav", "BBBB");
        m = find(new Wanted("hat.wav", 0, null, "", null));
        check(m.file() == null && m.suspects().size() == 2, "can't tell: nothing is linked");
        AUDIO.put("hat.wav", four);
        m = find(new Wanted("hat.wav", 0, null, "/was/two/hat.wav", four));
        check(m.file().getPath().endsWith("two/hat.wav"), "the old folder tells");
        put("j/three/two/hat.wav", "CCCC");
        check(find(new Wanted("hat.wav", 0, null, "/was/two/hat.wav", four)).file() == null, "two equally good folders");

        File only = put("k/fx.wav", "changed");
        check(find(new Wanted("FX.wav", 77, md5("abc"), "", four)).suspects().equals(List.of(new Suspect(only, 0))), "only the name: offered, not linked");
        m = find(new Wanted("FX.wav", 77, md5("abc"), "", four), true);
        check(m.file().equals(only) && m.how() == How.ONLY_NAME, "the only file of that name, as Bitwig does");
        put(".Trash/gone.wav", "T");
        check(find(new Wanted("gone.wav", 1, md5("T"), "", null)).file() == null, "nothing from the Trash");

        // the case of 30 December: e22ee2.mp3 renamed, its checksum gone after Undo, and converted to WAV beside it
        String mp3 = "MP3-DATA".repeat(100);
        File moved2 = put("l/Demo/3f3f3.mp3", mp3);
        File wav = put("l/Demo/3f3f3.wav", "W".repeat(900_000));
        AUDIO.put("3f3f3.mp3", new Audio(2.6086958, 48000, 2));
        AUDIO.put("3f3f3.wav", new Audio(2.608695833, 48000, 2));
        Audio e22 = new Audio(2.6086958, 48000, 2);
        m = find(new Wanted("e22ee2.mp3", mp3.length(), null, "/x/Demo/e22ee2.mp3", e22));
        check(m.file().equals(moved2) && m.how() == How.SAME_SIZE_AND_AUDIO, "renamed mp3 without a checksum");
        moved2.delete();
        m = find(new Wanted("e22ee2.mp3", mp3.length(), null, "/x/Demo/e22ee2.mp3", e22));
        check(m.file() == null && m.suspects().size() == 1 && m.suspects().get(0).file().equals(wav), "renamed and converted: offered " + m);
        // the same beside thousands of other files, in a folder that's read first (the test of 30 December, 21:52)
        Path crowd = Files.createDirectories(root.resolve("crowd/Downloads"));
        for (int i = 0; i < 1500; i++) {
            Files.write(crowd.resolve("other" + i + ".wav"), new byte[501_000 + i]);
            AUDIO.put("other" + i + ".wav", new Audio(100.0 + i, 48000, 2));
        }
        File converted = new File(root.toFile(), "crowd/Music/Demo/totally else.wav");
        converted.getParentFile().mkdirs();
        Files.write(converted.toPath(), new byte[500_914]);
        AUDIO.put("totally else.wav", new Audio(2.608695833, 48000, 2));
        Wanted lost = new Wanted("e22ee2.mp3", 999_999, md5("gone"), root + "/crowd/Music/Demo/e22ee2.mp3", e22);
        Wanted alsoLost = new Wanted("v2.wav", 77, md5("gone2"), root + "/crowd/Downloads/v2.wav", new Audio(10.64, 48000, 1));
        Places.Found both = new Places.Found(List.of(alsoLost, lost));
        for (List<Places.Place> r : Places.rounds(List.of(alsoLost, lost), null, List.of(), home0())) Places.look(r, both, () -> false, d -> { });
        m = Matcher.choose(lost, both.forFile(lost), both.near(), false, READER);
        check(m.file() == null && m.suspects().stream().anyMatch(s -> s.file().equals(converted)), "converted and renamed, in a crowd: " + m);
        put("l/Demo/stem1.wav", "1".repeat(1000));
        AUDIO.put("stem1.wav", four);
        check(find(new Wanted("stem2.wav", 1000, null, "/x/Demo/stem2.wav", four)).file() == null, "a WAV of the same size can be another stem");

        // around the old place
        File home = root.resolve("home").toFile();
        File k = put("home/Music/Packs/Drums/New/k1.wav", "K1K1");
        Wanted k1 = new Wanted("k0.wav", 4, md5("K1K1"), home + "/Music/Packs/Drums/k0.wav", null);
        check(around(k1, null, List.of(), home, k) == 1, "a new subfolder");
        k1 = new Wanted("k0.wav", 4, md5("K1K1"), home + "/Music/Packs/Bass/k0.wav", null);
        check(around(k1, null, List.of(), home, k) == 1, "a neighbour folder, the old one is gone");
        put("home/Music/Packs/Bass/other.wav", "x");
        check(around(k1, null, List.of(), home, k) == 2, "a neighbour folder, the old one is still there");
        k1 = new Wanted("k0.wav", 4, md5("K1K1"), home + "/Downloads/k0.wav", null);
        check(around(k1, null, List.of(), home, k) == 0, "no unrelated folders");
        k1 = new Wanted("k0.wav", 4, md5("K1K1"), "C:\\Users\\x\\k0.wav", null);
        check(around(k1, null, List.of(k.getParentFile().getParentFile()), null, k) == 1 || around(k1, null, List.of(k.getParentFile()), null, k) == 1, "a project from Windows: beside its other files");
        for (List<Places.Place> r : Places.rounds(List.of(new Wanted("a.wav", 1, null, home + "/a.wav", null)), null, List.of(), home))
            for (Places.Place p : r) check(!p.folder().equals(home) && !home.getPath().startsWith(p.folder().getPath() + "/"), "never the whole home folder: " + p);
        Files.createSymbolicLink(root.resolve("home/Music/Packs/circle"), root.resolve("home/Music"));
        check(around(new Wanted("none.wav", 3, md5("no!"), home + "/Music/Packs/none.wav", null), null, List.of(), home, null) == 0, "links in a circle end");
        check(Matcher.sharedFolders("C:\\Users\\me\\Drums\\808\\k.wav", new File("/Volumes/X/drums/808/k.wav")) == 2, "a Windows path");
        check(Matcher.length(26.087).equals("0:26") && Matcher.length(0.2).equals("0:01") && Matcher.length(3725).equals("1:02:05"), "lengths");
        System.out.println("MATCHER_TEST_OK");
    }
}
