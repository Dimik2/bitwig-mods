package io.github.badwor7h.closepluginwindows;

import bml.actions.ActionProvider;
import bml.actions.Actions;

/** The action, with no menu item: give it a key in Settings > Shortcuts. */
public final class ClosePluginWindowsActions implements ActionProvider {
    @Override
    public void declare(Actions actions) {
        ClosePluginWindows.log("version " + ClosePluginWindows.VERSION);
        // Stored in users' shortcut settings: never change it.
        actions.action("close_plugin_windows_toggle", "Close / Reopen All Plug-in Windows")
               .category("window")
               .onRun(ClosePluginWindows::run);
    }
}
