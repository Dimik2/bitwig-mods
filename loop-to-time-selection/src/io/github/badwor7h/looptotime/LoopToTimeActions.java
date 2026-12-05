package io.github.badwor7h.looptotime;

import bml.actions.ActionProvider;
import bml.actions.Actions;
import bml.actions.Menu;
import com.bitwig.flt.widget.core.timeline.SYP; // what every timeline editor widget extends

/**
 * "Convert Loop to Time Selection" in the loop region's right-click menu, and an action bound on the timeline
 * editors only, so a key given to it stays Bitwig's own everywhere else.
 */
public final class LoopToTimeActions implements ActionProvider {
    @Override
    public void declare(Actions actions) {
        LoopToTime.log("version " + LoopToTime.VERSION);
        // Stored in users' shortcut settings: never change it.
        actions.action("loop_to_time_selection_convert", "Convert Loop to Time Selection")
               .icon("time_selection_icon")
               .category("arranger")
               .bindOn(SYP.class)
               .in(Menu.selection("loop_region"))
               .onRun(LoopToTime::run);
    }
}
