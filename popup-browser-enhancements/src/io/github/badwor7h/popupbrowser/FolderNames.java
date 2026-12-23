package io.github.badwor7h.popupbrowser;

import bitwig.obf.HLP; // a size rule
import bitwig.obf.SYP; // a size rule: what the content prefers, between two sizes in units
import bitwig.obf.dBC; // a button that can be on
import bitwig.obf.dYb; // a place whose widget follows a value
import bitwig.obf.drf; // Bitwig's UI thread
import bitwig.obf.dou; // the screen's resources, fonts among them
import bitwig.obf.dvR; // a text
import bitwig.obf.dwF; // a widget
import bitwig.obf.ehb; // a font
import bitwig.obf.wQ1; // the sizes a widget's content can have

import com.bitwig.graphics.TextExtents;
import com.bitwig.graphics.iiG; // measures texts in a font

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * The folder names of the location in the pop-up browser's info pane. Bitwig cuts each off at 180 units; here each can
 * be as wide as a whole line and goes on in the next one, so the location is built again when the pane gets wider or narrower.
 * Used on Bitwig's UI thread.
 */
final class FolderNames {
    /** Bitwig's largest width of a name, and what a line has besides its name: padding and the slash. In units. */
    private static final int BITWIGS = 180, AROUND = 14;

    /** The locations of the info pane built last: in the right column and at full width. One of them shows. */
    private static final FolderNames[] SHOWN = new FolderNames[2];
    private static final int[] LAST_WIDTH = {BITWIGS, BITWIGS};
    private static boolean waiting;

    private final WeakReference<dYb> place;
    /** 0: in a column, 1: at full width. */
    private final int kind;
    /** What the line has besides a name, in units. */
    private final int around;
    private int width;

    /** The path beside its label, how many names it has, and how often it was built again because it didn't show. */
    private WeakReference<dwF> path = new WeakReference<>(null);
    private int names, tries;

    /** The location's place: it fills the line. */
    FolderNames(dYb place, boolean fullWidth, int label) {
        around = AROUND + label;
        kind = fullWidth ? 1 : 0;
        this.place = new WeakReference<>(place);
        place.a_((HLP) new Narrow());
    }

    /** The place gets a widget for a location. */
    FolderNames start() {
        width = LAST_WIDTH[kind];
        names = 0;
        tooLong = false;
        packaged = false;
        path.clear();
        SHOWN[kind] = this;
        fitLater();
        return this;
    }

    // ---- names longer than a line

    /** The names' font, known once one was laid out. */
    private static ehb font;
    /** The space inside a name's button and for the slash after it, in units. */
    private static final int INSIDE = 10;
    private WeakReference<dBC> name = new WeakReference<>(null);
    /** Whether a name was built while the font wasn't known, and whether the location is a package. */
    private boolean tooLong, packaged;

    void isPackage() {
        packaged = true;
    }

    /** A name's parts, each no longer than a line. */
    List<String> split(String text) {
        try {
            dYb line = place.get();
            dou screen = line == null ? null : line.kI_();
            if (font == null || screen == null || text == null) {
                tooLong = true; // not known: built again later
                return List.of();
            }
            iiG measure = screen.beI(font, (dwF) line);
            double room = (width - INSIDE) * line.Lna(); // in pixels
            List<String> parts = new ArrayList<>();
            String rest = text;
            while (rest.length() > 1 && measured(measure, rest) > room) {
                int fits = 1;
                while (fits < rest.length() && measured(measure, rest.substring(0, fits + 1)) <= room) fits++;
                int end = fits;
                if (rest.charAt(fits) != ' ') { // after the last space, underscore or hyphen that fits; else within the word
                    for (int i = fits - 1; i > 0; i--) {
                        if (" _-".indexOf(rest.charAt(i)) >= 0) {
                            end = i + 1;
                            break;
                        }
                    }
                }
                parts.add(rest.substring(0, end).stripTrailing());
                rest = rest.substring(end).stripLeading();
            }
            if (!rest.isEmpty()) parts.add(rest);
            return parts;
        } catch (Throwable t) {
            PopupBrowser.log("could not split a folder's name", t);
            return List.of();
        }
    }

    private static double measured(iiG measure, String text) {
        TextExtents size = measure.beI(text);
        return size.sCA() + size.beI(); // as Bitwig's texts add it up
    }

    /** Takes the font from a name that's laid out. */
    private boolean learnFont() {
        if (font == null) {
            dBC button = name.get();
            if (button != null && button.qGB() instanceof dvR text) font = text.EVg(); // the button's content; a text's font
        }
        return font != null;
    }

    /** The path beside its label: never without room, also before the first layout. */
    void holds(dwF path) {
        this.path = new WeakReference<>(path);
        path.a_((HLP) new Wide(width));
    }

    /** At least a width in units, and all there is. */
    private record Wide(long units) implements HLP {
        @Override public long beI(wQ1 content) { return Math.max(content.beI(units), content.Gef()); } // preferred
        @Override public long Gef(wQ1 content) { return content.beI(units); } // smallest
        @Override public long sCA(wQ1 content) { return 1_000_000; } // largest, in pixels
    }

    private static final int[] WAITS = {80, 250, 700, 1500};

    /** When a pop-up opens, the path can come out empty or without room: it's built again a bit later. */
    private void checkShown(dYb line) {
        dwF path = this.path.get();
        if (path == null) { // above each other
            if (names == 0 && !packaged) buildLater(line);
            return;
        }
        if ((names > 0 || packaged) && path.rtK() > 0 && path.cBV() > 0) return;
        buildLater(line);
    }

    private void buildLater(dYb line) {
        if (tries >= WAITS.length) return;
        CompletableFuture.delayedExecutor(WAITS[tries++], TimeUnit.MILLISECONDS).execute(() -> drf.EO().asyncExec(() -> {
            try {
                if (SHOWN[kind] != this) return; // another one shows meanwhile
                line.fBD(); // builds its widget again
                InfoSplitter.layoutInfoAgain();
            } catch (Throwable t) {
                PopupBrowser.log("could not build the location again", t);
            }
        }));
    }

    void add(dBC name) {
        names++;
        this.name = new WeakReference<>(name);
        name.a_((HLP) new SYP(0, width));
    }

    /** After this layout: the names get the line's width, if that changed. */
    static void fitLater() {
        if (waiting) return;
        waiting = true;
        drf.EO().asyncExec(() -> {
            waiting = false;
            try {
                for (FolderNames location : SHOWN) if (location != null) location.fit();
            } catch (Throwable t) {
                PopupBrowser.log("could not fit the location", t);
            }
        });
    }

    /** The height of a further line of folder names, in units, and the most of them the info pane makes room for. */
    private static final int LINE = 17, MOST_LINES = 5;
    /** How many lines the location at full width has after its first. */
    private static volatile int furtherLines;

    /** The room those need, in units. */
    static int furtherHeight() {
        return furtherLines * LINE;
    }

    /** Counts the lines, and lets the info pane follow. */
    private void countLines(dYb line) {
        double height = line.cBV() / line.Lna(); // in units
        if (kind != 1 || height < 10) return; // not the one at full width, or not laid out yet
        int first = around > AROUND ? 23 : 38; // the first line's height, with the label before or above it
        int lines = (int) Math.max(0, Math.min(MOST_LINES, Math.round((height - first) / LINE)));
        if (lines == furtherLines) return;
        furtherLines = lines;
        InfoSplitter.layoutInfoAgain();
    }

    private void fit() {
        dYb line = place.get();
        if (line == null) return;
        countLines(line);
        if (line.cBV() > 0) checkShown(line);
        int now = (int) (line.rtK() / line.Lna()) - around; // its width in pixels; pixels per unit
        if (now < 60) return; // not laid out yet
        if (now == width && !(tooLong && learnFont())) return; // the same
        LAST_WIDTH[kind] = now;
        line.fBD(); // builds its widget again
        width = now;
        InfoSplitter.layoutInfoAgain();
    }

    /** A size rule: the names may be long, but the pane can still get narrower than they are. */
    private static final class Narrow implements HLP {
        private static final long SMALLEST = 100; // pixels

        @Override public long beI(wQ1 content) { return content.Gef(); } // preferred
        @Override public long Gef(wQ1 content) { return Math.min(SMALLEST, content.beI()); } // smallest
        @Override public long sCA(wQ1 content) { return content.sCA(); } // largest
    }
}
