package io.github.badwor7h.commitonclickaway;

import bitwig.obf.dLC; // the popup a number field opens when you type into it
import bitwig.obf.dLd; // the popup other text fields open
import bitwig.obf.dnf; // the pointer state the popups check when they close
import bitwig.obf.drX; // a pointer press in progress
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
 *
 * Names are Bitwig 6.1.4's (macOS), so BML translates the mod to every supported
 * version and platform.
 */
public final class CommitOnClickAway {
    static final Bml.Mod MOD = Bml.mod("commit-typed-values");
    private static volatile boolean announced;

    private CommitOnClickAway() {
    }

    /** Number fields: the press check in the popup's close method. */
    @Hook(id = "number-popup-click-away", target = dLC.class, method = "ztx()V",
          at = At.REPLACE_CALL, callOwner = dnf.class, call = "eLY()LdrX;", occurrence = 1)
    public static drX numberPopupClickAway(dnf pointer) {
        announce();
        return null; // no press: commit the typed value
    }

    /** Other text fields: the press check in the popup's close method. */
    @Hook(id = "text-popup-click-away", target = dLd.class, method = "ELS()V",
          at = At.REPLACE_CALL, callOwner = dnf.class, call = "eLY()LdrX;", occurrence = 1)
    public static drX textPopupClickAway(dnf pointer) {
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
