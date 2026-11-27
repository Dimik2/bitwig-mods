package io.github.badwor7h.exportsections;

import bitwig.obf.lKW; // the Export Audio task

/** One section: Bitwig's own Export Audio task with that section's range and files. */
public final class SectionPassTask extends lKW {
    private final SectionQueue queue;
    private final int pass;
    private boolean completed;

    SectionPassTask(SectionQueue queue, int pass) {
        super(queue.document, queue.tracks, queue.passes.get(pass).paths(), queue.wave,
              queue.passes.get(pass).from(), queue.passes.get(pass).to());
        this.queue = queue;
        this.pass = pass;
        if (!queue.isLast(pass)) {
            ((lKW) this).beI = null; // the folder Bitwig opens when done: only after the last section
        }
    }

    /** The progress window's text. */
    @Override
    public String beI() {
        return "Exporting " + queue.passes.get(pass).name() + " (" + (pass + 1) + " of " + queue.count() + ")";
    }

    /** Bitwig's warning about missing or deactivated plug-ins: before the first section only. */
    @Override
    public boolean wGt() {
        return pass == 0 && super.wGt();
    }

    /** Cancelled: no further sections. */
    @Override
    public void iMb() {
        queue.cancel();
        super.iMb();
    }

    /** The pass ended: Bitwig's completion, then the next section. */
    @Override
    public void beI(boolean success, String message) {
        if (completed) return;
        completed = true;
        boolean next = false;
        try {
            super.beI(success, message);
            next = queue.passDone(pass, success);
        } catch (Throwable t) {
            ExportSections.log("section " + (pass + 1) + ": completion failed", t);
            queue.ended();
            next = false;
        }
        if (next) queue.scheduleNext();
    }
}
