package io.github.badwor7h.resizablesends;

import bitwig.obf.aPc; // the Track Inspector
import bitwig.obf.dXL; // a row or column of widgets
import bitwig.obf.dwF; // a widget
import bml.api.At;
import bml.api.Bml;
import bml.api.Hook;
import bml.api.Return;

/**
 * Bitwig builds the lower part of the Track Inspector as one column: expression range, the device chain's tabs,
 * the track's input and output, then a row with the sends and the channel strip. That last row is held between
 * 120 and 248 units high. This mod leaves the row out of the column and puts Bitwig's own splitter between the
 * column and the row, so the line between them can be dragged.
 */
public final class ResizableSends {
    static final String ID = "resizable-sends-device-chain";
    static final String VERSION = "0.1.0";
    private static final Bml.Mod MOD = Bml.mod(ID);

    /** The method that builds the column. */
    private static final String BUILD = "beI(Lcom/bitwig/flt/document/core/iface/Pb1;)LdwF;";

    /** The sends and channel strip row of the column being built on this thread. */
    private static final ThreadLocal<dwF> STRIP = new ThreadLocal<>();

    private ResizableSends() { }

    /** Bitwig adds the sends and channel strip row to the column: kept aside instead. */
    @Hook(target = aPc.class, method = BUILD, at = At.REPLACE_CALL,
            callOwner = dXL.class, call = "IvP(LdwF;)V", occurrence = 1, id = "keep-strip-aside")
    public static void keepStripAside(dXL column, dwF strip) {
        STRIP.set(strip);
    }

    /** The finished column, and below it the row, with a splitter between them. */
    @Hook(target = aPc.class, method = BUILD, at = At.WRAP_RETURN, id = "add-splitter")
    public static dwF addSplitter(@Return dwF column) {
        dwF strip = STRIP.get();
        STRIP.remove();
        if (strip == null) return column;
        try {
            return new SectionSplitter((dXL) column, strip);
        } catch (Throwable t) {
            log("could not add the splitter", t);
            ((dXL) column).IvP(strip); // as Bitwig does
            return column;
        }
    }

    // ---------------------------------------------------------------- the saved height

    private static final String HEIGHT = "strip_height";
    private static volatile int height = Integer.MIN_VALUE;

    /** The height the user dragged the lower part to, in Bitwig's units; -1: never dragged, or reset. */
    static int savedHeight() {
        int h = height;
        if (h == Integer.MIN_VALUE) {
            try {
                h = MOD.settings().getInt(HEIGHT, -1);
            } catch (Throwable t) {
                h = -1;
            }
            height = h;
        }
        return h;
    }

    static void saveHeight(int h) {
        height = h;
        try {
            MOD.settings().putInt(HEIGHT, h);
        } catch (Throwable t) {
            log("could not save the height", t);
        }
    }

    // ---------------------------------------------------------------- log

    static void log(String message, Throwable t) {
        MOD.log(message, t);
    }
}
