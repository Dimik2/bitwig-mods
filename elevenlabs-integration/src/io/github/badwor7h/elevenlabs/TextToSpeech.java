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
 * ElevenLabs Text to Speech. Right-click the arranger's time selection (the thin line a click on
 * empty space leaves, or a range) > ElevenLabs Text to Speech…: the same window as the Voice
 * Changer with a text box; the speech is added on a new track below the clicked track, from the
 * selection's start, at its own length (Bitwig's guessed tempo for a dropped file is undone, as for
 * the Voice Changer).
 *
 * <p>Found in 0.10.1–0.10.2's logs: the menu's selection is bjv (the arranger's timeline selection);
 * {@code bjv.ymo()} is the selection's start in beats and {@code wGt()} its end; {@code bjv.MgQ()}
 * is the time selection hmr, whose {@code sNE()} is the clicked track.
 */
final class TextToSpeech {
    private TextToSpeech() { }

    static final String TITLE = "ElevenLabs Text to Speech";

    /** Bitwig's UI thread. */
    static void run(ActionContext context) {
        try {
            if (!(context.selection() instanceof bitwig.obf.bjv sel)) {
                log("tts: unexpected selection " + context.selection());
                Ui.toast(TITLE + ": click an empty place on a track first");
                return;
            }
            double start = sel.ymo();
            sJU track = sel.MgQ() instanceof bitwig.obf.hmr r ? r.sNE() : null;
            if (track == null || !Double.isFinite(start)) {
                Ui.toast(TITLE + ": click an empty place on a track first");
                return;
            }
            log(String.format("tts: start %.4f beats on '%s'", start, safeName(track)));
            String k = VoiceChanger.key();
            if (k.isEmpty()) {
                Ui.toast("Set your ElevenLabs API key first: Settings > Mods > ElevenLabs Integration");
                return;
            }
            if (VoiceChanger.BUSY.get()) {
                Ui.toast("A voice change or speech is still running; wait for it, or cancel it in the notification centre");
                return;
            }
            Object widget = context.widget();
            List<ElevenLabs.Voice> cached = VoiceChanger.cachedVoices();
            if (!cached.isEmpty()) {
                open(cached, widget, track, start);
                VoiceChanger.background("voices", () -> {
                    try {
                        VoiceChanger.cache(ElevenLabs.voices(k));
                    } catch (Exception e) {
                        log("voice list refresh failed", e);
                    }
                    VoiceChanger.refreshModels(k);
                });
                return;
            }
            Ui.toast("Getting your ElevenLabs voices…");
            VoiceChanger.background("voices", () -> {
                try {
                    List<ElevenLabs.Voice> v = ElevenLabs.voices(k);
                    VoiceChanger.cache(v);
                    VoiceChanger.refreshModels(k);
                    if (v.isEmpty()) {
                        Ui.toast("Your ElevenLabs account has no voices");
                        return;
                    }
                    Ui.later(() -> open(v, widget, track, start));
                } catch (Exception e) {
                    log("voice list failed", e);
                    Ui.toast("Couldn't get the voice list: " + e.getMessage());
                }
            });
        } catch (Throwable t) {
            log("text to speech failed to start", t);
            Ui.error(TITLE, "Couldn't start: " + t);
        }
    }

    private static String safeName(sJU t) {
        try {
            return t.cb_();
        } catch (Throwable e) {
            return "?";
        }
    }

    private static void open(List<ElevenLabs.Voice> voices, Object widget, sJU track, double start) {
        try {
            List<ElevenLabs.TtsModel> models = VoiceChanger.ttsModels();
            String mid = STORE.get("tts_model_id", "eleven_multilingual_v2");
            int mi = 0;
            for (int i = 0; i < models.size(); i++) if (models.get(i).id().equals(mid)) mi = i;
            ElevenLabs.Settings last = new ElevenLabs.Settings(STORE.getInt("tts_stability", 50) / 100.0,
                STORE.getInt("tts_similarity", 75) / 100.0, STORE.getInt("tts_style", 0) / 100.0, STORE.getBoolean("tts_speaker_boost", true));
            VoiceDialog.TtsSetup setup = new VoiceDialog.TtsSetup(models, mi, STORE.get("tts_text", ""), STORE.getInt("tts_speed", 100) / 100.0,
                STORE.getInt("tts_clone", 0) / 100.0, storedEffects());
            com.bitwig.flt.document.core.master.CmH project = null;
            try {
                project = track.cc_();
            } catch (Throwable t) {
                log("no project", t);
            }
            VoiceDialog d = new VoiceDialog(voices, STORE.get("tts_voice_id", STORE.get("voice_id", "")), mi, false, last, Double.NaN, "",
                STORE.getBoolean("show_default_voices", false), project, c -> {
                    keep(models, c);
                    speak(track, start, models.get(c.model()), c);
                }, setup);
            d.onRemember = c -> keep(models, c);
            d.open(widget);
            log("tts dialog opened");
        } catch (Throwable t) {
            log("the text to speech window failed", t);
            Ui.error(TITLE, "The window couldn't open: " + t);
        }
    }

    /** The window's choices, for the next opening (OK, and Cancel too). */
    private static void keep(List<ElevenLabs.TtsModel> models, VoiceDialog.Choices c) {
        STORE.put("tts_voice_id", c.voice().id());
        STORE.put("tts_model_id", models.get(c.model()).id());
        STORE.put("tts_text", c.text());
        STORE.putInt("tts_stability", (int) Math.round(c.settings().stability() * 100));
        STORE.putInt("tts_similarity", (int) Math.round(c.settings().similarity() * 100));
        STORE.putInt("tts_style", (int) Math.round(c.settings().style() * 100));
        STORE.putBoolean("tts_speaker_boost", c.settings().speakerBoost());
        STORE.putInt("tts_speed", (int) Math.round(c.speed() * 100));
        STORE.putInt("tts_clone", (int) Math.round(c.cloneStrength() * 100));
        ElevenLabs.Effects fx = c.effects() == null ? ElevenLabs.Effects.NONE : c.effects();
        STORE.put("tts_fx_filter", fx.filter() == null ? "" : fx.filter());
        STORE.put("tts_fx_environment", fx.environment() == null ? "" : fx.environment());
        STORE.put("tts_fx_noise", fx.noise() == null ? "" : fx.noise());
        STORE.putInt("tts_fx_distance", (int) Math.round(fx.distance() * 100));
        STORE.flush();
    }

    private static ElevenLabs.Effects storedEffects() {
        return new ElevenLabs.Effects(orNull(STORE.get("tts_fx_filter", "")), STORE.getInt("tts_fx_distance", 0) / 100.0,
            orNull(STORE.get("tts_fx_environment", "")), orNull(STORE.get("tts_fx_noise", "")));
    }

    private static String orNull(String s) {
        return s == null || s.isEmpty() ? null : s;
    }

    /** The speech in the background, then onto a new track below, from the selection's start. */
    private static void speak(sJU track, double start, ElevenLabs.TtsModel model, VoiceDialog.Choices c) {
        if (!VoiceChanger.BUSY.compareAndSet(false, true)) {
            Ui.toast("A voice change or speech is still running");
            return;
        }
        AtomicBoolean cancelled = new AtomicBoolean();
        Task task;
        try {
            task = Notifications.task("Speaking with " + c.voice().name(), () -> cancelled.set(true));
        } catch (Throwable t) {
            VoiceChanger.BUSY.set(false);
            log("could not open the task entry", t);
            Ui.toast("Couldn't start: " + t);
            return;
        }
        VoiceChanger.background("speak", () -> {
            try {
                task.status("Speaking with " + c.voice().name());
                task.progressUnknown();
                File projectDir = null;
                try {
                    projectDir = track.cc_().PJ3().beI();
                } catch (Throwable t) {
                    log("could not find the project's folder", t);
                }
                String name = "TTS " + firstWords(c.text());
                Clip named = new Clip(null, 0, 0, start, start, name, track, 1, projectDir, "", null, List.of());
                Spoken s = request(named, model, c, cancelled);
                if (cancelled.get()) throw new ElevenLabs.Cancelled();
                // Its length in beats from the selection's start, through the project's tempo map
                double end = start;
                if (Double.isFinite(s.seconds())) {
                    double sec = s.seconds();
                    end = VoiceChanger.onUi(() -> endBeat(track, start, sec));
                }
                Clip at = new Clip(null, 0, s.seconds(), start, end, name, track, 1, projectDir, "", null, List.of());
                log(String.format("tts: %s, %.3f s, %.4f..%.4f beats", s.file().getFileName(), s.seconds(), start, end));
                task.status("Adding the clip");
                if (end > start) {
                    VoiceChanger.place(at, s.file(), new java.util.IdentityHashMap<>());
                } else {
                    // An MP3 result (no PCM on the plan): its length isn't read here, so it is inserted as Bitwig drops it
                    java.util.Set<Object> before = VoiceChanger.onUi(() -> Insert.audioTrack(track, start, s.file()));
                    log("tts: inserted without fitting (" + before.size() + " tracks before)");
                }
                Ui.info(TITLE, "Added \"" + s.file().getFileName() + "\" on a new track below."
                    + "\nUndo removes it step by step."
                    + "\nFiles: " + s.file().getParent());
            } catch (ElevenLabs.Cancelled e) {
                log("tts cancelled");
                Ui.toast(TITLE + " cancelled");
            } catch (Throwable t) {
                log("text to speech failed", t);
                String m = t.getMessage();
                Ui.error(TITLE + " failed", m == null || m.isBlank() ? t.getClass().getSimpleName() : m);
            } finally {
                try {
                    task.finish();
                } catch (Throwable ignored) { }
                VoiceChanger.BUSY.set(false);
            }
        });
    }

    /** The beat at which {@code seconds} of audio from {@code start} ends, through the tempo map. */
    private static double endBeat(sJU track, double start, double seconds) {
        try {
            bitwig.obf.eg tempo = track.cc_().qtY().DYQ().lY_();
            return tempo.Gef(tempo.beI(start) + seconds); // beats → seconds, + the length, → beats
        } catch (Throwable t) {
            log("no tempo map", t);
            return start;
        }
    }

    record Spoken(Path file, double seconds) { }

    static final String[] STEREO_FORMATS = {"wav_48000", "wav_44100", "mp3_44100_192", "mp3_44100_128"};

    /** Asks ElevenLabs, trying the best output format the plan allows first; writes the result. */
    private static Spoken request(Clip named, ElevenLabs.TtsModel model, VoiceDialog.Choices c, AtomicBoolean cancelled) throws Exception {
        ElevenLabs.Effects fx = c.effects();
        boolean stereo = fx != null && fx.stereo();
        // Reverb and pan are stereo, which ElevenLabs refuses as pcm_*: ask for a WAV file instead
        String[] formats = stereo ? STEREO_FORMATS : VoiceChanger.FORMATS;
        String formatKey = stereo ? "tts_stereo_format" : "tts_output_format";
        String first = STORE.get(formatKey, formats[0]);
        int from = 0;
        for (int i = 0; i < formats.length; i++) if (formats[i].equals(first)) from = i;
        ElevenLabs.ApiException last = null;
        String voiceId = c.voice().id();
        boolean added = false;
        for (int i = from; i < formats.length; i++) {
            String fmt = formats[i];
            long t0 = System.currentTimeMillis();
            byte[] audio;
            try {
                audio = ElevenLabs.speak(VoiceChanger.key(), voiceId, model.id(), c.text(),
                    ElevenLabs.ttsSettings(model, c.settings(), c.speed(), c.cloneStrength()), fx, fmt, cancelled::get);
            } catch (ElevenLabs.ApiException e) {
                log("tts " + fmt + " → " + e.status + " " + e.body);
                if (c.voice().shared() && !added && VoiceChanger.voiceRefused(e)) {
                    added = true;
                    voiceId = ElevenLabs.addShared(VoiceChanger.key(), c.voice());
                    log("added " + c.voice().name() + " to My Voices to use it (" + voiceId + ")");
                    Ui.later(() -> Ui.toast("Added " + c.voice().name() + " to My Voices: ElevenLabs needs it there to use it"));
                    STORE.put("voices", "");
                    i--;
                    continue;
                }
                if (e.formatRefused() && i + 1 < formats.length) {
                    last = e;
                    continue;
                }
                throw e;
            }
            log("tts " + fmt + " → " + audio.length + " bytes in " + (System.currentTimeMillis() - t0) + " ms, model " + model.id());
            if (audio.length < 64) throw new IllegalStateException("ElevenLabs sent back no audio");
            STORE.put(formatKey, fmt);
            STORE.flush();
            boolean pcm = fmt.startsWith("pcm_"), wav = fmt.startsWith("wav_");
            Path out = VoiceChanger.target(named, c.voice().name(), pcm || wav ? "wav" : "mp3");
            double seconds = Double.NaN;
            if (wav) {
                seconds = Audio.fixWavHeader(audio); // a whole WAV file: its length from its header
                Files.write(out, audio);
            } else if (pcm) {
                float rate = Float.parseFloat(fmt.substring(4));
                Audio.writeWav(audio, rate, out);
                seconds = audio.length / 2.0 / rate;
            } else {
                Files.write(out, audio);
            }
            log("wrote " + out);
            return new Spoken(out, seconds);
        }
        throw last != null ? last : new IllegalStateException("no output format worked");
    }

    /** The first few words of the text, for the file and clip name. */
    static String firstWords(String text) {
        String t = text.strip().replaceAll("\\s+", " ");
        if (t.length() <= 32) return t;
        int cut = t.lastIndexOf(' ', 32);
        return t.substring(0, cut > 12 ? cut : 32) + "…";
    }
}
