package io.github.badwor7h.missingfiles;

import bml.actions.ActionProvider;
import bml.actions.Actions;

/**
 * Registers Show Clips in Arrangement as a Bitwig action, so the row this mod adds to the file list's
 * menu gets its label and icon from it. Run from the Commander or a shortcut, it says where to use it.
 */
public final class MissingFilesActions implements ActionProvider {
    @Override
    public void declare(Actions actions) {
        // The ID is stored in users' shortcut settings: never change it.
        actions.action(ShowClips.ACTION_ID, ShowClips.LABEL)
               .icon("clip_icon")
               .category("arranger")
               .onRun(context -> MissingFiles.toast("Right-click a file in the Project panel's file list to show its clips"));
    }
}
