package io.github.badwor7h.elevenlabs;

import javax.sound.sampled.*;
import java.io.*;
import java.nio.file.*;
import java.util.List;

public class PureTest {
    public static void main(String[] a) throws Exception {
        String json = "{\"voices\":[{\"voice_id\":\"abc\",\"name\":\"Zed\",\"category\":\"premade\",\"labels\":{\"x\":\"y\"},\"n\":1.5,\"b\":true,\"z\":null},"
            + "{\"name\":\"Ann \\u00e9\",\"voice_id\":\"def\",\"category\":\"cloned\"},{\"voice_id\":\"\",\"name\":\"bad\"}]}";
        List<ElevenLabs.Voice> v = ElevenLabs.parseVoices(json);
        check(v.size() == 2, "voices " + v);
        check(v.get(0).id().equals("def") && v.get(0).name().equals("Ann é"), "order/unicode " + v);
        check(v.get(0).type().equals("Cloned") && v.get(1).type().equals("Default"), "types");
        check(v.get(0).matches("ann clon") && !v.get(0).matches("zed"), "search");
        String lj = "{\"voices\":[{\"voice_id\":\"a\",\"name\":\"X\",\"category\":\"professional\",\"labels\":{\"language\":\"uk\"},\"verified_languages\":[{\"language\":\"uk\"},{\"language\":\"en\"},{\"language\":\"de\"},{\"language\":\"fr\"}]}]}";
        String lang = ElevenLabs.parseVoices(lj).get(0).language();
        check(lang.equals("Ukrainian, English +2"), "lang " + lang);
        check(ElevenLabs.parseVoices(lj).get(0).matches("ukrainian"), "search lang");
        check(ElevenLabs.message(401, "{\"detail\":{\"status\":\"invalid_api_key\",\"message\":\"Invalid API key\"}}").equals("ElevenLabs refused the API key: Invalid API key"), "msg");
        check(ElevenLabs.message(500, "<html>").equals("ElevenLabs error 500"), "msg2");
        ElevenLabs.ApiException e = new ElevenLabs.ApiException(403, "{\"detail\":{\"message\":\"output_format pcm_44100 requires Pro tier\"}}");
        check(e.formatRefused(), "refused");
        check(!new ElevenLabs.ApiException(401, "{}").formatRefused(), "not refused");
        check(Audio.credits(60) == 1000 && Audio.credits(12.3) == 217, "credits " + Audio.credits(12.3));
        check(Audio.safeName("a/b:c?").equals("a b c"), "safe");

        // a 3 s stereo 48 kHz 24-bit WAV: left 1000 Hz, right silent
        Path dir = Files.createTempDirectory("vct");
        float rate = 48000; int frames = (int) (3 * rate);
        byte[] pcm = new byte[frames * 2 * 3];
        for (int i = 0; i < frames; i++) {
            int s = (int) (Math.sin(2 * Math.PI * 1000 * i / rate) * 0.5 * 8388607);
            int o = i * 6;
            pcm[o] = (byte) s; pcm[o + 1] = (byte) (s >> 8); pcm[o + 2] = (byte) (s >> 16);
        }
        AudioFormat f = new AudioFormat(rate, 24, 2, true, false);
        File src = dir.resolve("src.wav").toFile();
        AudioSystem.write(new AudioInputStream(new ByteArrayInputStream(pcm), f, frames), AudioFileFormat.Type.WAVE, src);
        Audio.Upload up = Audio.prepare(src, 0.5, 2.0, dir);
        System.out.println(up);
        check(Math.abs(up.seconds() - 1.5) < 0.01, "length " + up.seconds());
        check(up.trimmed(), "trimmed");
        AudioFormat uf = AudioSystem.getAudioFileFormat(up.file().toFile()).getFormat();
        check(uf.getChannels() == 1 && uf.getSampleSizeInBits() == 16, "format " + uf);
        System.out.println("upload rate " + uf.getSampleRate());
        Audio.Upload whole = Audio.prepare(src, Double.NaN, Double.NaN, dir);
        check(!whole.trimmed() && Math.abs(whole.seconds() - 3) < 0.01, "whole " + whole);
        try { Audio.prepare(src, 0, 0.01, dir); check(false, "short accepted"); } catch (IllegalStateException ok) { }
        // pcm → wav
        Path w = dir.resolve("out.wav");
        Audio.writeWav(new byte[44100 * 2], 44100, w);
        check(Math.abs(Audio.seconds(w) - 1.0) < 0.001, "wav seconds");
        System.out.println("ALL OK");
    }

    static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }
}
