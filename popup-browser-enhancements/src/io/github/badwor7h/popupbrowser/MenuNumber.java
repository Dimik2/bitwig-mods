package io.github.badwor7h.popupbrowser;

import bitwig.obf.MNh; // a value-change event
import bitwig.obf.NVD; // a value listener
import bitwig.obf.SBo; // a number value a slider shows and edits
import bitwig.obf.Xyf; // Bitwig's sizes
import bitwig.obf.dLL; // a menu line with a text and something at the right
import bitwig.obf.dLt; // makes a widget for a value
import bitwig.obf.dMt; // a menu
import bitwig.obf.dOD; // a slider
import bitwig.obf.dXL; // widgets in a row or a column
import bitwig.obf.dYb; // a place whose widget follows a value
import bitwig.obf.doI; // a widget's base class: ties properties to values
import bitwig.obf.doV; // space around a widget
import bitwig.obf.dwy; // a one-line text
import bitwig.obf.ekS; // a colour, as widgets take it
import bitwig.obf.HLP; // a size rule

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.IntConsumer;

/** A whole number changed with a slider in a menu, as "Grid Intensity" in Bitwig's editor menu. */
final class MenuNumber implements SBo {
    private final List<NVD> listeners = new CopyOnWriteArrayList<>();
    private final int min, max;
    private final IntConsumer changed;
    private volatile int value;

    private MenuNumber(int min, int max, int value, IntConsumer changed) {
        this.min = min;
        this.max = max;
        this.value = value;
        this.changed = changed;
    }

    /** Adds a line with a text, the number and a slider. */
    static void slider(dMt menu, String name, int min, int max, int now, IntConsumer changed) {
        MenuNumber value = new MenuNumber(min, max, now, changed);
        dLL line = menu.beI(name);
        dOD bar = dOD.IKw();
        doI.beI(bar.FyV(), value); // its position
        bar.fmw(true); // whole steps
        bar.nhI(min);
        bar.IvP(max);
        bar.LRq(false);
        doV frame = doV.MgQ(bar, 2);
        frame.a_((HLP) Xyf.scr); // its width, as Bitwig's
        frame.Gef((HLP) Xyf.beI); // its height
        dYb number = dYb.IKw(); // follows the value
        number.beI((dLt) v -> {
            dwy text = dwy.LYs(String.valueOf(v));
            text.sCA((ekS) menu.mum().DYQ()); // its colour: "Lighter Text", as the menu's texts
            return text;
        });
        doI.beI(number.MvA(), value);
        dXL right = dXL.BBg(6);
        right.unz(0.5f); // centred vertically
        right.IvP(number);
        right.IvP(frame);
        line.sCA(doV.beI(right, 0, 8, 0, 0));
    }

    private void set(double wanted) {
        int next = (int) Math.max(min, Math.min(max, Math.round(wanted))), old = value;
        if (next == old) return;
        value = next;
        MNh event = new MNh(this, Integer.valueOf(old), Integer.valueOf(next));
        for (NVD listener : listeners) listener.eventOccurred(event);
        changed.accept(next);
    }

    @Override public Object getValue() { return Integer.valueOf(value); }
    @Override public boolean isSettable() { return true; }
    @Override public void setValue(Object v) { if (v instanceof Number n) set(n.doubleValue()); }
    @Override public boolean isObservable() { return true; }
    @Override public Number getMinValue() { return Integer.valueOf(min); }
    @Override public Number getMaxValue() { return Integer.valueOf(max); }
    @Override public int getIntegerValue() { return value; }
    @Override public long getLongValue() { return value; }
    @Override public double getDoubleValue() { return value; }
    @Override public void setIntegerValue(int v) { set(v); }
    @Override public void setLongValue(long v) { set(v); }
    @Override public void setFloatValue(float v) { set(v); }
    @Override public void setDoubleValue(double v) { set(v); }
    @Override public void addListener(NVD listener) { listeners.add(listener); }
    @Override public void removeListener(NVD listener) { listeners.remove(listener); }
}
