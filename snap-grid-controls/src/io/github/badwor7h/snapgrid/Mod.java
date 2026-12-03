package io.github.badwor7h.snapgrid;

import bml.api.Bml;

/** The mod's handle in Patchbay: its settings and its log (Bitwig's log, prefixed with the mod ID). */
final class Mod {
   static final Bml.Mod MOD = Bml.mod("snap-grid-controls");
   static final String VERSION = "1.0.2";

   // Settings > Mods > Snap & Grid Controls
   static final String SHOW_MODES = "show_snap_modes";
   static final String DRAG_GRID = "drag_grid_label";
   static final String SHOW_ADAPTIVE = "show_adaptive_button";
   static final String LABEL_OVER_ZOOM = "grid_label_over_zoom_area";

   private Mod() {
   }

   static boolean on(String key) {
      return on(key, true);
   }

   static boolean on(String key, boolean byDefault) {
      try {
         return MOD.settings().getBoolean(key, byDefault);
      } catch (Throwable t) {
         return true;
      }
   }

   static void set(String key, boolean value) {
      try {
         MOD.settings().putBoolean(key, value);
         MOD.settings().flush();
      } catch (Throwable t) {
         log("could not save " + key, t);
      }
   }

   static void log(String message, Throwable t) {
      try {
         if (t == null) {
            MOD.log(message);
         } else {
            MOD.log(message, t);
         }
      } catch (Throwable ignored) {
      }
   }
}
