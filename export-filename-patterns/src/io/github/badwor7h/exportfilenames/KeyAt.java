package io.github.badwor7h.exportfilenames;

import bitwig.obf.LCN;

/**
 * The project's key at a beat (0.9.6). The key is two parameters of the global track's tonal space,
 * Root Key and Scale (yrG.fek() → VVf, .qJX() → GrF; GrF.SQL() / GrF.af()). Key changes on the
 * timeline are their arranger automation: the lane is OnD.iUU().beI(param), and its timeline
 * (mIM.MgQ() → FPa) plays the points back through these callbacks, as the arranger's key painters
 * (bqv, bsa) read them. Without automation the parameter's own value (FOm()) holds everywhere.
 */
final class KeyAt implements bitwig.obf.nyK {
    private double value = Double.NaN;
    private int calls;

    @Override public void automationBeforeStartPointWillBePlayedBack(LCN p, double a, double b, double c) { set(p); }
    @Override public void automationWillBePlayedBack(LCN from, LCN to, double t) { set(to); }
    @Override public void automationSegmentWillBePlayedBack(LCN from, LCN to, double a, double b, double c) { set(from); }
    @Override public void automationAfterEndPointWillBePlayedBack(LCN p, double a, double b, double c) { set(p); }

    private void set(LCN p) {
        calls++;
        if (p != null) value = p.SQL();
    }

    /** A parameter's normalized value at a beat: its automation there, else its own value. */
    static double norm(bitwig.obf.yrG global, bitwig.obf.lpr param, double beat, StringBuilder diag) {
        double own = param.FOm();
        try {
            Object lane = global.iUU().beI((bitwig.obf.JxG) param);
            if (!(lane instanceof bitwig.obf.mIM m)) { if (diag != null) diag.append(" no lane"); return own; }
            bitwig.obf.FPa timeline = m.MgQ();
            if (timeline == null) { if (diag != null) diag.append(" no timeline"); return own; }
            KeyAt k = new KeyAt();
            timeline.beI(m.nhI(), beat, beat + 1e-4, o -> true, true, true, k);
            if (diag != null) diag.append(" calls ").append(k.calls).append(" value ").append(k.value);
            return k.calls == 0 || Double.isNaN(k.value) ? own : k.value;
        } catch (Throwable t) {
            if (diag != null) diag.append(" ").append(t);
            return own;
        }
    }

    /** The key at a beat as {root 0..11, short scale, long scale}, or null. */
    static Object[] key(com.bitwig.flt.document.core.master.CmH doc, double beat, StringBuilder diag) {
        bitwig.obf.yrG global = doc.jPe();
        bitwig.obf.VVf space = global.fek(); // the live tonal space (HDG() and friends build fresh defaults)
        bitwig.obf.GrF ks = space == null ? null : space.qJX();
        if (ks == null) return null;
        if (diag != null) diag.append(" root:");
        double root = norm(global, ks.SQL(), beat, diag);
        if (diag != null) diag.append(" scale:");
        double scale = norm(global, ks.af(), beat, diag);
        Object k = ks.beI(scale, root);
        if (!(k instanceof bitwig.obf.Uw key) || key.sCA == null) return null;
        return new Object[] {key.Gef & 0xff, key.sCA.MgQ, key.sCA.sCA};
    }
}
