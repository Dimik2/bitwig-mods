package io.github.badwor7h.exportfilenames;

import java.util.HashMap;
import java.util.Map;

public class PatternTest {
    static int fails;

    static void eq(String got, String want) {
        if (!got.equals(want)) {
            fails++;
            System.out.println("FAIL: got \"" + got + "\", want \"" + want + "\"");
        }
    }

    public static void main(String[] a) {
        Map<String, String> v = new HashMap<>();
        v.put("Project Name", "My Song");
        v.put("Track Name", "Kick");
        v.put("Group Name", "");
        v.put("Track #", "03");
        v.put("File #", "01");
        v.put("BPM", "128 BPM");
        v.put("Sample Rate", "48 kHz");
        v.put("Bit Depth", "24-bit");
        java.util.function.UnaryOperator<String> c = NamePattern::basicClean;
        eq(NamePattern.render("[Project] - [Track]", v, c), "My Song - Kick");
        eq(String.valueOf(NamePattern.known("FX")), "null"); // [FX] is gone
        eq(NamePattern.render("[Track] ([Group])", v, c), "Kick"); // brackets go with an empty tag
        v.put(NamePattern.FX_TAG, NamePattern.FX_TOKEN);
        eq(NamePattern.render("[Track]" + NamePattern.FX_SUFFIX, v, c), "Kick__fx{ (|)}__");
        eq(String.valueOf(NamePattern.isBitwigDefault("[Track Name]" + NamePattern.FX_SUFFIX, "[Track Name]")), "true");
        v.remove(NamePattern.FX_TAG);
        eq(NamePattern.known("Version"), "File Version #");
        eq(NamePattern.render("[Group] - [Track]", v, c), "Kick");
        eq(NamePattern.render("[Track] - [Group]", v, c), "Kick");
        eq(NamePattern.render("[Project] - [Group] - [Track]", v, c), "My Song - Kick");
        eq(NamePattern.render("[#] [Track] ([BPM])", v, c), "01 Kick (128 BPM)");
        eq(NamePattern.render("[File #] [Track Name] [Track #]", v, c), "01 Kick 03");
        eq(NamePattern.normalize("[project] - [Track] [#] [Track #] [Cue]"), "[Project Name] - [Track Name] [File #] [Track #] [Cue Name]");
        eq(NamePattern.render("[track]_[bpm]", v, c), "Kick_128 BPM");
        eq(NamePattern.render("[Track] [Unknown]", v, c), "Kick [Unknown]");
        eq(NamePattern.render("[Project]/[Track]", v, c), "My Song_Kick");
        eq(NamePattern.render("[Group]", v, c), "");
        eq(NamePattern.render("[Track]_[Sample Rate]_[Bit Depth]", v, c), "Kick_48 kHz_24-bit");
        v.put("Group Name", "Drums");
        eq(NamePattern.render("[Group] - [Track]", v, c), "Drums - Kick");
        eq(NamePattern.bpm(128.0), "128");
        eq(NamePattern.bpm(92.5), "92.5");
        eq(NamePattern.bpm(119.9999), "120");
        eq(NamePattern.sampleRate(44100), "44.1 kHz");
        eq(NamePattern.sampleRate(48000), "48 kHz");
        eq(NamePattern.bitDepth("float32"), "32-bit");
        java.time.LocalDateTime t = java.time.LocalDateTime.of(2026, 11, 30, 9, 5, 7);
        eq(NamePattern.format("dd.MM.yyyy", t), "30.11.2026");
        eq(NamePattern.format("yy.MM.dd", t), "26.11.30");
        eq(NamePattern.format("MM-dd-yyyy", t), "11-30-2026");
        eq(NamePattern.format("HH.mm.ss", t), "09.05.07");
        eq(NamePattern.format("HH_mm", t), "09_05");
        eq(NamePattern.format("HHmm", t), "0905");
        eq(NamePattern.length(0), "0s");
        eq(NamePattern.keyName(7, "Maj"), "Gmaj");
        eq(NamePattern.keyName(6, "Dor"), "F#dor");
        eq(NamePattern.camelot(7, "Major"), "9B");
        eq(NamePattern.camelot(11, "Minor"), "10A");
        eq(NamePattern.camelot(2, "Major"), "10B");
        eq(NamePattern.camelot(9, "Minor"), "8A");
        eq(NamePattern.camelot(2, "Dorian"), "8A");
        eq(NamePattern.camelot(6, "Dorian"), "12A");
        eq(NamePattern.camelot(7, "Mixolydian"), "8B");
        eq(NamePattern.camelot(5, "Lydian"), "8B");
        eq(NamePattern.camelot(4, "Phrygian"), "8A");
        eq(NamePattern.camelot(11, "Locrian"), "8A");
        eq(NamePattern.camelot(9, "Minor Pentatonic"), "8A");
        eq(NamePattern.camelot(0, "Whole Tone"), "");
        eq(NamePattern.normalize("[Date] [time] [DD.MM.YYYY] [HH.MM]"), "[yyyy-MM-dd] [HHmm] [dd.MM.yyyy] [HH.mm]");
        eq(NamePattern.normalize("[Length] [Bars] [Total] [Version] [File Version] [Total Tracks]"), "[Length (s)] [Length (Bars)] [Exported Tracks #] [File Version #] [File Version #] [Total Tracks #]");
        eq(NamePattern.number(3, 12), "03");
        eq(NamePattern.number(3, 120), "003");
        eq(NamePattern.length(32.4), "32s"); eq(NamePattern.length(185), "3m05s"); eq(NamePattern.length(3725), "1h02m05s");
        if (!NamePattern.uses("[x] [version]", "File Version #")) { fails++; System.out.println("FAIL uses"); }
        if (!NamePattern.isBitwigDefault(" [track] ", NamePattern.BITWIG_TRACKS) || !NamePattern.isBitwigDefault("[Project] [Date] [Time]", NamePattern.BITWIG_MASTER) || !NamePattern.isBitwigDefault("[Project Name] [Year]-[Month]-[Day] [Hour][Minute]", NamePattern.BITWIG_MASTER)) { fails++; System.out.println("FAIL default"); }
        if (!NamePattern.KNOWN.matcher("x [Sample Rate] y").find()) { fails++; System.out.println("FAIL known"); }
        if (fails > 0) throw new AssertionError(fails + " failures");
        {
            java.util.Map<String, String> cv = new java.util.HashMap<>();
            cv.put("Cue Name", NamePattern.CUE_TOKEN); cv.put("Track Name", "Bass"); cv.put("Cue #", NamePattern.CUE_NO_TOKEN);
            eq(NamePattern.render("[Cue Name][Track Name]", cv, x -> x), NamePattern.CUE_TOKEN + "Bass");
            eq(NamePattern.render("[Track Name] [Cue #]", cv, x -> x), "Bass " + NamePattern.CUE_NO_TOKEN);
            eq(String.valueOf(NamePattern.isBitwigDefault("[Track Name] - [Cue Name]", NamePattern.BITWIG_TRACKS)), "true");
        }
        {
            java.util.Map<String, String> mv = new java.util.HashMap<>();
            mv.put("Track Name", "lead vox dry"); mv.put("Project Name", "My Song");
            eq(NamePattern.render("[Track Name:upper:_]", mv, x -> x), "LEAD_VOX_DRY");
            eq(NamePattern.render("[Track Name:title]", mv, x -> x), "Lead Vox Dry");
            eq(NamePattern.render("[Track Name:8]", mv, x -> x), "lead vox");
            eq(NamePattern.render("[Project Name:nospace:lower]-[Track Name:-]", mv, x -> x), "mysong-lead-vox-dry");
            eq(NamePattern.render("[Track Name:bogus]", mv, x -> x), "[Track Name:bogus]");
            eq(NamePattern.normalize("[track:UPPER]"), "[Track Name:upper]");
            eq(String.valueOf(NamePattern.KNOWN.matcher("[Track Name:upper:_]").matches()), "true");
            eq(NamePattern.trackType("instrument_track"), "Instrument");
        }
        System.out.println("PATTERN_TEST_OK");
    }
}
