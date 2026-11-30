package io.github.badwor7h.elevenlabs;

import bitwig.obf.Aut; // Bitwig's cue player
import com.bitwig.flt.document.core.master.CmH; // the project document

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;

/**
 * Voice previews, on a cue player of the mod's own: the project's cue player under this mod's id
 * (as the browser's preview panel gets its own: project.Gef(id).beI()), so the stock browser is left
 * alone. Shown in the window with Bitwig's own preview block (aYu: waveform, playhead, play/stop,
 * volume and auto-preview). ElevenLabs' preview MP3s are downloaded once per Bitwig session into a
 * folder in the system's temporary folder, emptied when the mod loads and when Bitwig quits.
 */
final class Previews {
    static final Path DIR = Path.of(System.getProperty("java.io.tmpdir"), "bitwig-elevenlabs-previews");
    static final String PLAYER_ID = "elevenlabs-integration";

    private static Aut player;
    private static boolean retained, active;

    private Previews() { }

    static void setUp() {
        int left = clear();
        // 0 here after a quit means the quit cleanup worked (the hook can't always log while Bitwig quits)
        VoiceChanger.log("previews left from the last session: " + left + " (deleted now) in " + DIR);
        try {
            Runtime.getRuntime().addShutdownHook(new Thread(() -> VoiceChanger.log("quit: " + clear() + " previews deleted"), "BML-ElevenLabs-previews-cleanup"));
        } catch (Throwable t) {
            VoiceChanger.log("no cleanup at quit", t);
        }
    }

    /** Deletes the preview folder; returns how many previews were in it. */
    static int clear() {
        if (!Files.isDirectory(DIR)) return 0;
        int[] n = {0};
        try (Stream<Path> s = Files.walk(DIR)) {
            s.sorted(Comparator.reverseOrder()).forEach(p -> {
                try {
                    if (!p.equals(DIR) && p.toString().endsWith(".mp3")) n[0]++;
                    Files.deleteIfExists(p);
                } catch (IOException ignored) { }
            });
        } catch (IOException ignored) { }
        return n[0];
    }

    static Path file(ElevenLabs.Voice v) {
        return DIR.resolve(v.id().replaceAll("[^A-Za-z0-9_-]", "_") + ".mp3");
    }

    /** The mod's own cue player in this project, retained and activated. */
    static Aut player(CmH project) {
        try {
            if (player == null && project != null) {
                player = project.Gef(PLAYER_ID).beI();
                VoiceChanger.log("own cue player: " + player);
            }
            if (player != null && !retained) {
                player.MgQ(); // retain
                retained = true;
            }
            if (player != null && !active) {
                player.unz(); // activate
                active = true;
            }
        } catch (Throwable t) {
            VoiceChanger.log("no cue player", t);
        }
        return player;
    }

    /**
     * Loads the voice's preview into the player, as the browser does with a chosen result
     * (Aut.beI(path, true): it plays when the preview block's auto-preview is on). Downloads it first.
     */
    static void load(ElevenLabs.Voice v) {
        if (player == null || v == null) return;
        if (v.previewUrl().isBlank()) {
            VoiceChanger.log("no preview for " + v.name());
            return;
        }
        Path file = file(v);
        VoiceChanger.inBackground("preview", () -> {
            try {
                if (!Files.isRegularFile(file)) {
                    Files.createDirectories(DIR);
                    ElevenLabs.download(v.previewUrl(), file);
                    VoiceChanger.log("preview downloaded: " + file + " (" + Files.size(file) + " bytes)");
                }
                Ui.later(() -> {
                    try {
                        if (player != null) player.beI(file.toString(), true);
                    } catch (Throwable t) {
                        VoiceChanger.log("loading the preview failed", t);
                    }
                });
            } catch (Exception e) {
                VoiceChanger.log("preview failed", e);
                Ui.toast("Couldn't get the preview: " + e.getMessage());
            }
        });
    }

    /** When the window closes: stop, and give the cue player back. */
    static void release() {
        try {
            if (player != null) {
                player.jTT(); // stop
                if (active) player.Anf(); // deactivate
                if (retained) player.byf(); // release
            }
        } catch (Throwable t) {
            VoiceChanger.log("letting go of the cue player failed", t);
        }
        player = null;
        retained = active = false;
    }
}
