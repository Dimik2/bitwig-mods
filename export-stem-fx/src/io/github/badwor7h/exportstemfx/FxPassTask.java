package io.github.badwor7h.exportstemfx;

import bitwig.obf.lKW; // the Export Audio task

/** One FX version: Bitwig's own Export Audio task with this job's targets, range and files. */
public final class FxPassTask extends lKW {
    private final FxQueue queue;
    private final int pass;
    private boolean completed;

    FxPassTask(FxQueue queue, int pass) {
        super(queue.document, queue.jobs.get(pass).targets(), queue.jobs.get(pass).paths().toArray(new String[0]),
              queue.jobs.get(pass).wave(), queue.jobs.get(pass).from(), queue.jobs.get(pass).to());
        this.queue = queue;
        this.pass = pass;
        if (!queue.isLast(pass)) {
            ((lKW) this).beI = null; // the folder Bitwig opens when done: only after the last version
        }
    }

    /** The progress window's text. */
    @Override
    public String beI() {
        return "Exporting " + queue.jobs.get(pass).label() + " (" + (pass + 1) + " of " + queue.count() + ")";
    }

    /** Bitwig's warning about missing or deactivated plug-ins was shown for the regular export already. */
    @Override
    public boolean wGt() {
        return false;
    }

    @Override
    public void iMb() {
        queue.cancel();
        super.iMb();
    }

    @Override
    public void beI(boolean success, String message) {
        if (completed) return;
        completed = true;
        boolean next = false;
        try {
            super.beI(success, message);
            next = queue.passDone(pass, success);
        } catch (Throwable t) {
            ExportStemFx.log("FX version " + (pass + 1) + ": completion failed", t);
            next = false;
        } finally {
            if (!next) queue.restore();
        }
        if (next) queue.scheduleNext();
    }
}
