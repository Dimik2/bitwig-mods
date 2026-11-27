package io.github.badwor7h.exportsections;
import java.util.List;
public class SectionsTest {
    static void eq(Object a, Object b) { if (!a.equals(b)) throw new AssertionError(a + " != " + b); }
    public static void main(String[] x) {
        eq(Sections.withSection("/Users/d/Exports/Jingle.wav", "15s"), "/Users/d/Exports/Jingle - 15s.wav");
        eq(Sections.withSection("/Users/d/Exports/Jingle", "15s"), "/Users/d/Exports/Jingle - 15s");
        eq(Sections.withSection("/Users/d/a.b/Jingle", "15s"), "/Users/d/a.b/Jingle - 15s");
        eq(Sections.withSection("/Users/d/Drums.FLAC", "Intro"), "/Users/d/Drums - Intro.FLAC");
        eq(Sections.safe("Mix/Alt: v2?"), "Mix_Alt_ v2_");
        eq(Sections.safe("  "), "Section");
        eq(Sections.uniqueNames(List.of("A", "a", "B", "A")), List.of("A", "a 2", "B", "A 3"));

        System.out.println("SECTIONS_TEST_OK");
    }
}
