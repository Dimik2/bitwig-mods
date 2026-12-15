package io.github.badwor7h.elevenlabs;

import bml.actions.ActionContext;
import bml.notifications.Notifications;
import bml.notifications.Task;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;

/**
 * ElevenLabs Voice Isolator. Right-click an arranger audio clip > ElevenLabs Voice Isolator: the part
 * of the file the clip plays goes to ElevenLabs' Voice Isolator, and the voice alone comes back on a
 * new audio track below, at the clip's place and length, as Voice Changer's results do. No window and
 * no settings.
 */
final class VoiceIsolator {
    static final String TITLE = "ElevenLabs Voice Isolator";

    private VoiceIsolator() { }

    /** Bitwig's UI thread: checks, then the work in the background. */
    static void run(ActionContext context) {
        List<Clip> clips = Clip.all(context);
        if (clips.isEmpty()) {
            Ui.toast(TITLE + " works on audio clips that each play one audio file");
            return;
        }
        for (Clip clip : clips) VoiceChanger.log("isolate clip " + clip.source() + ": " + clip.note());
        if (VoiceChanger.key().isEmpty()) {
            Ui.toast("Set your ElevenLabs API key first: Settings > Mods > ElevenLabs Integration");
            return;
        }
        if (VoiceChanger.BUSY.get()) {
            Ui.toast("ElevenLabs is still working on something; wait for it, or cancel it in the notification centre");
            return;
        }
        Audio.Limit limit = Audio.ISOLATOR;
        for (Clip clip : clips) {
            double s = Math.max(0, clip.seconds());
            if (s > limit.seconds() + 0.01) {
                Ui.error(TITLE, String.format("A clip is %.0f s long. The Voice Isolator here takes up to %s a clip: split it first.", s, limit.time()));
                return;
            }
        }
        start(clips);
    }

    private static void start(List<Clip> clips) {
        if (!VoiceChanger.BUSY.compareAndSet(false, true)) {
            Ui.toast("ElevenLabs is still working on something");
            return;
        }
        AtomicBoolean cancelled = new AtomicBoolean();
        Task task;
        try {
            task = Notifications.task("Isolating the voice", () -> cancelled.set(true));
        } catch (Throwable t) {
            VoiceChanger.BUSY.set(false);
            VoiceChanger.log("could not open the task entry", t);
            Ui.toast("Couldn't start: " + t);
            return;
        }
        VoiceChanger.background("isolate", () -> {
            Path tmp = null;
            java.util.Map<Object, VoiceChanger.sJULane> added = new java.util.IdentityHashMap<>();
            List<Path> outs = new ArrayList<>();
            long credits = 0;
            try {
                tmp = Files.createTempDirectory("elevenlabs-iso");
                int n = clips.size();
                for (int i = 0; i < n; i++) {
                    Clip clip = clips.get(i);
                    String of = n > 1 ? " (" + (i + 1) + " of " + n + ")" : "";
                    task.status("Preparing the audio" + of);
                    if (n > 1) task.progress(i / (double) n);
                    Audio.Upload up = Audio.prepare(clip, tmp, Audio.ISOLATOR);
                    VoiceChanger.log("isolate upload " + up.file() + " (" + Files.size(up.file()) + " bytes): " + up.note());
                    if (cancelled.get()) throw new ElevenLabs.Cancelled();
                    task.status("Isolating the voice" + of);
                    if (n == 1) task.progressUnknown();
                    long t0 = System.currentTimeMillis();
                    byte[] audio = ElevenLabs.isolate(VoiceChanger.key(), up.file(), cancelled::get);
                    if (cancelled.get()) throw new ElevenLabs.Cancelled();
                    if (audio.length < 64) throw new IllegalStateException("ElevenLabs sent back no audio");
                    String ext = ElevenLabs.audioExt(audio);
                    VoiceChanger.log("isolate → " + audio.length + " bytes (" + ext + ") in " + (System.currentTimeMillis() - t0) + " ms");
                    Path out = VoiceChanger.target(clip, "Isolated", ext);
                    Files.write(out, audio);
                    VoiceChanger.log("wrote " + out + ("wav".equals(ext) ? String.format(" (%.3f s)", Audio.seconds(out)) : ""));
                    outs.add(out);
                    if (Double.isFinite(up.seconds())) credits += Audio.credits(up.seconds());
                    task.status("Adding the clip" + of);
                    VoiceChanger.place(clip, out, added);
                }
                String what = outs.size() == 1
                    ? "Added \"" + outs.get(0).getFileName() + "\" on a new track below."
                    : "Added " + outs.size() + " clips on new tracks below their originals.";
                String cost = credits > 0 ? "\nAbout " + credits + " credits (1,000 a minute)." : "";
                Ui.info(TITLE, what
                    + "\nThe original" + (outs.size() == 1 ? " is" : "s are") + " unchanged."
                    + cost
                    + "\nFiles: " + outs.get(0).getParent());
            } catch (ElevenLabs.Cancelled e) {
                VoiceChanger.log("isolate cancelled");
                Ui.toast(TITLE + " cancelled" + (outs.isEmpty() ? "" : "; " + outs.size() + " clip(s) were already added"));
            } catch (Throwable t) {
                VoiceChanger.log("voice isolation failed", t);
                String m = t.getMessage();
                Ui.error(TITLE + " failed", (m == null || m.isBlank() ? t.getClass().getSimpleName() : m)
                    + (outs.isEmpty() ? "" : " (" + outs.size() + " clip(s) were already added)"));
            } finally {
                try {
                    task.finish();
                } catch (Throwable ignored) { }
                VoiceChanger.BUSY.set(false);
                deleteQuietly(tmp);
            }
        });
    }

    private static void deleteQuietly(Path dir) {
        if (dir == null) return;
        try (Stream<Path> s = Files.walk(dir)) {
            s.sorted(Comparator.reverseOrder()).forEach(p -> {
                try {
                    Files.deleteIfExists(p);
                } catch (IOException ignored) { }
            });
        } catch (IOException ignored) { }
    }
}
