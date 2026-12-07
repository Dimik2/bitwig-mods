import bml.api.At;
import bml.api.Bml;
import bml.api.Hook;

/**
 * Interface: Transport Display Shape.
 *
 * Bitwig's transport bar builds its black display (tempo, position, key) in
 * aDi.beI(aDs, bMt, Pv): a doV box drawn with the "Rounded (Large)" frame (radius 8),
 * padded -1 at top and bottom around content that needs 42 units, so it ends up
 * taller and rounder than the button groups beside it ("Button" frames, radius 2.5,
 * height aDi.kwH(), padded 2 at top and bottom in a row that doesn't centre).
 *
 * Three calls in that one method are replaced, and nothing else:
 * - the frame becomes Bitwig's own "Display Frame" (radius 2.5, what doV.MgQ uses for
 *   Bitwig's other black displays);
 * - the box's top/bottom padding goes from -1 to -3, so the box can shrink to 37 while
 *   the content keeps its 43 units, centred;
 * - the display gets the buttons' height rule and the same 2 + 2 the button groups get,
 *   and loses its 2 + 2 side padding;
 * - in aDi.Gef(aCZ, aDs, boolean), the button blocks left and right of the display are
 *   padded 6 instead of 8 on the display's side, so with the row's own spacing of 2 the
 *   gap is 8, the same as between button groups.
 * Colours are untouched, so themes still apply.
 *
 * Names are Bitwig 6.1.7's (macOS).
 */
public final class TransportDisplayShape {
    static final String ID = "transport-display-shape";
    static final String VERSION = "0.1.1";
    static final Bml.Mod MOD = Bml.mod(ID);
    private static final String TARGET =
        "beI(LaDs;Lcom/bitwig/flt/document/core/iface/bMt;Lcom/bitwig/ramona/core/Pv;)LdwF;";

    private TransportDisplayShape() {
    }

    /** The display's frame: "Display Frame" (radius 2.5) instead of "Rounded (Large)" (radius 8). */
    @Hook(id = "display-frame", target = aDi.class, method = TARGET,
          at = At.REPLACE_CALL, callOwner = egi.class, call = "mEL()Lege;", occurrence = 1)
    public static ege displayFrame(egi frames) {
        try {
            return frames.qJX();
        } catch (Throwable t) {
            MOD.log("frame: kept Bitwig's (" + t + ")");
            return frames.mEL();
        }
    }

    /** The black box: padding 5, 5, -1, -1 (left, right, top, bottom) becomes 5, 5, -3, -3. */
    @Hook(id = "display-box", target = aDi.class, method = TARGET,
          at = At.REPLACE_CALL, callOwner = doV.class, call = "beI(LdwF;IIII)LdoV;", occurrence = 1)
    public static doV displayBox(dwF content, int left, int right, int top, int bottom) {
        return doV.beI(content, left, right, Math.min(top, -3), Math.min(bottom, -3));
    }

    /** The whole display: the buttons' height, and 2 at top and bottom like the button groups. */
    @Hook(id = "display-height", target = aDi.class, method = TARGET,
          at = At.REPLACE_CALL, callOwner = doV.class, call = "beI(LdwF;IIII)LdoV;", occurrence = 2)
    public static doV displayHeight(dwF content, int left, int right, int top, int bottom) {
        doV d = doV.beI(content, 0, 0, Math.max(top, 2), Math.max(bottom, 2));
        try {
            content.Gef(aDi.kwH());
            log("active: display padding 0, 0, 2, 2 + button height");
        } catch (Throwable t) {
            MOD.log("height: kept Bitwig's (" + t + ")");
        }
        return d;
    }

    private static final String BAR = "Gef(LaCZ;LaDs;Z)V";

    /** The button block left of the display: padding 8, 8, 2, 2 becomes 8, 6, 2, 2. */
    @Hook(id = "gap-left", target = aDi.class, method = BAR,
          at = At.REPLACE_CALL, callOwner = doV.class, call = "beI(LdwF;IIII)LdoV;", occurrence = 1)
    public static doV gapLeft(dwF content, int left, int right, int top, int bottom) {
        int r = Math.max(0, right - 2);
        log("gap left: right padding " + right + " -> " + r);
        return doV.beI(content, left, r, top, bottom);
    }

    /** The button block right of the display: padding 8, 8, 2, 2 becomes 6, 8, 2, 2. */
    @Hook(id = "gap-right", target = aDi.class, method = BAR,
          at = At.REPLACE_CALL, callOwner = doV.class, call = "beI(LdwF;IIII)LdoV;", occurrence = 2)
    public static doV gapRight(dwF content, int left, int right, int top, int bottom) {
        int l = Math.max(0, left - 2);
        log("gap right: left padding " + left + " -> " + l);
        return doV.beI(content, l, right, top, bottom);
    }

    static void log(String s) {
        MOD.log(s);
    }
}
