package io.github.badwor7h.randomsample;

import bml.actions.ActionProvider;
import bml.actions.Actions;
import bml.actions.Menu;

/**
 * Two Bitwig actions with the dice icon. "Insert Random Sample from Browser Results": for a shortcut
 * and the Commander, and a right-click row over empty arranger time or an empty Sampler. "Replace with
 * Random Sample from Browser Results": the right-click row over an arranger clip or a Sampler with
 * a sample (the shortcut replaces there too).
 */
public final class RandomSampleActions implements ActionProvider {
    @Override
    public void declare(Actions actions) {
        RandomSample.log("version " + RandomSample.VERSION);
        // IDs are stored in users' shortcut settings: never change them.
        actions.action(RandomSample.ACTION_ID, RandomSample.LABEL)
               .icon("dice_icon")
               .category("browser")
               .in(Menu.SELECTION)
               .visibleWhen(RandomSample::insertVisible)
               .onRun(RandomSample::run);
        // A full action (not menu-only), so Bitwig knows it and the Sampler waveform's own menu can show its dice icon.
        actions.action(RandomSample.REPLACE_ID, RandomSample.REPLACE_LABEL)
               .icon("dice_icon")
               .category("browser")
               .in(Menu.SELECTION)
               .visibleWhen(RandomSample::replaceVisible)
               .onRun(RandomSample::run);
    }
}
