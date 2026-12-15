package io.github.badwor7h.elevenlabs;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

/**
 * ElevenLabs' REST API: the voice list and the Voice Changer. java.base only (HttpURLConnection):
 * Bitwig's Java runtime has no java.net.http. Call off the UI thread.
 */
final class ElevenLabs {
    static final String BASE = System.getProperty("vc.base", "https://api.elevenlabs.io");

    /** One voice of the account: its ID, name, category (premade, cloned, generated, professional) and languages. */
    record Voice(String id, String name, String category, String language, String previewUrl,
                 String description, String accent, String gender, String ownerId,
                 String age, long used, long cloned, long dateUnix, String sharedFrom, double rate, double fiatRate, String langs) {
        Voice(String id, String name, String category, String language, String previewUrl) {
            this(id, name, category, language, previewUrl, "", "", "", "", "", -1, -1, 0, "", 1, -1, "");
        }

        /** Does the voice speak any of these language codes ("en", "uk"…)? */
        boolean speaks(java.util.Set<String> codes) {
            for (String c : langs.split(",")) if (codes.contains(c)) return true;
            return false;
        }

        /** The credit multiplier ElevenLabs charges for this voice (1 unless its owner set a custom rate). */
        double multiplier() {
            return rate > 0 ? rate : 1;
        }

        /**
         * The voice's page on elevenlabs.io: a Library voice's share page (its owner and ID; also for
         * Library voices saved to My Voices), else My Voices.
         */
        String page() {
            if (!ownerId.isEmpty()) return "https://elevenlabs.io/app/voice-lab/share/" + ownerId + "/" + id;
            if (!sharedFrom.isEmpty()) return "https://elevenlabs.io/app/voice-lab/share/" + sharedFrom;
            return "https://elevenlabs.io/app/voice-lab";
        }

        /** From ElevenLabs' public Voice Library (Explore), not the account's own list. */
        boolean shared() {
            return !ownerId.isEmpty();
        }

        /** The same voice saved to My Voices under a new ID (no longer a Library voice). */
        Voice inMyVoices(String newId) {
            return new Voice(newId, name, category, language, previewUrl, description, accent, gender, "",
                age, used, cloned, dateUnix, sharedFrom, rate, fiatRate, langs);
        }

        /** The category as the list shows it. */
        String type() {
            return switch (category) {
                case "premade" -> "Default";
                case "cloned" -> "Cloned";
                case "professional" -> "Professional";
                case "generated" -> "Designed";
                case "famous" -> "Iconic";
                case "high_quality" -> "Studio";
                case "" -> "";
                default -> Character.toUpperCase(category.charAt(0)) + category.substring(1);
            };
        }

        boolean matches(String query) {
            if (query == null || query.isBlank()) return true;
            String hay = (name + " " + language + " " + type()).toLowerCase(java.util.Locale.ROOT);
            for (String w : query.toLowerCase(java.util.Locale.ROOT).trim().split("\\s+"))
                if (!hay.contains(w)) return false;
            return true;
        }
    }

    /** A failed request: its HTTP status and ElevenLabs' message. */
    static final class ApiException extends IOException {
        final int status;
        final String body;

        ApiException(int status, String body) {
            super(message(status, body));
            this.status = status;
            this.body = body == null ? "" : body;
        }

        /** ElevenLabs refused the output format for this plan (so a cheaper format may work). */
        boolean formatRefused() {
            String b = body.toLowerCase();
            return (status == 400 || status == 403 || status == 422)
                && (b.contains("output_format") || b.contains("format") || b.contains("tier") || b.contains("subscription"));
        }
    }

    static final class Cancelled extends IOException {
        Cancelled() { super("cancelled"); }
    }

    /** A finished request: its status and body. */
    record Reply(int status, byte[] body) {
        String text() {
            return new String(body, StandardCharsets.UTF_8);
        }
    }

    private ElevenLabs() { }

    /** The account's voices (its own, the premade ones and those added from the Voice Library), by name. */
    static List<Voice> voices(String key) throws IOException, InterruptedException {
        HttpURLConnection c = open(BASE + "/v1/voices?show_legacy=false", key, "GET", 30_000);
        c.setRequestProperty("Accept", "application/json");
        Reply r = finish(c);
        if (r.status() != 200) throw new ApiException(r.status(), r.text());
        return parseVoices(r.text());
    }

    /**
     * ElevenLabs' models that can change a voice (GET /v1/models, can_do_voice_conversion), as
     * {model_id, name} in the order ElevenLabs lists them.
     */
    static List<String[]> voiceModels(String key) throws IOException, InterruptedException {
        HttpURLConnection c = open(BASE + "/v1/models", key, "GET", 30_000);
        c.setRequestProperty("Accept", "application/json");
        Reply r = finish(c);
        if (r.status() != 200) throw new ApiException(r.status(), r.text());
        return parseModels(r.text());
    }

    static List<String[]> parseModels(String json) {
        List<String[]> out = new ArrayList<>();
        Object root = Json.parse(json);
        if (!(root instanceof List<?> list)) return out;
        for (Object m : list) {
            if (!(m instanceof Map<?, ?> mm) || !Boolean.TRUE.equals(mm.get("can_do_voice_conversion"))) continue;
            String id = Json.str(m, "model_id"), name = Json.str(m, "name").strip();
            // id, name, and whether it takes Style and Speaker boost ("1"/"0"), as for the TTS models
            if (!id.isEmpty()) out.add(new String[] {id, name.isEmpty() ? id : name,
                Boolean.FALSE.equals(mm.get("can_use_style")) ? "0" : "1", Boolean.FALSE.equals(mm.get("can_use_speaker_boost")) ? "0" : "1"});
        }
        return out;
    }

    static List<Voice> parseVoices(String json) {
        List<Voice> out = new ArrayList<>();
        Object root = Json.parse(json);
        if (!(root instanceof Map<?, ?> m) || !(m.get("voices") instanceof List<?> list)) return out;
        for (Object v : list) {
            String id = Json.str(v, "voice_id");
            String name = Json.str(v, "name").strip();
            if (id.isEmpty() || name.isEmpty()) continue;
            Object labels = v instanceof Map<?, ?> vm ? vm.get("labels") : null;
            Object sharing = v instanceof Map<?, ?> vm2 ? vm2.get("sharing") : null;
            out.add(new Voice(id, name, Json.str(v, "category"), languages(v), Json.str(v, "preview_url"),
                clean(Json.str(v, "description")), label(Json.str(labels, "accent")), label(Json.str(labels, "gender")), "",
                label(Json.str(labels, "age")), -1, num(sharing, "cloned_by_count"), Math.max(0, num(v, "created_at_unix")),
                sharedFrom(sharing), dbl(sharing, "rate"), dbl(sharing, "fiat_rate"), langCodes(v, "")));
        }
        out.sort((a, b) -> {
            int ca = a.category().equals("premade") ? 1 : 0, cb = b.category().equals("premade") ? 1 : 0;
            if (ca != cb) return ca - cb; // the account's own voices first, then the premade ones
            return a.name().compareToIgnoreCase(b.name());
        });
        return out;
    }

    /** One page of the public Voice Library and whether more pages exist. */
    record Page(List<Voice> voices, boolean hasMore, int total) { }


    /** "owner/voice" of the Library voice a My Voices voice was saved from, or "". */
    static String sharedFrom(Object sharing) {
        String owner = Json.str(sharing, "public_owner_id"), orig = Json.str(sharing, "original_voice_id");
        return owner.isEmpty() || orig.isEmpty() ? "" : owner + "/" + orig;
    }

    /** A decimal field of a JSON object, or -1. */
    static double dbl(Object obj, String key) {
        if (obj instanceof Map<?, ?> m && m.get(key) instanceof Number n) return n.doubleValue();
        return -1;
    }

    /** A number field of a JSON object, or -1. */
    static long num(Object obj, String key) {
        if (obj instanceof Map<?, ?> m && m.get(key) instanceof Number n) return n.longValue();
        return -1;
    }

    /**
     * A page of ElevenLabs' public Voice Library (Explore): {@code query} searched by ElevenLabs.
     * {@code filters} are extra query parameters (gender, age, category, min_notice_period_days, …).
     */
    static Page sharedVoices(String key, String query, String sort, int page, int pageSize, Map<String, String> filters) throws IOException {
        StringBuilder url = new StringBuilder(BASE + "/v1/shared-voices?page_size=" + pageSize + "&page=" + page
            + "&sort=" + URLEncoder.encode(sort, StandardCharsets.UTF_8));
        if (query != null && !query.isBlank()) url.append("&search=").append(URLEncoder.encode(query.strip(), StandardCharsets.UTF_8));
        if (filters != null)
            for (Map.Entry<String, String> f : filters.entrySet())
                url.append('&').append(URLEncoder.encode(f.getKey(), StandardCharsets.UTF_8)).append('=')
                   .append(URLEncoder.encode(f.getValue(), StandardCharsets.UTF_8));
        HttpURLConnection c = open(url.toString(), key, "GET", 30_000);
        c.setRequestProperty("Accept", "application/json");
        Reply r = finish(c);
        if (r.status() != 200) throw new ApiException(r.status(), r.text());
        return parseShared(r.text());
    }

    static Page parseShared(String json) {
        List<Voice> out = new ArrayList<>();
        Object root = Json.parse(json);
        boolean more = false;
        int total = 0;
        if (root instanceof Map<?, ?> m) {
            more = Boolean.TRUE.equals(m.get("has_more"));
            if (m.get("total_count") instanceof Number n) total = n.intValue();
            if (m.get("voices") instanceof List<?> list) {
                for (Object v : list) {
                    String id = Json.str(v, "voice_id"), name = Json.str(v, "name").strip(), owner = Json.str(v, "public_owner_id");
                    if (id.isEmpty() || name.isEmpty() || owner.isEmpty()) continue;
                    String lang = languages(v);
                    if (lang.isBlank()) lang = languageName(Json.str(v, "language"));
                    out.add(new Voice(id, name, Json.str(v, "category"), lang, Json.str(v, "preview_url"),
                        clean(Json.str(v, "description")), label(Json.str(v, "accent")), label(Json.str(v, "gender")), owner,
                        label(Json.str(v, "age")), num(v, "usage_character_count_1y"), num(v, "cloned_by_count"), Math.max(0, num(v, "date_unix")), "", dbl(v, "rate"), dbl(v, "fiat_rate"), langCodes(v, Json.str(v, "language"))));
                }
            }
        }
        return new Page(out, more, total);
    }

    /** Adds a Voice Library voice to the account's My Voices; returns its ID there. */
    static String addShared(String key, Voice v) throws IOException {
        HttpURLConnection c = open(BASE + "/v1/voices/add/" + URLEncoder.encode(v.ownerId(), StandardCharsets.UTF_8) + "/"
            + URLEncoder.encode(v.id(), StandardCharsets.UTF_8), key, "POST", 30_000);
        c.setRequestProperty("Accept", "application/json");
        c.setRequestProperty("Content-Type", "application/json");
        c.setDoOutput(true);
        byte[] body = ("{\"new_name\":" + Json.quote(v.name()) + "}").getBytes(StandardCharsets.UTF_8);
        try (OutputStream out = c.getOutputStream()) {
            out.write(body);
        }
        Reply r = finish(c);
        if (r.status() != 200) throw new ApiException(r.status(), r.text());
        String id = Json.str(Json.parse(r.text()), "voice_id");
        return id.isEmpty() ? v.id() : id;
    }

    /** "american" → "American", "middle_aged" → "Middle aged". */
    static String label(String s) {
        if (s == null || s.isBlank()) return "";
        String t = s.strip().replace('_', ' ').replace('-', ' ');
        return Character.toUpperCase(t.charAt(0)) + t.substring(1);
    }

    /** A description on one line, for a tooltip. */
    static String clean(String s) {
        return s == null ? "" : s.replace('\t', ' ').replace('\r', ' ').replace('\n', ' ').strip();
    }

    static String languageName(String code) {
        if (code == null || code.isBlank()) return "";
        String n = java.util.Locale.forLanguageTag(code.replace('_', '-')).getDisplayLanguage(java.util.Locale.ENGLISH);
        return n.isBlank() ? code : n;
    }

    /** The voice's languages for the list: verified ones first, then its label, as English names ("Ukrainian, English"). */
    /** The voice's language codes, comma-separated and base only ("en,uk,pt"). */
    static String langCodes(Object voice, String extra) {
        java.util.LinkedHashSet<String> codes = new java.util.LinkedHashSet<>();
        if (voice instanceof Map<?, ?> m) {
            if (m.get("verified_languages") instanceof List<?> vl)
                for (Object o : vl) codes.add(base(Json.str(o, "language")));
            codes.add(base(Json.str(m.get("labels"), "language")));
            codes.add(base(Json.str(m.get("fine_tuning"), "language")));
        }
        codes.add(base(extra));
        codes.remove("");
        return String.join(",", codes);
    }

    private static String base(String code) {
        if (code == null) return "";
        String c = code.strip().toLowerCase(java.util.Locale.ROOT).replace('_', '-');
        int i = c.indexOf('-');
        return i > 0 ? c.substring(0, i) : c;
    }

    static String languages(Object voice) {
        java.util.LinkedHashSet<String> codes = new java.util.LinkedHashSet<>();
        if (voice instanceof Map<?, ?> m) {
            if (m.get("verified_languages") instanceof List<?> vl)
                for (Object o : vl) { String c = Json.str(o, "language"); if (!c.isBlank()) codes.add(c); }
            String l = Json.str(m.get("labels"), "language");
            if (!l.isBlank()) codes.add(l);
            String ft = Json.str(m.get("fine_tuning"), "language");
            if (!ft.isBlank()) codes.add(ft);
        }
        List<String> names = new ArrayList<>();
        for (String c : codes) {
            String n = java.util.Locale.forLanguageTag(c.replace('_', '-')).getDisplayLanguage(java.util.Locale.ENGLISH);
            n = n.isBlank() ? c : n;
            if (!names.contains(n)) names.add(n);
        }
        if (names.size() > 2) return names.get(0) + ", " + names.get(1) + " +" + (names.size() - 2);
        return String.join(", ", names);
    }

    /**
     * Converts {@code audio} into {@code voiceId} with the Voice Changer and returns the audio bytes in
     * {@code outputFormat}. {@code cancelled} is polled while waiting.
     */
    /** Voice settings for one request, as the web Voice Changer's sliders and switch. */
    record Settings(double stability, double similarity, double style, boolean speakerBoost) {
        String json() {
            return String.format(java.util.Locale.ROOT,
                "{\"stability\":%.2f,\"similarity_boost\":%.2f,\"style\":%.2f,\"use_speaker_boost\":%s}",
                stability, similarity, style, speakerBoost);
        }
    }

    /** Credits left this period (character_limit minus character_count), or -1 when unknown. */
    static long creditsLeft(String key) throws IOException {
        HttpURLConnection c = open(BASE + "/v1/user/subscription", key, "GET", 20_000);
        c.setRequestProperty("Accept", "application/json");
        Reply r = finish(c);
        if (r.status() != 200) throw new ApiException(r.status(), r.text());
        Object root = Json.parse(r.text());
        if (root instanceof Map<?, ?> m && m.get("character_limit") instanceof Number lim && m.get("character_count") instanceof Number used)
            return Math.max(0, Math.round(lim.doubleValue() - used.doubleValue()));
        return -1;
    }

    static byte[] convert(String key, String voiceId, String modelId, boolean removeNoise, Settings settings, Path audio,
                          String outputFormat, BooleanSupplier cancelled) throws IOException, InterruptedException {
        String boundary = "----BitwigVoiceChanger" + UUID.randomUUID().toString().replace("-", "");
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        field(body, boundary, "model_id", modelId);
        field(body, boundary, "remove_background_noise", removeNoise ? "true" : "false");
        if (settings != null) field(body, boundary, "voice_settings", settings.json());
        String fileName = audio.getFileName().toString().replace("\"", "");
        body.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"audio\"; filename=\"" + fileName
            + "\"\r\nContent-Type: " + mime(fileName) + "\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        body.write(Files.readAllBytes(audio));
        body.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));

        String url = BASE + "/v1/speech-to-speech/" + URLEncoder.encode(voiceId, StandardCharsets.UTF_8)
            + "?output_format=" + URLEncoder.encode(outputFormat, StandardCharsets.UTF_8);
        byte[] payload = body.toByteArray();
        HttpURLConnection c = open(url, key, "POST", 10 * 60_000);
        c.setRequestProperty("Accept", "audio/*");
        c.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
        c.setDoOutput(true);
        c.setFixedLengthStreamingMode(payload.length);
        AtomicReference<Object> result = new AtomicReference<>();
        Thread t = new Thread(() -> {
            try (OutputStream out = c.getOutputStream()) {
                out.write(payload);
                out.flush();
                out.close();
                result.set(finish(c));
            } catch (Throwable e) {
                result.set(e);
            }
        }, "BML-ElevenLabs-request");
        t.setDaemon(true);
        t.start();
        while (t.isAlive()) {
            if (cancelled.getAsBoolean()) {
                c.disconnect();
                throw new Cancelled();
            }
            t.join(250);
        }
        Object o = result.get();
        if (o instanceof IOException io) throw io;
        if (o instanceof Throwable e) throw new IOException(e.toString(), e);
        Reply r = (Reply) o;
        if (r.status() != 200) throw new ApiException(r.status(), r.text());
        return r.body();
    }

    /**
     * Voice Isolator: POST /v1/audio-isolation with the audio as multipart "audio" (file_format
     * "other": an ordinary audio file). The reply is the isolated audio; its format isn't chosen
     * by the caller, see {@link #audioExt}.
     */
    static byte[] isolate(String key, Path audio, BooleanSupplier cancelled) throws IOException, InterruptedException {
        String boundary = "----BitwigVoiceIsolator" + UUID.randomUUID().toString().replace("-", "");
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        field(body, boundary, "file_format", "other");
        String fileName = audio.getFileName().toString().replace("\"", "");
        body.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"audio\"; filename=\"" + fileName
            + "\"\r\nContent-Type: " + mime(fileName) + "\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        body.write(Files.readAllBytes(audio));
        body.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
        return send(BASE + "/v1/audio-isolation", key, "multipart/form-data; boundary=" + boundary, body.toByteArray(), cancelled);
    }

    /** "wav", "mp3", "flac", "ogg" or "m4a" from the audio's first bytes; "mp3" when unsure. */
    static String audioExt(byte[] a) {
        if (a.length >= 12 && a[0] == 'R' && a[1] == 'I' && a[2] == 'F' && a[3] == 'F' && a[8] == 'W' && a[9] == 'A' && a[10] == 'V' && a[11] == 'E') return "wav";
        if (a.length >= 4 && a[0] == 'f' && a[1] == 'L' && a[2] == 'a' && a[3] == 'C') return "flac";
        if (a.length >= 4 && a[0] == 'O' && a[1] == 'g' && a[2] == 'g' && a[3] == 'S') return "ogg";
        if (a.length >= 8 && a[4] == 'f' && a[5] == 't' && a[6] == 'y' && a[7] == 'p') return "m4a";
        return "mp3"; // ID3 tag or an MPEG frame
    }

    /**
     * A text-to-speech model from GET /v1/models (can_do_text_to_speech): its credits per character
     * (model_rates.character_cost_multiplier, 1 when not given), whether it takes the Style and Speaker
     * boost settings, and its longest text.
     */
    record TtsModel(String id, String name, double costPerChar, boolean style, boolean boost, int maxChars) {
        boolean v3() { return id.startsWith("eleven_v3"); }
        boolean v4() { return id.startsWith("eleven_v4"); }
    }

    /** voice_settings for text to speech: only what the model takes (the others are left out). */
    static String ttsSettings(TtsModel m, Settings s, double speed, double clone) {
        StringBuilder b = new StringBuilder(String.format(java.util.Locale.ROOT, "{\"stability\":%.2f,\"similarity_boost\":%.2f",
            s.stability(), s.similarity()));
        if (m.style()) b.append(String.format(java.util.Locale.ROOT, ",\"style\":%.2f", s.style()));
        if (m.boost()) b.append(",\"use_speaker_boost\":").append(s.speakerBoost());
        if (m.v4()) b.append(String.format(java.util.Locale.ROOT, ",\"clone_strength\":%.2f", clone));
        b.append(String.format(java.util.Locale.ROOT, ",\"speed\":%.2f}", speed));
        return b.toString();
    }

    static List<TtsModel> ttsModels(String key) throws IOException, InterruptedException {
        HttpURLConnection c = open(BASE + "/v1/models", key, "GET", 30_000);
        c.setRequestProperty("Accept", "application/json");
        Reply r = finish(c);
        if (r.status() != 200) throw new ApiException(r.status(), r.text());
        return parseTtsModels(r.text());
    }

    static List<TtsModel> parseTtsModels(String json) {
        List<TtsModel> out = new ArrayList<>();
        Object root = Json.parse(json);
        if (!(root instanceof List<?> list)) return out;
        for (Object m : list) {
            if (!(m instanceof Map<?, ?> mm) || !Boolean.TRUE.equals(mm.get("can_do_text_to_speech"))) continue;
            String id = Json.str(m, "model_id"), name = Json.str(m, "name").strip();
            if (id.isEmpty()) continue;
            double cost = dbl(mm.get("model_rates"), "character_cost_multiplier");
            long max = num(m, "maximum_text_length_per_request");
            out.add(new TtsModel(id, name.isEmpty() ? id : name, cost > 0 ? cost : 1,
                !Boolean.FALSE.equals(mm.get("can_use_style")), !Boolean.FALSE.equals(mm.get("can_use_speaker_boost")),
                max > 0 ? (int) Math.min(Integer.MAX_VALUE, max) : 0));
        }
        return out;
    }

    /**
     * Text to speech's audio_effects (ElevenLabs' docs, 2026-11-29): a filter preset, distance 0–1,
     * a reverb environment with its send level 0–1, a looped background noise, pan −1..1. IDs come
     * from GET /v1/audio-effects/catalog; null means none. Effects don't change the cost.
     */
    record Effects(String filter, double distance, String environment, String noise) {
        static final Effects NONE = new Effects(null, 0, null, null);

        boolean none() {
            return filter == null && distance <= 0 && environment == null && noise == null;
        }

        /** Reverb makes stereo audio, which ElevenLabs refuses for pcm_* formats. */
        boolean stereo() {
            return environment != null;
        }

        String json() {
            StringBuilder b = new StringBuilder("{");
            if (filter != null) b.append("\"filter_preset_id\":").append(Json.quote(filter)).append(',');
            if (distance > 0) b.append(String.format(java.util.Locale.ROOT, "\"distance\":%.2f,", distance));
            if (environment != null) b.append("\"environment_id\":").append(Json.quote(environment)).append(',');
            if (noise != null) b.append("\"background_noise_id\":").append(Json.quote(noise)).append(',');
            if (b.length() > 1) b.setLength(b.length() - 1);
            return b.append('}').toString();
        }
    }

    /** One effect from the catalog: its kind (filter, environment, noise), id, name and description. */
    record Effect(String kind, String id, String name, String description) { }

    /** GET /v1/audio-effects/catalog: filter_presets, environments, background_noises. */
    static List<Effect> effectsCatalog(String key) throws IOException, InterruptedException {
        HttpURLConnection c = open(BASE + "/v1/audio-effects/catalog", key, "GET", 30_000);
        c.setRequestProperty("Accept", "application/json");
        Reply r = finish(c);
        if (r.status() != 200) throw new ApiException(r.status(), r.text());
        return parseEffectsCatalog(r.text());
    }

    static List<Effect> parseEffectsCatalog(String json) {
        List<Effect> out = new ArrayList<>();
        Object root = Json.parse(json);
        String[][] kinds = {{"filter_presets", "filter_preset_id", "filter"}, {"environments", "environment_id", "environment"},
            {"background_noises", "background_noise_id", "noise"}};
        for (String[] k : kinds) {
            if (!(root instanceof Map<?, ?> m) || !(m.get(k[0]) instanceof List<?> list)) continue;
            for (Object e : list) {
                String id = Json.str(e, k[1]);
                if (id.isEmpty()) continue;
                String name = Json.str(e, "name").strip();
                out.add(new Effect(k[2], id, name.isEmpty() ? id : name, Json.str(e, "description").strip()));
            }
        }
        return out;
    }

    /** Text to speech: POST /v1/text-to-speech/{voice_id} with the text, model and settings. */
    static byte[] speak(String key, String voiceId, String modelId, String text, String voiceSettingsJson,
                        String outputFormat, BooleanSupplier cancelled) throws IOException, InterruptedException {
        return speak(key, voiceId, modelId, text, voiceSettingsJson, null, outputFormat, cancelled);
    }

    static byte[] speak(String key, String voiceId, String modelId, String text, String voiceSettingsJson, Effects effects,
                        String outputFormat, BooleanSupplier cancelled) throws IOException, InterruptedException {
        StringBuilder json = new StringBuilder("{\"text\":").append(Json.quote(text))
            .append(",\"model_id\":").append(Json.quote(modelId));
        if (voiceSettingsJson != null) json.append(",\"voice_settings\":").append(voiceSettingsJson);
        if (effects != null && !effects.none()) json.append(",\"audio_effects\":").append(effects.json());
        json.append('}');
        byte[] payload = json.toString().getBytes(StandardCharsets.UTF_8);
        String url = BASE + "/v1/text-to-speech/" + URLEncoder.encode(voiceId, StandardCharsets.UTF_8)
            + "?output_format=" + URLEncoder.encode(outputFormat, StandardCharsets.UTF_8);
        return postForAudio(url, key, payload, cancelled);
    }

    /**
     * Sound Effects: POST /v1/sound-generation with the prompt, the model, the length (null: the model
     * picks it from the prompt; 0.5–30 s), prompt influence (0–1, ElevenLabs' default 0.3) and loop.
     */
    static byte[] soundEffect(String key, String text, String modelId, Double seconds, double influence, boolean loop,
                              String outputFormat, BooleanSupplier cancelled) throws IOException, InterruptedException {
        StringBuilder json = new StringBuilder("{\"text\":").append(Json.quote(text))
            .append(",\"model_id\":").append(Json.quote(modelId))
            .append(String.format(java.util.Locale.ROOT, ",\"prompt_influence\":%.2f", influence))
            .append(",\"loop\":").append(loop);
        if (seconds != null) json.append(String.format(java.util.Locale.ROOT, ",\"duration_seconds\":%.2f", seconds));
        json.append('}');
        String url = BASE + "/v1/sound-generation?output_format=" + URLEncoder.encode(outputFormat, StandardCharsets.UTF_8);
        return postForAudio(url, key, json.toString().getBytes(StandardCharsets.UTF_8), cancelled);
    }

    /** POSTs JSON and returns the audio, on a thread of its own so a cancel can cut it off. */
    private static byte[] postForAudio(String url, String key, byte[] payload, BooleanSupplier cancelled)
            throws IOException, InterruptedException {
        return send(url, key, "application/json", payload, cancelled);
    }

    /** POSTs the payload and returns the audio, on a thread of its own so a cancel can cut it off. */
    private static byte[] send(String url, String key, String contentType, byte[] payload, BooleanSupplier cancelled)
            throws IOException, InterruptedException {
        HttpURLConnection c = open(url, key, "POST", 10 * 60_000);
        c.setRequestProperty("Accept", "audio/*");
        c.setRequestProperty("Content-Type", contentType);
        c.setDoOutput(true);
        c.setFixedLengthStreamingMode(payload.length);
        AtomicReference<Object> result = new AtomicReference<>();
        Thread t = new Thread(() -> {
            try (OutputStream out = c.getOutputStream()) {
                out.write(payload);
                out.flush();
                out.close();
                result.set(finish(c));
            } catch (Throwable e) {
                result.set(e);
            }
        }, "BML-ElevenLabs-request");
        t.setDaemon(true);
        t.start();
        while (t.isAlive()) {
            if (cancelled.getAsBoolean()) {
                c.disconnect();
                throw new Cancelled();
            }
            t.join(250);
        }
        Object o = result.get();
        if (o instanceof IOException io) throw io;
        if (o instanceof Throwable e) throw new IOException(e.toString(), e);
        Reply r = (Reply) o;
        if (r.status() != 200) throw new ApiException(r.status(), r.text());
        return r.body();
    }

    private static HttpURLConnection open(String url, String key, String method, int readTimeoutMs) throws IOException {
        HttpURLConnection c = (HttpURLConnection) URI.create(url).toURL().openConnection();
        c.setRequestMethod(method);
        c.setConnectTimeout(20_000);
        c.setReadTimeout(readTimeoutMs);
        c.setInstanceFollowRedirects(true);
        c.setUseCaches(false);
        c.setRequestProperty("xi-api-key", key);
        return c;
    }

    /** The status and the whole body (the error body on a failure). */
    private static Reply finish(HttpURLConnection c) throws IOException {
        int status = c.getResponseCode();
        InputStream in = status >= 400 ? c.getErrorStream() : c.getInputStream();
        byte[] b = in == null ? new byte[0] : in.readAllBytes();
        if (in != null) in.close();
        return new Reply(status, b);
    }

    private static void field(ByteArrayOutputStream b, String boundary, String name, String value) throws IOException {
        b.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"" + name + "\"\r\n\r\n" + value + "\r\n")
            .getBytes(StandardCharsets.UTF_8));
    }

    static String mime(String fileName) {
        String n = fileName.toLowerCase();
        if (n.endsWith(".wav")) return "audio/wav";
        if (n.endsWith(".mp3")) return "audio/mpeg";
        if (n.endsWith(".aif") || n.endsWith(".aiff")) return "audio/aiff";
        if (n.endsWith(".flac")) return "audio/flac";
        if (n.endsWith(".ogg")) return "audio/ogg";
        if (n.endsWith(".m4a")) return "audio/mp4";
        return "application/octet-stream";
    }

    /** Downloads a public file (a voice's preview) to {@code to}. */
    static void download(String url, Path to) throws IOException {
        HttpURLConnection c = (HttpURLConnection) URI.create(url).toURL().openConnection();
        c.setConnectTimeout(20_000);
        c.setReadTimeout(60_000);
        c.setInstanceFollowRedirects(true);
        int status = c.getResponseCode();
        if (status != 200) throw new IOException("preview download failed: HTTP " + status);
        Path part = to.resolveSibling(to.getFileName() + ".part");
        try (InputStream in = c.getInputStream()) {
            Files.copy(in, part, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }
        Files.move(part, to, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    /** A short reason for a notification: ElevenLabs' "detail.message" when it sent one. */
    static String message(int status, String body) {
        String detail = "";
        try {
            Object root = Json.parse(body);
            if (root instanceof Map<?, ?> m) {
                Object d = m.get("detail");
                if (d instanceof Map<?, ?> dm) detail = Json.str(dm, "message");
                else if (d instanceof String ds) detail = ds;
                else if (d instanceof List<?> dl && !dl.isEmpty()) detail = Json.str(dl.get(0), "msg");
            }
        } catch (RuntimeException ignored) {
            // not JSON
        }
        String prefix = switch (status) {
            case 401 -> "ElevenLabs refused the API key";
            case 402 -> "Not enough ElevenLabs credits";
            case 422 -> "ElevenLabs couldn't use this audio";
            case 429 -> "ElevenLabs is busy or the plan's limit was reached";
            default -> "ElevenLabs error " + status;
        };
        if (detail.isBlank()) return prefix;
        if (detail.length() > 200) detail = detail.substring(0, 200) + "…";
        return prefix + ": " + detail;
    }
}
