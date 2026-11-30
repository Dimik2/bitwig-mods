package io.github.badwor7h.elevenlabs;

import bml.actions.ActionContext;
import bml.api.Bml;
import bml.api.Settings;
import bml.notifications.Notifications;
import bml.notifications.Task;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;

/**
 * ElevenLabs Voice Changer. Right-click an arranger audio clip > ElevenLabs Voice Changer…: the part of the file the clip plays goes to ElevenLabs' Voice Changer, in the voice chosen,
 * and the result comes back as a new audio track below, starting where the clip's audio starts.
 */
public final class VoiceChanger {
    static final String ID = "elevenlabs-integration";
    static final String VERSION = "1.0.0";
    static final String TITLE = "ElevenLabs Voice Changer";
    static final Bml.Mod MOD = Bml.mod(ID);
    static final Settings STORE = MOD.settings();
    static { carryOverSettings(); } // before any part reads a setting

    static final String[] FORMATS = {"pcm_48000", "pcm_44100", "mp3_44100_192", "mp3_44100_128"};

    static final AtomicBoolean BUSY = new AtomicBoolean();

    private VoiceChanger() { }

    static void log(String s) {
        MOD.log(s);
    }

    static void log(String s, Throwable t) {
        MOD.log(s, t);
    }

    /**
     * Until 1.0.0 the mod's ID was elevenlabs-voice-changer: its API key and part ticks are copied
     * over once, so an update doesn't ask for the key again.
     */
    static void carryOverSettings() {
        try {
            if (STORE.getBoolean("carried_over", false)) return;
            bml.api.Settings old = Bml.mod("elevenlabs-voice-changer").settings();
            if (STORE.get("api_key", "").isEmpty()) STORE.put("api_key", old.get("api_key", ""));
            for (String k : new String[] {"enable_voice_changer", "enable_text_to_speech", "enable_sound_effects"})
                STORE.putBoolean(k, old.getBoolean(k, true));
            STORE.putBoolean("carried_over", true);
            STORE.flush();
        } catch (Throwable t) {
            log("settings from elevenlabs-voice-changer not carried over", t);
        }
    }

    static String key() {
        return STORE.get("api_key", "").strip();
    }

    // ---- the voice list, cached in the mod's settings as "id \t name \t category \t language" lines ----

    static List<ElevenLabs.Voice> cachedVoices() {
        return parse(STORE.get("voices", ""));
    }

    private static List<ElevenLabs.Voice> parse(String text) {
        List<ElevenLabs.Voice> out = new ArrayList<>();
        for (String line : text.split("\n")) {
            String[] p = line.split("\t", -1);
            // Only the current format (15 columns): an older cache lacks the language codes the
            // Languages filter needs, so it's refetched
            if (p.length >= 15 && !p[0].isEmpty()) out.add(new ElevenLabs.Voice(p[0], p[1], p[2], p[3], p[4], p[5], p[6], p[7],
                p.length >= 17 ? p[15] : "", p[8], p.length >= 17 ? longOr(p[16]) : -1, longOr(p[9]), Math.max(0, longOr(p[10])), p[11], dblOr(p[12], 1), dblOr(p[13], -1), p[14]));
        }
        return out;
    }

    private static double dblOr(String s, double or) {
        try { return Double.parseDouble(s.strip()); } catch (RuntimeException e) { return or; }
    }

    private static long longOr(String s) {
        try { return Long.parseLong(s.strip()); } catch (RuntimeException e) { return -1; }
    }

    static void cache(List<ElevenLabs.Voice> voices) {
        STORE.put("voices", serialize(voices));
        STORE.flush();
    }

    /** Explore's first page as it was last shown, under the search it was for (opens without a wait). */
    static void cacheExplore(String signature, long total, List<ElevenLabs.Voice> voices) {
        STORE.put("explore_cache", signature.replace('\n', ' ') + "\n" + total + "\n" + serialize(voices));
        STORE.flush();
    }

    /** The cached Explore page if it was for this search, else null; [0] is the total. */
    static Object[] cachedExplore(String signature) {
        String s = STORE.get("explore_cache", "");
        String[] parts = s.split("\n", 3);
        if (parts.length < 3 || !parts[0].equals(signature.replace('\n', ' '))) return null;
        List<ElevenLabs.Voice> v = parse(parts[2]);
        return v.isEmpty() ? null : new Object[] {longOr(parts[1]), v};
    }

    private static String serialize(List<ElevenLabs.Voice> voices) {
        StringBuilder b = new StringBuilder();
        for (ElevenLabs.Voice v : voices)
            b.append(v.id()).append('\t').append(v.name().replace('\t', ' ').replace('\n', ' ')).append('\t').append(v.category()).append('\t').append(v.language()).append('\t').append(v.previewUrl())
                .append('\t').append(ElevenLabs.clean(v.description())).append('\t').append(v.accent()).append('\t').append(v.gender())
                .append('\t').append(v.age()).append('\t').append(v.cloned()).append('\t').append(v.dateUnix()).append('\t').append(v.sharedFrom())
                .append('\t').append(v.rate()).append('\t').append(v.fiatRate()).append('\t').append(v.langs())
                .append('\t').append(v.ownerId()).append('\t').append(v.used()).append('\n'); // 16–17: Explore's (0.12.5)
        return b.toString();
    }

    static void background(String name, Runnable r) {
        Thread t = new Thread(() -> {
            try {
                r.run();
            } catch (Throwable e) {
                log(name + " failed", e);
            }
        }, "BML-ElevenLabs-" + name);
        t.setDaemon(true);
        t.start();
    }

    // ---- actions ----

    private static final java.util.concurrent.atomic.AtomicLong KEY_EDIT = new java.util.concurrent.atomic.AtomicLong();

    /**
     * The key typed in Settings: kept at once, and checked with ElevenLabs (which also loads the voice
     * list) a second after the last edit, so typing or pasting gives one notification, not one per key.
     */
    static void setKey(String k) {
        STORE.put("api_key", k);
        STORE.put("voices", "");
        STORE.flush();
        long edit = KEY_EDIT.incrementAndGet();
        if (k.isEmpty()) {
            log("API key cleared");
            return;
        }
        background("check-key", () -> {
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                return;
            }
            if (KEY_EDIT.get() != edit || !k.equals(key())) return; // edited again meanwhile
            log("API key set (" + (k.length() > 6 ? k.substring(0, 6) : "") + "…), checking");
            try {
                List<ElevenLabs.Voice> voices = ElevenLabs.voices(k);
                if (!k.equals(key())) return;
                cache(voices);
                Ui.toast("ElevenLabs API key works: " + countText(voices));
            } catch (ElevenLabs.ApiException e) {
                Ui.toast(e.getMessage());
            } catch (Exception e) {
                log("checking the key failed", e);
                Ui.toast("Couldn't reach ElevenLabs to check the key: " + e.getClass().getSimpleName());
            }
        });
    }

    /** The voice list from ElevenLabs, kept for next time. Off the UI thread. */
    static List<ElevenLabs.Voice> fetchVoices() throws Exception {
        List<ElevenLabs.Voice> v = ElevenLabs.voices(key());
        cache(v);
        refreshModels(key());
        return v;
    }

    // ---- models: ElevenLabs' own list, so new voice-changer models appear without a new build ----

    /** The last fetched list ({id, name}), or the two known models before the first fetch. */
    static List<String[]> models() {
        List<String[]> out = new ArrayList<>();
        for (String line : STORE.get("models", "").split("\n")) {
            String[] p = line.split("\t", -1);
            // before 0.12.5 only id and name were kept: then Style and Speaker boost show
            if (p.length >= 2 && !p[0].isEmpty())
                out.add(new String[] {p[0], p[1], p.length >= 4 ? p[2] : "1", p.length >= 4 ? p[3] : "1"});
        }
        if (out.isEmpty()) {
            out.add(new String[] {"eleven_multilingual_sts_v2", "Eleven Multilingual v2", "1", "1"});
            out.add(new String[] {"eleven_english_sts_v2", "Eleven English v2", "1", "1"});
        }
        return out;
    }

    /** Fetches the models and keeps them for the next opening. Never throws. */
    static void refreshModels(String k) {
        refreshTtsModels(k);
        refreshEffects(k);
        try {
            List<String[]> m = ElevenLabs.voiceModels(k);
            if (m.isEmpty()) {
                log("models: ElevenLabs listed no voice-changer models; keeping the last list");
                return;
            }
            StringBuilder b = new StringBuilder();
            for (String[] x : m) b.append(x[0]).append('\t').append(x[1].replace('\t', ' ').replace('\n', ' '))
                .append('\t').append(x.length > 2 ? x[2] : "1").append('\t').append(x.length > 3 ? x[3] : "1").append('\n');
            STORE.put("models", b.toString());
            STORE.flush();
            StringBuilder names = new StringBuilder();
            for (String[] x : m) names.append(names.length() > 0 ? ", " : "").append(x[1]).append(" (").append(x[0])
                .append(", style ").append(x.length > 2 ? x[2] : "?").append(", boost ").append(x.length > 3 ? x[3] : "?").append(')');
            log("models: " + names);
        } catch (Exception e) {
            log("model list refresh failed", e);
        }
    }

    /** Text-to-speech models: the last fetched list, or Multilingual v2 before the first fetch. */
    static List<ElevenLabs.TtsModel> ttsModels() {
        List<ElevenLabs.TtsModel> out = new ArrayList<>();
        for (String line : STORE.get("tts_models", "").split("\n")) {
            String[] p = line.split("\t", -1);
            if (p.length >= 6 && !p[0].isEmpty())
                out.add(new ElevenLabs.TtsModel(p[0], p[1], dblOr(p[2], 1), "1".equals(p[3]), "1".equals(p[4]), (int) longOr(p[5])));
        }
        if (out.isEmpty()) out.add(new ElevenLabs.TtsModel("eleven_multilingual_v2", "Eleven Multilingual v2", 1, true, true, 10000));
        return out;
    }

    static void refreshTtsModels(String k) {
        try {
            List<ElevenLabs.TtsModel> m = ElevenLabs.ttsModels(k);
            if (m.isEmpty()) return;
            StringBuilder b = new StringBuilder();
            StringBuilder names = new StringBuilder();
            for (ElevenLabs.TtsModel x : m) {
                b.append(x.id()).append('\t').append(x.name().replace('\t', ' ').replace('\n', ' ')).append('\t').append(x.costPerChar())
                    .append('\t').append(x.style() ? "1" : "0").append('\t').append(x.boost() ? "1" : "0").append('\t').append(x.maxChars()).append('\n');
                names.append(names.length() > 0 ? ", " : "").append(x.name()).append(" (").append(x.id()).append(String.format(" ×%s, max %d)", x.costPerChar(), x.maxChars()));
            }
            STORE.put("tts_models", b.toString());
            STORE.flush();
            log("tts models: " + names);
        } catch (Exception e) {
            log("tts model list refresh failed", e);
        }
    }

    /**
     * The audio effects catalog: the last fetched list, or the IDs ElevenLabs' docs named (2026-11)
     * before the first fetch.
     */
    static List<ElevenLabs.Effect> effects() {
        List<ElevenLabs.Effect> out = new ArrayList<>();
        for (String line : STORE.get("fx_catalog", "").split("\n")) {
            String[] p = line.split("\t", -1);
            if (p.length >= 4 && !p[1].isEmpty()) out.add(new ElevenLabs.Effect(p[0], p[1], p[2], p[3]));
        }
        if (out.isEmpty()) {
            for (String id : new String[] {"phone", "low_quality_phone", "bright_phone", "cheap_microphone", "old_radio", "robot"})
                out.add(new ElevenLabs.Effect("filter", id, pretty(id), ""));
            for (String id : new String[] {"small_room", "big_room", "hall", "tunnel", "street", "valley", "forest"})
                out.add(new ElevenLabs.Effect("environment", id, pretty(id), ""));
            for (String id : new String[] {"cafe", "keyboard"})
                out.add(new ElevenLabs.Effect("noise", id, pretty(id), ""));
        }
        return out;
    }

    private static String pretty(String id) {
        String t = id.replace('_', ' ');
        return Character.toUpperCase(t.charAt(0)) + t.substring(1);
    }

    static void refreshEffects(String k) {
        try {
            List<ElevenLabs.Effect> fx = ElevenLabs.effectsCatalog(k);
            if (fx.isEmpty()) return;
            StringBuilder b = new StringBuilder();
            StringBuilder names = new StringBuilder();
            for (ElevenLabs.Effect e : fx) {
                b.append(e.kind()).append('\t').append(e.id()).append('\t').append(clean(e.name())).append('\t').append(clean(e.description())).append('\n');
                names.append(names.length() > 0 ? ", " : "").append(e.kind()).append(':').append(e.id());
            }
            STORE.put("fx_catalog", b.toString());
            STORE.flush();
            log("effects: " + names);
        } catch (Exception e) {
            log("effects catalog refresh failed", e);
        }
    }

    private static String clean(String s) {
        return s.replace('\t', ' ').replace('\n', ' ');
    }

    /** Puts the known models into the dialog's dropdown and returns the index of the stored one. */
    private static int useModels() {
        List<String[]> m = models();
        String[] ids = new String[m.size()], names = new String[m.size()];
        boolean[] style = new boolean[m.size()], boost = new boolean[m.size()];
        for (int i = 0; i < m.size(); i++) {
            ids[i] = m.get(i)[0];
            names[i] = m.get(i)[1];
            style[i] = !"0".equals(m.get(i)[2]);
            boost[i] = !"0".equals(m.get(i)[3]);
        }
        VoiceDialog.MODEL_STYLE = style;
        VoiceDialog.MODEL_BOOST = boost;
        VoiceDialog.MODEL_IDS = ids;
        VoiceDialog.MODELS = names;
        String id = STORE.get("model_id", "");
        if (id.isEmpty()) { // before 0.9.25 the model was kept as an index into the two known models
            int old = STORE.getInt("model", 0);
            id = old == 1 ? "eleven_english_sts_v2" : "eleven_multilingual_sts_v2";
        }
        for (int i = 0; i < ids.length; i++) if (ids[i].equals(id)) return i;
        return 0; // a model ElevenLabs no longer lists: the first one
    }

    static void inBackground(String name, Runnable r) {
        background(name, r);
    }

    private static void askForKey() {
        Ui.toast("Set your ElevenLabs API key first: Settings > Mods > ElevenLabs Integration");
    }

    /** ElevenLabs Voice Changer…: the dialog, then the conversion in the background. Bitwig's UI thread. */
    static void run(ActionContext context) {
        List<Clip> clips = Clip.all(context);
        if (clips.isEmpty()) {
            Ui.toast(TITLE + " works on audio clips that each play one audio file");
            return;
        }
        for (Clip clip : clips) log("clip " + clip.source() + ": " + clip.note());
        String k = key();
        if (k.isEmpty()) {
            askForKey();
            return;
        }
        if (BUSY.get()) {
            Ui.toast("A voice change is still running; wait for it, or cancel it in the notification centre");
            return;
        }
        Object widget = context.widget();
        List<ElevenLabs.Voice> cached = cachedVoices();
        if (!cached.isEmpty()) {
            openDialog(clips, cached, widget);
            background("voices", () -> { // keep the list fresh for next time
                try {
                    cache(ElevenLabs.voices(k));
                } catch (Exception e) {
                    log("voice list refresh failed", e);
                }
                refreshModels(k);
            });
            return;
        }
        Ui.toast("Getting your ElevenLabs voices…");
        background("voices", () -> {
            try {
                List<ElevenLabs.Voice> v = ElevenLabs.voices(k);
                cache(v);
                refreshModels(k);
                if (v.isEmpty()) {
                    Ui.toast("Your ElevenLabs account has no voices");
                    return;
                }
                Ui.later(() -> openDialog(clips, v, widget));
            } catch (Exception e) {
                log("voice list failed", e);
                Ui.toast("Couldn't get the voice list: " + e.getMessage());
            }
        });
    }

    private static void openDialog(List<Clip> clips, List<ElevenLabs.Voice> voices, Object widget) {
        try {
            openDialogUnsafe(clips, voices, widget);
        } catch (Throwable t) {
            log("the dialog failed", t);
            Ui.error(TITLE, "The window couldn't open: " + t);
        }
    }

    private static void openDialogUnsafe(List<Clip> clips, List<ElevenLabs.Voice> voices, Object widget) {
        // Several clips: their lengths and costs add up (each is its own ElevenLabs request, so
        // each is rounded up on its own)
        double seconds = 0;
        long credits = 0;
        String fileNote = null;
        for (Clip clip : clips) {
            if (!Audio.readable(clip.source())) {
                if (clip.source().length() > Audio.MAX_BYTES) {
                    Ui.error(TITLE, "This " + Audio.ext(clip.source()) + " file is over 50 MB, the most ElevenLabs takes. Bounce the clip to WAV first.");
                    return;
                }
                seconds = Double.NaN;
                fileNote = "Whole " + Audio.ext(clip.source()) + " file";
                continue;
            }
            double s = Math.max(0, clip.seconds());
            if (s > Audio.MAX_SECONDS + 0.01) {
                Ui.error(TITLE, String.format("A clip is %.0f s long. ElevenLabs takes up to 5 minutes at a time: split it first.", s));
                return;
            }
            seconds += s;
            credits += Audio.credits(s);
        }
        if (fileNote == null) fileNote = "";
        Clip clip = clips.get(0);
        ElevenLabs.Settings last = new ElevenLabs.Settings(STORE.getInt("stability", 50) / 100.0,
            STORE.getInt("similarity", 75) / 100.0, STORE.getInt("style", 0) / 100.0, STORE.getBoolean("speaker_boost", true));
        int modelIndex = useModels();
        VoiceDialog d = new VoiceDialog(voices, STORE.get("voice_id", ""), modelIndex,
            STORE.getBoolean("remove_noise", false), last, seconds, fileNote, STORE.getBoolean("show_default_voices", false), project(clip), c -> {
                STORE.put("voice_id", c.voice().id());
                STORE.putInt("model", c.model());
                STORE.put("model_id", VoiceDialog.MODEL_IDS[c.model()]);
                STORE.putBoolean("remove_noise", c.removeNoise());
                STORE.putInt("stability", (int) Math.round(c.settings().stability() * 100));
                STORE.putInt("similarity", (int) Math.round(c.settings().similarity() * 100));
                STORE.putInt("style", (int) Math.round(c.settings().style() * 100));
                STORE.putBoolean("speaker_boost", c.settings().speakerBoost());
                STORE.flush();
                start(clips, c);
            });
        d.clips(clips.size(), credits);
        try {
            d.open(widget);
            log("dialog opened");
        } catch (Throwable t) {
            log("the dialog failed to open", t);
            Ui.error(TITLE, "The window couldn't open: " + t);
        }
    }

    // ---- the conversion ----

    private static void start(List<Clip> clips, VoiceDialog.Choices c) {
        if (!BUSY.compareAndSet(false, true)) {
            Ui.toast("A voice change is still running");
            return;
        }
        AtomicBoolean cancelled = new AtomicBoolean();
        Task task;
        try {
            task = Notifications.task("Changing voice to " + c.voice().name(), () -> cancelled.set(true));
        } catch (Throwable t) {
            BUSY.set(false);
            log("could not open the task entry", t);
            Ui.toast("Couldn't start: " + t);
            return;
        }
        background("convert", () -> {
            Path tmp = null;
            // One new track below each source track; a second clip from the same track goes on that
            // same new track, at its own place
            java.util.Map<Object, sJULane> added = new java.util.IdentityHashMap<>();
            List<Path> outs = new ArrayList<>();
            VoiceDialog.Choices choice = c;
            try {
                tmp = Files.createTempDirectory("elevenlabs-vc");
                int n = clips.size();
                for (int i = 0; i < n; i++) {
                    Clip clip = clips.get(i);
                    String of = n > 1 ? " (" + (i + 1) + " of " + n + ")" : "";
                    task.status("Preparing the audio" + of);
                    if (n > 1) task.progress(i / (double) n);
                    Audio.Upload up = Audio.prepare(clip, tmp);
                    log("upload " + up.file() + " (" + Files.size(up.file()) + " bytes): " + up.note());
                    if (cancelled.get()) throw new ElevenLabs.Cancelled();
                    task.status("Converting with " + choice.voice().name() + of);
                    if (n == 1) task.progressUnknown();
                    Converted r = convert(clip, choice, up, cancelled);
                    choice = r.choices(); // an Explore voice added on the first clip is used by its ID afterwards
                    Path out = r.file();
                    outs.add(out);
                    if (cancelled.get()) throw new ElevenLabs.Cancelled();
                    task.status("Adding the clip" + of);
                    place(clip, out, added);
                }
                String what = outs.size() == 1
                    ? "Added \"" + outs.get(0).getFileName() + "\" on a new track below."
                    : "Added " + outs.size() + " clips on new tracks below their originals.";
                Ui.info(TITLE, what
                    + "\nThe original" + (outs.size() == 1 ? " is" : "s are") + " unchanged."
                    + "\nUndo removes " + (outs.size() == 1 ? "it" : "them") + " step by step."
                    + "\nFiles: " + outs.get(0).getParent());
            } catch (ElevenLabs.Cancelled e) {
                log("cancelled");
                Ui.toast(TITLE + " cancelled" + (outs.isEmpty() ? "" : "; " + outs.size() + " clip(s) were already added"));
            } catch (Throwable t) {
                log("voice change failed", t);
                String m = t.getMessage();
                Ui.error(TITLE + " failed", (m == null || m.isBlank() ? t.getClass().getSimpleName() : m)
                    + (outs.isEmpty() ? "" : " (" + outs.size() + " clip(s) were already added)"));
            } finally {
                try {
                    task.finish();
                } catch (Throwable ignored) { }
                BUSY.set(false);
                deleteQuietly(tmp);
            }
        });
    }

    /** The new track made for a source track, and its lane. */
    record sJULane(com.bitwig.flt.document.core.master.sJU track, bitwig.obf.spA lane) { }

    /** The result of a conversion: the file, and the choices with the voice ID that worked. */
    private record Converted(Path file, VoiceDialog.Choices choices) { }

    /**
     * Puts one result where its original is: on a new track below the original's track (the first
     * from that track), or on the new track already made for it; then fits it (length, tempo, loop).
     */
    static void place(Clip clip, Path out, java.util.Map<Object, sJULane> added) throws Exception {
        sJULane target = added.get(clip.track());
        bitwig.obf.DyF ev = null;
        bitwig.obf.spA lane = null;
        if (target == null) {
            java.util.Set<Object> before = onUi(() -> Insert.audioTrack(clip.track(), clip.startBeat(), out));
            for (int i = 0; i < 30 && ev == null; i++) { // Bitwig may add the track a moment later
                Thread.sleep(100);
                com.bitwig.flt.document.core.master.sJU t = onUi(() -> Insert.addedTrack(clip.track(), before));
                if (t == null) continue;
                lane = t.bU_();
                bitwig.obf.spA l = lane;
                ev = onUi(() -> Insert.addedEvent(l, java.util.Set.of()));
                if (ev != null) added.put(clip.track(), new sJULane(t, lane));
            }
        } else {
            lane = target.lane();
            bitwig.obf.spA l = lane;
            java.util.Set<Object> before = onUi(() -> Insert.onLane(l, clip.startBeat(), out));
            for (int i = 0; i < 30 && ev == null; i++) {
                Thread.sleep(100);
                ev = onUi(() -> Insert.addedEvent(l, before));
            }
        }
        if (ev == null) {
            log("fit: the new clip wasn't found");
            return;
        }
        bitwig.obf.DyF e = ev;
        bitwig.obf.spA l = lane;
        try {
            log("fit: " + onUi(() -> Insert.fit(e, l, clip.track(), clip)));
        } catch (Throwable t) {
            log("fitting the new clip failed", t);
        }
    }

    /** Converts, trying the best output format the plan allows first; writes the result next to the source. */
    private static Converted convert(Clip clip, VoiceDialog.Choices c, Audio.Upload up, AtomicBoolean cancelled) throws Exception {
        String model = VoiceDialog.MODEL_IDS[c.model()];
        int first = Math.max(0, indexOf(FORMATS, STORE.get("output_format", FORMATS[0])));
        ElevenLabs.ApiException last = null;
        String voiceId = c.voice().id();
        boolean added = false;
        for (int i = first; i < FORMATS.length; i++) {
            String fmt = FORMATS[i];
            long t0 = System.currentTimeMillis();
            byte[] audio;
            try {
                audio = ElevenLabs.convert(key(), voiceId, model, c.removeNoise(), c.settings(), up.file(), fmt, cancelled::get);
            } catch (ElevenLabs.ApiException e) {
                log("convert " + fmt + " → " + e.status + " " + e.body);
                // An Explore voice used without adding it first: if ElevenLabs refuses the voice, add it
                // to My Voices once and try again
                if (c.voice().shared() && !added && voiceRefused(e)) {
                    added = true;
                    voiceId = ElevenLabs.addShared(key(), c.voice());
                    log("added " + c.voice().name() + " to My Voices to use it (" + voiceId + ")");
                    Ui.later(() -> Ui.toast("Added " + c.voice().name() + " to My Voices: ElevenLabs needs it there to use it"));
                    STORE.put("voices", ""); // the cached list is out of date
                    i--;
                    continue;
                }
                if (e.formatRefused() && i + 1 < FORMATS.length) {
                    last = e;
                    continue;
                }
                throw e;
            }
            log("convert " + fmt + " → " + audio.length + " bytes in " + (System.currentTimeMillis() - t0) + " ms, model " + model);
            if (audio.length < 64) throw new IllegalStateException("ElevenLabs sent back no audio");
            STORE.put("output_format", fmt);
            STORE.flush();
            boolean pcm = fmt.startsWith("pcm_");
            Path out = target(clip, c.voice().name(), pcm ? "wav" : "mp3");
            if (pcm) {
                // Exactly as long as what was sent (ElevenLabs' result can be a little longer or shorter)
                double sec = up.seconds();
                Audio.writeFittedWav(audio, (int) Float.parseFloat(fmt.substring(4)), sec, out);
                log(String.format("result fitted to %.3f s (ElevenLabs sent %.3f s)",
                    sec, audio.length / 2.0 / Float.parseFloat(fmt.substring(4))));
            }
            else Files.write(out, audio);
            log("wrote " + out + (pcm ? String.format(" (%.3f s)", Audio.seconds(out)) : ""));
            VoiceDialog.Choices used = voiceId.equals(c.voice().id()) ? c : c.withVoiceId(voiceId);
            return new Converted(out, used);
        }
        throw last != null ? last : new IllegalStateException("no output format worked");
    }

    /** ElevenLabs refused the voice itself (not found or not allowed), not the audio or the format. */
    static boolean voiceRefused(ElevenLabs.ApiException e) {
        String b = e.body.toLowerCase(java.util.Locale.ROOT);
        return (e.status == 400 || e.status == 401 || e.status == 403 || e.status == 404 || e.status == 422)
            && b.contains("voice") && !b.contains("output_format") && !b.contains("api key") && !b.contains("api_key");
    }

    /** "<clip> - <voice>.wav" in the project's samples folder (Bitwig's temp project folder while unsaved), else ~/Music. */
    static Path target(Clip clip, String voiceName, String ext) throws IOException {
        String base = Audio.safeName(clip.name()) + " - " + Audio.safeName(voiceName);
        List<Path> dirs = new ArrayList<>();
        if (clip.projectDir() != null) dirs.add(clip.projectDir().toPath().resolve("samples"));
        dirs.add(Path.of(System.getProperty("user.home"), "Music", "ElevenLabs Voice Changer"));
        IOException failed = null;
        for (Path d : dirs) {
            try {
                Files.createDirectories(d);
                if (!Files.isWritable(d)) continue;
                for (int n = 1; n < 1000; n++) {
                    Path p = d.resolve(base + (n == 1 ? "" : " " + n) + "." + ext);
                    if (!Files.exists(p)) return p;
                }
            } catch (IOException e) {
                failed = e;
            }
        }
        throw failed != null ? failed : new IOException("no folder to write the result to");
    }

    static <T> T onUi(java.util.function.Supplier<T> action) throws Exception {
        CompletableFuture<T> f = new CompletableFuture<>();
        Ui.later(() -> {
            try {
                f.complete(action.get());
            } catch (Throwable t) {
                f.completeExceptionally(t);
            }
        });
        try {
            return f.get(60, TimeUnit.SECONDS);
        } catch (java.util.concurrent.ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof Exception ex) throw ex;
            throw new IllegalStateException(cause);
        }
    }

    static com.bitwig.flt.document.core.master.CmH project(Clip clip) {
        try {
            return clip.track().cc_();
        } catch (Throwable t) {
            log("no project", t);
            return null;
        }
    }

    private static int indexOf(String[] a, String v) {
        for (int i = 0; i < a.length; i++) if (a[i].equals(v)) return i;
        return -1;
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

    /** "37 in My Voices, 27 ElevenLabs default voices": as the web's My Voices and the rest. */
    static String countText(java.util.List<ElevenLabs.Voice> voices) {
        int defaults = 0;
        for (ElevenLabs.Voice v : voices) if ("premade".equals(v.category())) defaults++;
        int own = voices.size() - defaults;
        return own + " in My Voices, " + defaults + " ElevenLabs default " + (defaults == 1 ? "voice" : "voices");
    }
}
