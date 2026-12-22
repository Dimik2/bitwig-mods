package io.github.badwor7h.muteonintimeselection;

import bml.actions.ActionProvider;
import bml.actions.Actions;

/** "Mute On in Time Selection": a Bitwig action for Settings > Shortcuts and the Commander. */
public final class MuteOnInTimeSelectionActions implements ActionProvider {
    @Override
    public void declare(Actions actions) {
        MuteOnInTimeSelection.log("version " + MuteOnInTimeSelection.VERSION);
        // Stored in users' shortcut settings: never change it.
        actions.action("mute_on_in_time_selection_run", "Mute On in Time Selection")
               .icon("mute_icon")
               .category("arranger")
               .onRun(MuteOnInTimeSelection::run);
    }
}
