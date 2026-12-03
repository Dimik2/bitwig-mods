package io.github.badwor7h.snapgrid;

import bml.preferences.Page;
import bml.preferences.PreferenceProvider;
import bml.preferences.Preferences;
import bml.preferences.Section;

/** Settings > Mods > Snap & Grid Controls: which parts of the mod are on. */
public final class Settings implements PreferenceProvider {
   @Override
   public void declare(Preferences preferences) {
      Page mods = preferences.page("mods", "Mods");
      Section section = preferences.section(mods, "snap_grid_controls", "Snap & Grid Controls");
      preferences.checkbox(Mod.SHOW_MODES, "Snap mode buttons: Grid, Grid Offset, Events (requires restart)")
                 .in(section)
                 .value(() -> Mod.on(Mod.SHOW_MODES), v -> Mod.set(Mod.SHOW_MODES, v));
      preferences.checkbox(Mod.SHOW_ADAPTIVE, "Adaptive Grid button (requires restart)")
                 .in(section)
                 .value(() -> Mod.on(Mod.SHOW_ADAPTIVE, false), v -> Mod.set(Mod.SHOW_ADAPTIVE, v));
      preferences.checkbox(Mod.DRAG_GRID, "Grid label in the scroll bar: drag for grid size (Alt/Option: subdivision), click for adaptive")
                 .in(section)
                 .value(() -> Mod.on(Mod.DRAG_GRID), v -> Mod.set(Mod.DRAG_GRID, v));
      preferences.checkbox(Mod.LABEL_OVER_ZOOM, "Grid label works under the scroll bar's zoom area")
                 .in(section)
                 .value(() -> Mod.on(Mod.LABEL_OVER_ZOOM), v -> Mod.set(Mod.LABEL_OVER_ZOOM, v));
   }
}
