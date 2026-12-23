package io.github.badwor7h.popupbrowser;

import bitwig.obf.cCX; // the play and stop icon Bitwig shows over a sound's row
import bitwig.obf.cGa; // a sound's row with that icon; dNa() = it's playing
import bitwig.obf.dEm; // a list of results
import bitwig.obf.dEq; // the list's own mouse handler: selects, drags and inserts results
import bitwig.obf.dLf; // a mouse press
import bitwig.obf.dLg; // a mouse release
import bitwig.obf.dtt; // a mouse handler
import bitwig.obf.dwF; // a widget
import bitwig.obf.eqw; // modifier keys
import bitwig.obf.eqx; // a mouse button

/**
 * The play and stop icon of a sound in the results. It takes the place of the sound's own icon while it shows, so it never
 * covers the name, the star or the collections. A click plays or stops; everything else the mouse does there reaches the row
 * as usual, so sounds can still be dragged by their icon.
 */
final class PlayButton extends cCX {
    /** The left space that puts its picture in the middle of the sound's icon, in units: icon at 3, 17 wide; picture at 8, 9 wide. */
    private static final int LEFT = -1;

    private dwF icon;
    private cGa sound;
    private dEm results;
    private boolean shown;

    private PlayButton() {
    }

    /** As Bitwig makes its own. */
    static PlayButton create() {
        PlayButton button = new PlayButton();
        button.XzC();
        button.H_();
        return button;
    }

    /** Puts the button of this row over this icon. */
    static void place(cGa sound, dwF icon, dEm results) {
        if (!(sound.unz instanceof PlayButton button)) return; // unz: the row's play icon
        sound.Anf.GwM(LEFT); // Anf: what holds it; GwM: the space at its left
        button.Bqk(0f); // horizontal place: 0 = left, Bitwig's is 1
        button.sound = sound;
        button.results = results;
        button.icon = icon;
        button.showIcon();
    }

    /** Bitwig shows it while the mouse is over the row and while the sound plays. */
    @Override
    public void t_(boolean visible) {
        super.t_(visible);
        shown = visible;
        showIcon();
    }

    private void showIcon() {
        if (icon != null) icon.eLj(shown ? 0 : 1); // opacity
    }

    /** The handler for the mouse over it. Bitwig's own only plays and stops, so nothing could be dragged from there. */
    @Override
    public dtt Gef(eqx mouse, double x, double y, eqw keys, int clicks) {
        if (icon == null || JrT() == null) return super.Gef(mouse, x, y, keys, clicks); // JrT(): what a click does
        if (mouse != eqx.beI || !eqw.sCA.equals(keys) || results.Bqk == null) return null; // other buttons and keys: the row's own
        double left = x, top = y;
        dwF widget = this;
        while (widget != null && widget != results) {
            left += widget.um();
            top += widget.KLw();
            widget = widget.oRH();
        }
        if (widget == null) return null;
        Press press = new Press();
        press.beI(results, mouse, left, top, keys); // it's the list's handler, so its places are the list's
        return press;
    }

    /** The list's handler, that also plays or stops when the mouse is released where it was pressed. */
    private final class Press extends dEq {
        /** How far the mouse may move during a click, in pixels. */
        private static final double STILL = 6;

        private double x, y;
        private boolean wasPlaying;

        Press() {
            super(results);
        }

        @Override
        public void beI(dLf press) {
            x = press.wLf();
            y = press.dvk();
            wasPlaying = sound.dNa(); // before selecting it, which can start it
            super.beI(press);
        }

        @Override
        public void beI(dLg release) {
            boolean click = Math.hypot(release.wLf() - x, release.dvk() - y) < STILL;
            super.beI(release);
            try {
                if (click && sound.dNa() == wasPlaying && JrT() != null) JrT().run();
            } catch (Throwable t) {
                PopupBrowser.log("could not play or stop a sound", t);
            }
        }

        /** The text at the mouse. */
        @Override
        public String beI(double x, double y, eqw keys) {
            return sound.dNa() ? "Stop" : "Play";
        }
    }
}
