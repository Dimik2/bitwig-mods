package io.github.badwor7h.instantpreview;

import bml.api.At;
import bml.api.Bml;
import bml.api.Hook;
import com.bitwig.flt.document.core.master.file_preview.bNN;
import com.bitwig.ramona.core.ClS;
import bitwig.obf.Jy;
import bitwig.obf.Fx;
import bitwig.obf.tpA;

/**
 * Browser: Instant Sample Preview (names: Bitwig 6.1.7, macOS).
 *
 * 1. The browser's search session passes a new selection on (to the preview, the info panel …)
 *    at once only if 300 ms have passed since the last one; otherwise it waits until the
 *    selection has been still for 300 ms. Fast arrowing therefore never previewed. Made 0 ms.
 * 2. The preview player waits 100 ms after a quick follow-up selection before loading. Made 20 ms.
 * 3. In "Sync to project" mode the preview player loads each file twice (the second time for an
 *    accurate tempo) before playing. It now plays after the first load.
 */
public final class InstantPreview {
    static final String ID = "browser-instant-sample-preview";
    static final String VERSION = "1.0.1";
    static final Bml.Mod MOD = Bml.mod(ID);

    static final int SELECTION_WAIT_MS = 0;
    static final long PREVIEW_WAIT_MS = 20;

    // 1. Jy.Gef(CT) creates the browser's selection throttle once: Fx.beI(300) (6.1.10: Jv.PDZ(Dd), FD.sxw)
    @Hook(target = Jy.class, method = "Gef(LCT;)V", at = At.REPLACE_CALL,
            callOwner = Fx.class, call = "beI(I)LtpA;", occurrence = 1, id = "selection-wait")
    public static tpA selectionWait(int ms) {
        MOD.log(VERSION + ": browser selection wait " + ms + " ms -> " + SELECTION_WAIT_MS + " ms");
        return Fx.beI(SELECTION_WAIT_MS);
    }

    // 2. bNN.Gef(String, boolean) creates the preview player's own wait once: ClS.beI(100) (6.1.10: A1A.PDZ, znd.sxw)
    @Hook(target = bNN.class, method = "Gef(Ljava/lang/String;Z)V", at = At.REPLACE_CALL,
            callOwner = ClS.class, call = "beI(J)LtpA;", occurrence = 1, id = "preview-wait")
    public static tpA previewWait(ClS ui, long ms) {
        MOD.log(VERSION + ": preview wait " + ms + " ms -> " + PREVIEW_WAIT_MS + " ms");
        return ui.beI(PREVIEW_WAIT_MS);
    }

    // 3. After the first load: "can the file be reloaded to obtain an accurate tempo?" -> no
    @Hook(target = bNN.class, method = "beI(Ljava/lang/String;ZLKpw;Z)V", at = At.REPLACE_CALL,
            callOwner = bNN.class, call = "Xit", occurrence = 1, id = "no-tempo-reload")
    public static boolean noTempoReload(bNN player) {
        return false;
    }
}
