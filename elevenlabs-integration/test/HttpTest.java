package io.github.badwor7h.elevenlabs;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;

public class HttpTest {
    public static void main(String[] a) throws Exception {
        HttpServer s = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        final String[] got = new String[3];
        s.createContext("/v1/voices", ex -> {
            got[0] = ex.getRequestHeaders().getFirst("xi-api-key");
            byte[] b = "{\"voices\":[{\"voice_id\":\"v1\",\"name\":\"George\",\"category\":\"premade\"}]}".getBytes();
            ex.sendResponseHeaders(200, b.length); ex.getResponseBody().write(b); ex.close();
        });
        s.createContext("/v1/user/subscription", ex -> {
            byte[] b = "{\"tier\":\"pro\",\"character_count\":1500,\"character_limit\":500000}".getBytes();
            ex.sendResponseHeaders(200, b.length); ex.getResponseBody().write(b); ex.close();
        });
        s.createContext("/v1/speech-to-speech/", ex -> {
            got[1] = ex.getRequestURI().toString();
            got[2] = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.ISO_8859_1);
            if (got[1].contains("pcm_44100")) {
                byte[] b = "{\"detail\":{\"status\":\"output_format_not_allowed\",\"message\":\"pcm_44100 requires Pro\"}}".getBytes();
                ex.sendResponseHeaders(403, b.length); ex.getResponseBody().write(b); ex.close(); return;
            }
            byte[] b = new byte[1000];
            ex.sendResponseHeaders(200, b.length); ex.getResponseBody().write(b); ex.close();
        });
        final String[] lib = new String[3];
        s.createContext("/v1/shared-voices", ex -> {
            lib[0] = ex.getRequestURI().toString();
            byte[] b = ("{\"voices\":[{\"public_owner_id\":\"own1\",\"voice_id\":\"lv1\",\"name\":\"Brian - Deep\",\"description\":\"A deep\\nnarrator.\","
                + "\"language\":\"en\",\"accent\":\"british\",\"gender\":\"male\",\"category\":\"professional\",\"preview_url\":\"https://x/p.mp3\",\"usage_character_count_1y\":1234567,\"cloned_by_count\":890,\"date_unix\":1700000000,\"age\":\"middle_aged\"}],"
                + "\"has_more\":true,\"total_count\":4321}").getBytes(StandardCharsets.UTF_8);
            ex.sendResponseHeaders(200, b.length); ex.getResponseBody().write(b); ex.close();
        });
        s.createContext("/v1/voices/add/", ex -> {
            lib[1] = ex.getRequestURI().toString();
            lib[2] = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            byte[] b = "{\"voice_id\":\"mine9\"}".getBytes();
            ex.sendResponseHeaders(200, b.length); ex.getResponseBody().write(b); ex.close();
        });
        final String[] iso = new String[2];
        s.createContext("/v1/audio-isolation", ex -> {
            iso[0] = ex.getRequestHeaders().getFirst("Content-Type");
            iso[1] = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.ISO_8859_1);
            byte[] b = new byte[200]; b[0] = 'I'; b[1] = 'D'; b[2] = '3';
            ex.sendResponseHeaders(200, b.length); ex.getResponseBody().write(b); ex.close();
        });
        s.start();
        System.setProperty("vc.base", "http://127.0.0.1:" + s.getAddress().getPort());
        // ElevenLabs.BASE is read at class init, so set the property first
        var v = ElevenLabs.voices("sk_test");
        check(v.size() == 1 && "sk_test".equals(got[0]), "voices");
        Path f = Files.createTempFile("up", ".wav"); Files.write(f, new byte[]{1,2,3,4});
        try {
            ElevenLabs.convert("sk_test", "v1", "eleven_multilingual_sts_v2", true, new ElevenLabs.Settings(0.5, 0.75, 0, true), f, "pcm_44100", () -> false);
            check(false, "should fail");
        } catch (ElevenLabs.ApiException e) {
            check(e.status == 403 && e.formatRefused(), "refused " + e);
            System.out.println("message: " + e.getMessage());
        }
        byte[] r = ElevenLabs.convert("sk_test", "v1", "eleven_multilingual_sts_v2", true, new ElevenLabs.Settings(0.5, 0.75, 0, true), f, "mp3_44100_192", () -> false);
        check(r.length == 1000, "bytes");
        System.out.println(got[1]);
        System.out.println(got[2].replace("\r\n", "⏎\n"));
        check(got[2].contains("name=\"model_id\"\r\n\r\neleven_multilingual_sts_v2\r\n"), "model field");
        check(got[2].contains("name=\"remove_background_noise\"\r\n\r\ntrue\r\n"), "noise field");
        check(got[2].contains("name=\"voice_settings\"\r\n\r\n{\"stability\":0.50,\"similarity_boost\":0.75,\"style\":0.00,\"use_speaker_boost\":true}\r\n"), "settings field");
        check(got[2].contains("filename=\"" + f.getFileName() + "\"\r\nContent-Type: audio/wav\r\n\r\n\u0001\u0002\u0003\u0004\r\n--"), "file part");
        check(ElevenLabs.creditsLeft("sk_test") == 498500, "credits");
        var page = ElevenLabs.sharedVoices("sk_test", "deep \"brit\"", "trending", 2, 100, new java.util.LinkedHashMap<>(java.util.Map.of("gender", "male")));
        System.out.println(lib[0]);
        check(lib[0].contains("page_size=100&page=2&sort=trending&search=deep+%22brit%22&gender=male"), "library query");
        var lv = page.voices().get(0);
        check(page.hasMore() && page.total() == 4321 && lv.shared() && lv.ownerId().equals("own1"), "library page");
        check(lv.language().equals("English") && lv.accent().equals("British") && lv.gender().equals("Male")
            && lv.description().equals("A deep narrator.") && lv.used() == 1234567 && lv.cloned() == 890 && lv.dateUnix() == 1700000000 && lv.age().equals("Middle aged"), "library fields " + lv);
        String id = ElevenLabs.addShared("sk_test", lv);
        check(id.equals("mine9") && lib[1].equals("/v1/voices/add/own1/lv1") && lib[2].equals("{\"new_name\":\"Brian - Deep\"}"), "add " + lib[1] + " " + lib[2]);
        byte[] isolated = ElevenLabs.isolate("sk_test", f, () -> false);
        check(isolated.length == 200 && ElevenLabs.audioExt(isolated).equals("mp3"), "isolate reply");
        check(iso[0].startsWith("multipart/form-data; boundary="), "isolate content type " + iso[0]);
        check(iso[1].contains("name=\"file_format\"\r\n\r\nother\r\n"), "isolate file_format");
        check(iso[1].contains("name=\"audio\"; filename=\"" + f.getFileName() + "\"\r\nContent-Type: audio/wav\r\n\r\n\u0001\u0002\u0003\u0004\r\n--"), "isolate file part");
        check(ElevenLabs.audioExt("RIFF....WAVEfmt ".getBytes(StandardCharsets.ISO_8859_1)).equals("wav"), "sniff wav");
        check(ElevenLabs.audioExt("fLaC....".getBytes(StandardCharsets.ISO_8859_1)).equals("flac"), "sniff flac");
        s.stop(0);
        System.out.println("HTTP OK");
    }
    static void check(boolean ok, String w) { if (!ok) throw new AssertionError(w); }
}
