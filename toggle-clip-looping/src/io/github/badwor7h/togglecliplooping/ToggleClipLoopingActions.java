package io.github.badwor7h.togglecliplooping;

import bml.actions.ActionProvider;
import bml.actions.Actions;

/** "Toggle Clip Looping": a Bitwig action for Settings > Shortcuts and the Commander. */
public final class ToggleClipLoopingActions implements ActionProvider {
    @Override
    public void declare(Actions actions) {
        // Stored in users' shortcut settings: never change it.
        actions.action("toggle_clip_looping_run", "Toggle Clip Looping")
               .icon("loop_icon")
               .category("edit")
               .onRun(ToggleClipLooping::run);
    }
}
