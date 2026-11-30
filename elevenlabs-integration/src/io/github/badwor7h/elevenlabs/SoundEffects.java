package io.github.badwor7h.elevenlabs;

import bml.actions.ActionContext;
import bml.notifications.Notifications;
import bml.notifications.Task;
import com.bitwig.flt.document.core.master.sJU; // a track

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static io.github.badwor7h.elevenlabs.VoiceChanger.STORE;
import static io.github.badwor7h.elevenlabs.VoiceChanger.log;

/**
 * ElevenLabs Sound Effects. Right-click the arranger's time selection (the thin line a click on empty
 * space leaves, or a range) > ElevenLabs Sound Effects…: a prompt and the settings of ElevenLabs' Sound
 * Effects page. The sound is added on a new track below the clicked track, from the selection's start,
 * at its own length. With a range selected, the length starts at the range's; a looping sound shorter
 * than the range is looped in the clip to fill it.
 */
final class SoundEffects {
    private SoundEffects() { }

    static final String TITLE = "ElevenLabs Sound Effects";
    static final String[] FORMATS = {"wav_48000", "wav_44100", "mp3_44100_192", "mp3_44100_128"};

    /** Bitwig's UI thread. */
    static void run(ActionContext context) {
        try {
            if (!(context.selection() instanceof bitwig.obf.bjv sel)) {
                Ui.toast(TITLE + ": click an empty place on a track first");
                return;
            }
            double start = sel.ymo(), end = sel.wGt();
            sJU track = sel.MgQ() instanceof bitwig.obf.hmr r ? r.sNE() : null;
            if (track == null || !Double.isFinite(start)) {
                Ui.toast(TITLE + ": click an empty place on a track first");
                return;
            }
            if (VoiceChanger.key().isEmpty()) {
                Ui.toast("Set your ElevenLabs API key first: Settings > Mods > ElevenLabs Integration");
                return;
            }
            if (VoiceChanger.BUSY.get()) {
                Ui.toast("Another ElevenLabs job is still running; wait for it, or cancel it in the notification centre");
                return;
            }
            double rangeBeats = Double.isFinite(end) && end > start + 1e-6 ? end - start : 0;
            double rangeSeconds = rangeBeats > 0 ? seconds(track, start, end) : Double.NaN;
            log(String.format("sfx: start %.4f, end %.4f beats (%.3f s)", start, end, rangeSeconds));
            boolean auto = STORE.getBoolean("sfx_auto", true);
            double secs = STORE.getInt("sfx_duration_tenths", 50) / 10.0;
            if (rangeBeats > 0 && Double.isFinite(rangeSeconds)) {
                auto = false; // a range: its length, as far as ElevenLabs goes (30 s)
                secs = SfxDialog.clampSeconds(rangeSeconds);
            }
            SfxDialog d = new SfxDialog(STORE.get("sfx_text", ""), STORE.get("sfx_model_id", SfxDialog.MODEL_IDS[0]), auto, secs,
                STORE.getInt("sfx_influence", 30) / 100.0, STORE.getBoolean("sfx_loop", false), rangeSeconds, c -> {
                    STORE.put("sfx_text", c.prompt());
                    STORE.put("sfx_model_id", c.modelId());
                    if (rangeBeats <= 0) { // a range's length isn't the next default
                        STORE.putBoolean("sfx_auto", c.seconds() == null);
                        if (c.seconds() != null) STORE.putInt("sfx_duration_tenths", (int) Math.round(c.seconds() * 10));
                    }
                    STORE.putInt("sfx_influence", (int) Math.round(c.influence() * 100));
                    STORE.putBoolean("sfx_loop", c.loop());
                    STORE.flush();
                    generate(track, start, rangeBeats, c);
                });
            d.open(context.widget());
            log("sfx dialog opened");
        } catch (Throwable t) {
            log("sound effects failed to start", t);
            Ui.error(TITLE, "Couldn't start: " + t);
        }
    }

    /** Seconds between two beats, through the project's tempo map. */
    private static double seconds(sJU track, double from, double to) {
        try {
            bitwig.obf.eg tempo = track.cc_().qtY().DYQ().lY_();
            return tempo.beI(to) - tempo.beI(from);
        } catch (Throwable t) {
            log("no tempo map", t);
            return Double.NaN;
        }
    }

    private static double endBeat(sJU track, double start, double seconds) {
        try {
            bitwig.obf.eg tempo = track.cc_().qtY().DYQ().lY_();
            return tempo.Gef(tempo.beI(start) + seconds);
        } catch (Throwable t) {
            log("no tempo map", t);
            return start;
        }
    }

    private static void generate(sJU track, double start, double rangeBeats, SfxDialog.Choices c) {
        if (!VoiceChanger.BUSY.compareAndSet(false, true)) {
            Ui.toast("Another ElevenLabs job is still running");
            return;
        }
        AtomicBoolean cancelled = new AtomicBoolean();
        Task task;
        try {
            task = Notifications.task("Generating a sound effect", () -> cancelled.set(true));
        } catch (Throwable t) {
            VoiceChanger.BUSY.set(false);
            Ui.toast("Couldn't start: " + t);
            return;
        }
        VoiceChanger.background("sfx", () -> {
            try {
                task.status("Generating “" + TextToSpeech.firstWords(c.prompt()) + "”");
                task.progressUnknown();
                long before = -1;
                try { before = ElevenLabs.creditsLeft(VoiceChanger.key()); } catch (Exception ignored) { }
                File projectDir = null;
                try { projectDir = track.cc_().PJ3().beI(); } catch (Throwable t) { log("could not find the project's folder", t); }
                String name = "SFX " + TextToSpeech.firstWords(c.prompt());
                Clip named = new Clip(null, 0, 0, start, start, name, track, 1, projectDir, "", null, List.of());
                TextToSpeech.Spoken s = request(named, c, cancelled);
                if (cancelled.get()) throw new ElevenLabs.Cancelled();
                double end = start;
                if (Double.isFinite(s.seconds())) {
                    double sec = s.seconds();
                    end = VoiceChanger.onUi(() -> endBeat(track, start, sec));
                }
                double beats = end - start;
                // A looping sound shorter than the selected range: the clip loops it to fill the range
                Clip.Loop loop = c.loop() && rangeBeats > beats + 1e-6 && beats > 0 ? new Clip.Loop(0, beats, 0, rangeBeats) : null;
                Clip at = new Clip(null, 0, s.seconds(), start, end, name, track, 1, projectDir, "", loop, List.of());
                log(String.format("sfx: %s, %.3f s, %.4f..%.4f beats%s", s.file().getFileName(), s.seconds(), start, end,
                    loop != null ? String.format(", looped to %.4f beats", rangeBeats) : ""));
                task.status("Adding the clip");
                if (beats > 0) {
                    VoiceChanger.place(at, s.file(), new java.util.IdentityHashMap<>());
                } else {
                    VoiceChanger.onUi(() -> Insert.audioTrack(track, start, s.file())); // an MP3: as Bitwig drops it
                }
                String spent = "";
                if (before >= 0) {
                    try {
                        long after = ElevenLabs.creditsLeft(VoiceChanger.key());
                        spent = String.format("\nUsed %,d credits; %,d left.", before - after, after);
                    } catch (Exception ignored) { }
                }
                Ui.info(TITLE, "Added \"" + s.file().getFileName() + "\" on a new track below."
                    + (loop != null ? "\nLooped to fill the selected range." : "")
                    + spent
                    + "\nUndo removes it step by step."
                    + "\nFiles: " + s.file().getParent());
            } catch (ElevenLabs.Cancelled e) {
                log("sfx cancelled");
                Ui.toast(TITLE + " cancelled");
            } catch (Throwable t) {
                log("sound effect failed", t);
                String m = t.getMessage();
                Ui.error(TITLE + " failed", m == null || m.isBlank() ? t.getClass().getSimpleName() : m);
            } finally {
                try { task.finish(); } catch (Throwable ignored) { }
                VoiceChanger.BUSY.set(false);
            }
        });
    }

    /** Asks ElevenLabs, trying the best output format the plan allows first; writes the result. */
    private static TextToSpeech.Spoken request(Clip named, SfxDialog.Choices c, AtomicBoolean cancelled) throws Exception {
        String first = STORE.get("sfx_output_format", FORMATS[0]);
        int from = 0;
        for (int i = 0; i < FORMATS.length; i++) if (FORMATS[i].equals(first)) from = i;
        ElevenLabs.ApiException last = null;
        for (int i = from; i < FORMATS.length; i++) {
            String fmt = FORMATS[i];
            long t0 = System.currentTimeMillis();
            byte[] audio;
            try {
                audio = ElevenLabs.soundEffect(VoiceChanger.key(), c.prompt(), c.modelId(), c.seconds(), c.influence(), c.loop(),
                    fmt, cancelled::get);
            } catch (ElevenLabs.ApiException e) {
                log("sfx " + fmt + " → " + e.status + " " + e.body);
                if (e.formatRefused() && i + 1 < FORMATS.length) {
                    last = e;
                    continue;
                }
                throw e;
            }
            log("sfx " + fmt + " → " + audio.length + " bytes in " + (System.currentTimeMillis() - t0) + " ms, model " + c.modelId());
            if (audio.length < 64) throw new IllegalStateException("ElevenLabs sent back no audio");
            STORE.put("sfx_output_format", fmt);
            STORE.flush();
            boolean wav = fmt.startsWith("wav_");
            Path out = VoiceChanger.target(named, "ElevenLabs", wav ? "wav" : "mp3");
            double seconds = Double.NaN;
            if (wav) seconds = Audio.fixWavHeader(audio);
            Files.write(out, audio);
            log("wrote " + out);
            return new TextToSpeech.Spoken(out, seconds);
        }
        throw last != null ? last : new IllegalStateException("no output format worked");
    }
}
