package io.github.badwor7h.stripsilence;

import bitwig.obf.Arq; // a bounce
import bitwig.obf.bjv; // the arranger's timeline context
import bml.api.Arg;
import bml.api.At;
import bml.api.Hook;
import bml.api.This;

/** What the mod has to hear from Bitwig: the arranger's timeline context, and the end of a bounce. */
public final class StripSilenceHooks {
    private StripSilenceHooks() { }

    /**
     * Keeps the arranger's timeline context as Bitwig creates it (as the Cue-Based Arrangement Helper mod
     * does): a keyboard shortcut comes without a right-click selection, so it reads the arranger's own.
     */
    @Hook(target = bjv.class, method = "<init>", at = At.BEFORE_RETURN, id = "strip-silence-capture-timeline-context")
    public static void captureTimelineContext(@This bjv context) {
        StripSilence.timelineContextCreated(context);
    }

    /** A bounce has ended: finished, or cancelled or failed. (Its clips are in the arrangement since it began.) */
    @Hook(target = Arq.class, method = "beI(ZLjava/lang/String;)V", at = At.ENTRY, id = "strip-silence-bounce-ended")
    public static void bounceEnded(@This Arq job, @Arg(0) boolean finished) {
        StripSilence.guarded(() -> StripSilence.bounceEnded(job, finished));
    }
}
