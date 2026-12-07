package io.github.badwor7h.instantpreview;

import bml.api.At;
import bml.api.Bml;
import bml.api.Hook;
import com.bitwig.flt.document.core.master.file_preview.A1A;
import com.bitwig.ramona.core.znd;
import bitwig.obf.Jv;
import bitwig.obf.FD;
import bitwig.obf.qd2;

/**
 * Browser: Instant Sample Preview (names: Bitwig 6.1.10, macOS).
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
    static final String VERSION = "1.0.0";
    static final Bml.Mod MOD = Bml.mod(ID);

    static final int SELECTION_WAIT_MS = 0;
    static final long PREVIEW_WAIT_MS = 20;

    // 1. Jv.PDZ(Dd) creates the browser's selection throttle once: FD.sxw(300)
    @Hook(target = Jv.class, method = "PDZ(LDd;)V", at = At.REPLACE_CALL,
            callOwner = FD.class, call = "sxw(I)Lqd2;", occurrence = 1, id = "selection-wait")
    public static qd2 selectionWait(int ms) {
        MOD.log(VERSION + ": browser selection wait " + ms + " ms -> " + SELECTION_WAIT_MS + " ms");
        return FD.sxw(SELECTION_WAIT_MS);
    }

    // 2. A1A.PDZ(String, boolean) creates the preview player's own wait once: znd.sxw(100)
    @Hook(target = A1A.class, method = "PDZ(Ljava/lang/String;Z)V", at = At.REPLACE_CALL,
            callOwner = znd.class, call = "sxw(J)Lqd2;", occurrence = 1, id = "preview-wait")
    public static qd2 previewWait(znd ui, long ms) {
        MOD.log(VERSION + ": preview wait " + ms + " ms -> " + PREVIEW_WAIT_MS + " ms");
        return ui.sxw(PREVIEW_WAIT_MS);
    }

    // 3. After the first load: "can the file be reloaded to obtain an accurate tempo?" -> no
    @Hook(target = A1A.class, method = "sxw(Ljava/lang/String;ZLOVJ;Z)V", at = At.REPLACE_CALL,
            callOwner = A1A.class, call = "NbB", occurrence = 1, id = "no-tempo-reload")
    public static boolean noTempoReload(A1A player) {
        return false;
    }
}
