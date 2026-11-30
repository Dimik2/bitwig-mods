package io.github.badwor7h.elevenlabs;

import bitwig.obf.MNh; // a value-change event
import bitwig.obf.NVD; // a value listener
import bitwig.obf.SBo; // a number value a number field shows and edits

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** A number value for a slider or number field (from Export Cue Sections). */
class Num implements SBo {
    private final List<NVD> listeners = new CopyOnWriteArrayList<>();
    final double min;
    final double max;
    private volatile double value;
    Runnable onEdit;
    /** Shown only: typing and dragging are ignored (From). The mod still sets it with set(). */
    volatile boolean readOnly;

    Num(double min, double max, double value) {
        this.min = min;
        this.max = max;
        this.value = clamp(value);
    }

    private double clamp(double v) {
        if (Double.isNaN(v)) return min;
        return Math.max(min, Math.min(max, v));
    }

    double get() {
        return value;
    }

    void set(double v) {
        double next = clamp(v);
        double old = value;
        if (Double.compare(old, next) == 0) return;
        value = next;
        MNh event = new MNh(this, Double.valueOf(old), Double.valueOf(next));
        for (NVD l : listeners) {
            try { l.eventOccurred(event); } catch (Throwable ignored) { }
        }
        Runnable r = onEdit;
        if (r != null) r.run();
    }

    /** Shown and edited as a whole number (a percentage). */
    boolean whole;

    @Override public Object getValue() { return whole ? (Object) Integer.valueOf((int) Math.round(value)) : Double.valueOf(value); }
    /** An edit from the field: ignored while read-only. */
    private void edit(double v) {
        if (readOnly) {
            // Tell the field the value is unchanged, so it shows it again instead of what was typed.
            MNh event = new MNh(this, Double.valueOf(value), Double.valueOf(value));
            for (NVD l : listeners) {
                try { l.eventOccurred(event); } catch (Throwable ignored) { }
            }
            return;
        }
        set(v);
    }

    @Override public boolean isSettable() { return !readOnly; }
    @Override public void setValue(Object v) { if (v instanceof Number n) edit(n.doubleValue()); }
    @Override public boolean isObservable() { return true; }
    @Override public Number getMinValue() { return Double.valueOf(min); }
    @Override public Number getMaxValue() { return Double.valueOf(max); }
    @Override public int getIntegerValue() { return (int) Math.round(value); }
    @Override public long getLongValue() { return Math.round(value); }
    @Override public double getDoubleValue() { return value; }
    @Override public void setIntegerValue(int v) { edit(v); }
    @Override public void setLongValue(long v) { edit(v); }
    @Override public void setFloatValue(float v) { edit(v); }
    @Override public void setDoubleValue(double v) { edit(v); }
    @Override public void addListener(NVD l) { listeners.add(l); }
    @Override public void removeListener(NVD l) { listeners.remove(l); }
}
