package io.github.badwor7h.snapgrid;

import bitwig.obf.*;
import com.bitwig.flt.widget.core.timeline.VKQ;
import com.bitwig.ramona.core.EO;
import com.bitwig.ramona.core.Pv;
import java.util.ArrayList;
import java.util.List;

/**
 * The snap mode buttons in the editor's side column. Bitwig 6 shows only the Time Snapping button there
 * and keeps the modes in the Settings menu (Time Snapping Options); Bitwig 5 had them as buttons.
 *
 * Each button is built as Bitwig builds its Snap button (lYN.beI(dXL, bkw)): a toggle made from the
 * mode's own action (dBC.Gef(dom), so Bitwig's icon, name and shortcut), bound to the mode's setting,
 * in the style of the editor's tool buttons, which dims the icon while off. The modes work on their
 * own, whether Time Snapping is on or off.
 *
 *   Grid         = Snap to Beat Grid               (toggle_absolute_grid_snapping, snap_absolute.svg)
 *   Grid Offset  = Snap Relative to Original Event (toggle_relative_grid_snapping, snap_relative.svg)
 *   Events       = Snap to Other Events            (toggle_object_snapping, snap_to_objects.svg)
 *   Adaptive     = Adaptive beat grid              (toggle_adaptive_grid, snap_adaptive.svg; setting, off by default)
 *
 * Order: Follow Playback above Snap (as in Bitwig's Settings menu), the modes right under Snap, then
 * whatever else the editor has (the audio editors add Auto-Fades). The buttons are found by what they
 * are (Snap by its action, Follow Playback by its icon), not by position, and put in order again once
 * the editor has finished building its column.
 */
final class SnapStrip {
   static final String FOLLOW_ICON = "follow_playback.svg";

   private SnapStrip() {
   }

   static void add(dXL column, bkw settings) {
      if (column == null || settings == null) {
         return;
      }
      List<dBC> modes = new ArrayList<>();
      Kt2 snap = settings.mR_().fV_();
      if (Mod.on(Mod.SHOW_MODES)) {
         modes.add(mode(VKQ.byf, snap.Anf()));   // Grid
         modes.add(mode(VKQ.Bqk, snap.Bqk()));   // Grid Offset
         modes.add(mode(VKQ.Anf, snap.BBg()));   // Events
      }
      if (Mod.on(Mod.SHOW_ADAPTIVE, false)) {
         modes.add(mode(VKQ.sCA, snap.PJ3()));   // Adaptive Grid (off by default: the grid label's click does it too)
      }
      arrange(column, modes);
      // Subclasses may add more buttons after this (e.g. Auto-Fades): arrange again once they're done.
      try {
         Fx.beI((Runnable) () -> arrange(column, modes));
      } catch (Throwable t) {
         Mod.log("could not schedule the snap column order", t);
      }
   }

   /** Follow Playback, Snap, the modes, then the rest in Bitwig's order. */
   private static void arrange(dXL column, List<dBC> modes) {
      try {
         List<?> kids = column.jm_();
         dwF snap = null;
         dwF follow = null;
         for (Object k : kids) {
            if (k instanceof dBC b) {
               if (snap == null && isSnap(b)) {
                  snap = b;
               } else if (follow == null && FOLLOW_ICON.equals(b.vws())) {
                  follow = b;
               }
            }
         }
         if (snap == null) {
            // Not attached yet (no action binding): Bitwig builds Snap as the column's first toggle.
            for (Object k : kids) {
               if (k instanceof dBC b && !modes.contains(b) && !FOLLOW_ICON.equals(b.vws())) {
                  snap = b;
                  break;
               }
            }
         }
         if (snap == null) {
            return;
         }
         if (follow != null) {
            column.neH(follow);
         }
         for (dBC m : modes) {
            if (column.jm_().contains(m)) {
               column.neH(m);
            }
         }
         int at = column.jm_().indexOf(snap);
         if (follow != null) {
            column.BBg(follow, at);
            at++;
         }
         for (dBC m : modes) {
            column.BBg(m, ++at);
         }
      } catch (Throwable t) {
         Mod.log("could not order the snap column", t);
      }
   }

   private static boolean isSnap(dBC b) {
      try {
         dog binding = b.vNR();
         return binding != null && binding.BCC() == VKQ.unz;
      } catch (Throwable t) {
         return false;
      }
   }

   private static dBC mode(dom action, Pv value) {
      dBC b = dBC.Gef(action);
      doI.beI((EO) b.vce(), value);
      b.PJ3("Borderless Hover (subtle)");   // the editor's tool buttons (Pointer, Pencil ...)
      b.a_(Xyf.beI);
      b.Gef(Xyf.beI);
      b.Bqk(0.5f);
      return b;
   }
}
