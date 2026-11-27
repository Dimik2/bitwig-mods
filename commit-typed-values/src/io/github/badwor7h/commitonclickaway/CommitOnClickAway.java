package io.github.badwor7h.commitonclickaway;

import bitwig.obf.dMZ; // the popup a number field opens when you type into it
import bitwig.obf.dMz; // the popup other text fields open
import bitwig.obf.dou; // the pointer state the popups check when they close
import bitwig.obf.dtt; // a pointer press in progress
import bml.api.At;
import bml.api.Bml;
import bml.api.Hook;

/**
 * Fields: Click Away Keeps Typed Value.
 *
 * When a field's typing popup closes because of a mouse press, Bitwig throws the
 * typed text away. These hooks make that check report "no press", so the popup
 * commits the text as if Enter had been pressed. Escape still cancels: it sets the
 * popup's cancelled flag itself and never reaches the replaced call.
 */
public final class CommitOnClickAway {
    static final Bml.Mod MOD = Bml.mod("commit-typed-values");
    private static volatile boolean announced;

    private CommitOnClickAway() {
    }

    /** Number fields: the press check in dMZ.wBT(). */
    @Hook(id = "number-popup-click-away", target = dMZ.class, method = "wBT()V",
          at = At.REPLACE_CALL, callOwner = dou.class, call = "wGt()Ldtt;", occurrence = 1)
    public static dtt numberPopupClickAway(dou pointer) {
        announce();
        return null; // no press: commit the typed value
    }

    /** Other text fields: the press check in dMz.fpX(). */
    @Hook(id = "text-popup-click-away", target = dMz.class, method = "fpX()V",
          at = At.REPLACE_CALL, callOwner = dou.class, call = "wGt()Ldtt;", occurrence = 1)
    public static dtt textPopupClickAway(dou pointer) {
        announce();
        return null; // no press: commit the typed value
    }

    /** One log line per session, so the log shows the hooks are live. */
    private static void announce() {
        if (!announced) {
            announced = true;
            MOD.log("active: click-away commits typed values");
        }
    }
}
