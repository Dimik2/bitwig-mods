package io.github.badwor7h.randomsample;

import bitwig.obf.ava; // a sampler's sample view (the waveform area): builds its right-click menu
import bitwig.obf.avM; // the sliced sample view (its subclass avD)
import bitwig.obf.avw; // the single sample view (its subclass avt)
import bitwig.obf.dMt; // a menu being built
import bml.api.Arg;
import bml.api.At;
import bml.api.Hook;
import bml.api.This;

/**
 * Adds "Insert Random Sample from Browser Results" to the right-click menu of a Sampler's sample view (the menu with
 * Clear sample resource, Sample settings and Conversions), after Bitwig's own rows. That menu isn't
 * one the action framework reaches, so this hooks its builder.
 */
public final class SampleViewMenu {
    private SampleViewMenu() { }

    // ava.beI(dMt, double, double, eqw) builds the menu. A BEFORE_RETURN hook on it failed Bitwig's
    // class verification (dev.8: the menu argument isn't held at its last return). Instead, an
    // override in each of its two subclasses: Bitwig's method runs, then the row is added.
    @Hook(target = avw.class, method = "beI(LdMt;DDLeqw;)V", at = At.OVERRIDE_AFTER_SUPER, id = "single-sample-view-menu")
    public static void addRowSingle(@This avw view, @Arg(0) dMt menu) {
        addRow(view, menu);
    }

    @Hook(target = avM.class, method = "beI(LdMt;DDLeqw;)V", at = At.OVERRIDE_AFTER_SUPER, id = "sliced-sample-view-menu")
    public static void addRowSliced(@This avM view, @Arg(0) dMt menu) {
        addRow(view, menu);
    }

    static void addRow(ava view, dMt menu) {
        try {
            Pointer.Mouse mouse = Pointer.mouse(view); // where the right-click was
            menu.fpX();                                // a separator
            Runnable run = () -> RandomSample.runAt(view, mouse);
            // Replace when the Sampler has a sample, else Insert; the registered action gives the row its label and dice icon
            RandomSample.Plan plan = mouse == null ? null : RandomSample.plan(mouse, RandomSample.content(new java.io.File("random.wav")));
            boolean replaces = plan == null || plan.replaces();
            String id = replaces ? RandomSample.REPLACE_ID : RandomSample.ACTION_ID;
            bitwig.obf.dom action = bitwig.obf.drf.EO().mEL(id);
            if (action != null) menu.Gef(action, run);
            else menu.beI(replaces ? RandomSample.REPLACE_LABEL : RandomSample.LABEL, run);
            RandomSample.log("sample view menu: row added (" + view.getClass().getName() + ")");
        } catch (Throwable t) {
            RandomSample.log("adding the row to the sample view's menu failed", t);
        }
    }
}
