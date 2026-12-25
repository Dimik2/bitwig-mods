package io.github.badwor7h.exportsections;
import java.util.List;
public class SectionsTest {
    static void eq(Object a, Object b) { if (!a.equals(b)) throw new AssertionError(a + " != " + b); }
    public static void main(String[] x) {
        eq(Sections.withSection("/Users/d/Exports/Jingle.wav", "15s"), "/Users/d/Exports/Jingle - 15s.wav");
        eq(Sections.withSection("/Users/d/Exports/Jingle", "15s"), "/Users/d/Exports/Jingle - 15s");
        eq(Sections.withSection("/Users/d/a.b/Jingle", "15s"), "/Users/d/a.b/Jingle - 15s");
        eq(Sections.withSection("/Users/d/Drums.FLAC", "Intro"), "/Users/d/Drums - Intro.FLAC");
        eq(Sections.withSection("/Users/d/__cueno__ __cue__ - Mix.wav", "Intro", "03"), "/Users/d/03 Intro - Mix.wav");
        eq(Sections.withSection("/Users/d/[Cue #] [Cue Name] - Mix.wav", "Intro", "03"), "/Users/d/03 Intro - Mix.wav");
        eq(Sections.withSection("/Users/d/SFX_[Cue Name]_v2.wav", "6-1", "02"), "/Users/d/SFX_6-1_v2.wav");
        eq(Sections.withSection("/Users/d/Mix.wav", "Intro", "03"), "/Users/d/Mix - Intro.wav");
        eq(Sections.safe("Mix/Alt: v2?"), "Mix_Alt_ v2_");
        eq(Sections.safe("  "), "Section");
        eq(Sections.uniqueNames(List.of("A", "a", "B", "A")), List.of("A", "a 2", "B", "A 3"));

        System.out.println("SECTIONS_TEST_OK");
    }
}
