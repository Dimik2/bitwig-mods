package io.github.badwor7h.snapgrid;

import bitwig.obf.*;
import com.bitwig.flt.widget.core.timeline.VKQ;
import com.bitwig.flt.widget.core.timeline.nVF;
import com.bitwig.graphics.ijY;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The beat grid label ("[1/16]") in an editor's scroll bar (nVF), as in Bitwig 5:
 * - click: adaptive grid on/off (the Beat Grid menu's Adaptive);
 * - drag up: finer grid, down: coarser (Bitwig's menu range, 8/1 to 1/64);
 * - Alt/Option-drag: straight, triplet, quintole, septole (no wrap-around).
 * Changing the grid turns the adaptive grid off, as Bitwig's menu does.
 *
 * Model: Kt2.tWW() is the grid order (4 = 1/16, 6 = 1/64, -4 = 8/1; 0 unused). Kt2.wLf() is the
 * subdivision fD, by its count 1, 3, 5, 7. Kt2.PJ3() is the adaptive grid; Kt2.beI(boolean) sets it.
 */
final class GridDrag extends dtt {
   /** Vertical travel per step (dLk.kwH() units). */
   static final double STEP = 40;
   static final String DRAG_HINT = "Grid size";
   static final String ALT_DRAG_HINT = "Triplet, quintole, septole";
   private static final int ALT = 8;   // eqw bits: 1 Shift, 2 Ctrl, 4 Cmd, 8 Alt
   /** Bitwig's Beat Grid menu orders, coarse to fine: 8/1 ... 1/1, 1/2 ... 1/64. */
   static final int[] ORDERS = {-4, -3, -2, -1, 1, 2, 3, 4, 5, 6};

   /** The label's box in each scroll bar, as last painted (x, y, w, h; the same space as the mouse). */
   private static final Map<nVF, double[]> BOXES = Collections.synchronizedMap(new WeakHashMap<>());
   private static final ThreadLocal<nVF> PAINTING = new ThreadLocal<>();
   private static final ThreadLocal<nVF> POINTER_BAR = new ThreadLocal<>();
   private static final ThreadLocal<Double> POINTER_X = new ThreadLocal<>();
   /** The info bar being filled for a handler: button, modifiers, clicks, bar. */
   private static final ThreadLocal<Object[]> INFO = new ThreadLocal<>();

   private final nVF bar;
   private double travel;
   private boolean altMode;
   private int startOrder = Integer.MIN_VALUE;
   private int startSub = 1;
   private int lastSet = Integer.MIN_VALUE;
   private boolean changed;
   private boolean adaptiveAtPress;

   private GridDrag(nVF bar) {
      this.bar = bar;
   }

   // ---- where the label is ----

   static void painting(nVF bar) {
      PAINTING.set(bar);
   }

   static void box(ijY g, double x, double y, double w, double h, double r) {
      g.MgQ(x, y, w, h, r);
      nVF bar = PAINTING.get();
      if (bar != null) {
         BOXES.put(bar, new double[]{x, y, w, h});
      }
   }

   // ---- which handler ----

   static void pointer(nVF bar, double x) {
      POINTER_BAR.set(bar);
      POINTER_X.set(x);
   }

   /** Bitwig's handler for the pointer's spot, or ours over the label (its whole column of the bar). */
   static dtt handler(dtt bitwigs) {
      nVF bar = POINTER_BAR.get();
      Double x = POINTER_X.get();
      POINTER_BAR.remove();
      POINTER_X.remove();
      if (bar == null || x == null || !Mod.on(Mod.DRAG_GRID)) {
         return bitwigs;
      }
      return onLabel(bar, x) ? new GridDrag(bar) : bitwigs;
   }

   /** Whether x is over the grid label's column of this scroll bar (and the label is in use). */
   static boolean onLabel(nVF bar, double x) {
      if (!Mod.on(Mod.DRAG_GRID)) {
         return false;
      }
      double[] b = BOXES.get(bar);
      return b != null && x >= b[0] - 2 && x <= b[0] + b[2] + 2;
   }

   // ---- info bar ----

   static void infoBarStart(Object handler, eqx button, eqw mods, int clicks, dsD bar) {
      INFO.set(handler instanceof GridDrag ? new Object[]{button, mods, clicks, bar} : null);
   }

   /** CLICK: Bitwig's own name for the adaptive grid. */
   @Override
   public String beI(double x, double y, eqw mods) {
      try {
         return VKQ.sCA.wGt();
      } catch (Throwable t) {
         return "Adaptive grid";
      }
   }

   /** DRAG and ALT+DRAG, added here so they follow CLICK; null: Bitwig adds no DRAG of its own. */
   @Override
   public String sCA(double x, double y, eqw mods) {
      Object[] info = INFO.get();
      INFO.remove();
      if (info == null) {
         return DRAG_HINT;
      }
      try {
         dsD entries = (dsD) info[3];
         entries.Gef(DRAG_HINT, (eqx) info[0], (eqw) info[1], (Integer) info[2]);
         entries.Gef(ALT_DRAG_HINT, (eqx) info[0], eqw.Gef(ALT), (Integer) info[2]);
         return null;
      } catch (Throwable t) {
         Mod.log("grid label: info bar entries failed", t);
         return DRAG_HINT;
      }
   }

   // ---- the mouse ----

   /** Takes mouse moves (dtt's default is false). */
   @Override
   public boolean jC_() {
      return true;
   }

   /** Bitwig's per-click call comes on press, before a click and a drag can be told apart: unused. */
   @Override
   public void beI(dLf click) {
   }

   @Override
   public void BBg() {
      try {
         adaptiveAtPress = grid().PJ3().getBoolValue();
      } catch (Throwable ignored) {
      }
      super.BBg();
   }

   /** Released: if nothing changed, it was a click, so the adaptive grid flips. */
   @Override
   public void unz() {
      try {
         if (!changed && Math.abs(travel) < STEP / 2) {
            grid().beI(!adaptiveAtPress);
         }
      } catch (Throwable t) {
         Mod.log("grid label click failed", t);
      }
      super.unz();
   }

   @Override
   public void beI(dLk e) {
      try {
         travel += e.kwH();
         boolean alt = e.ymo() != null && e.ymo().BBg();
         Kt2 grid = grid();
         if (alt != altMode || startOrder == Integer.MIN_VALUE) {
            // (Re)start from what's shown, so pressing or releasing Alt mid-drag doesn't jump.
            altMode = alt;
            travel = 0;
            startOrder = shownOrder(grid);
            startSub = grid.wLf().beI();
            lastSet = Integer.MIN_VALUE;
         }
         int steps = (int) (-travel / STEP);   // up = finer; whole steps only
         if (steps == 0 && !changed) {
            return;
         }
         if (alt) {
            int count = Math.max(1, Math.min(7, startSub + 2 * steps));
            if (count != lastSet) {
               lastSet = count;
               changed = true;
               grid.beI(false);
               grid.beI(fD.beI(count));
            }
         } else {
            int o = ORDERS[Math.max(0, Math.min(ORDERS.length - 1, indexOf(startOrder) + steps))];
            if (o != lastSet) {
               lastSet = o;
               changed = true;
               grid.beI(false);
               grid.tWW().setIntegerValue(o);
            }
         }
      } catch (Throwable t) {
         Mod.log("grid drag failed", t);
      }
   }

   private Kt2 grid() {
      return bar.wBT().GwM();
   }

   /** The grid shown now: the fixed order, or the adaptive one while adaptive is on. */
   private int shownOrder(Kt2 grid) {
      int fixed = grid.tWW().getIntegerValue();
      try {
         if (grid.PJ3().getBoolValue() && bar.wBT().LYs() instanceof oOV shown) {
            return shown.getIntegerValue();
         }
      } catch (Throwable ignored) {
      }
      return fixed;
   }

   private static int indexOf(int order) {
      int best = 0;
      for (int i = 0; i < ORDERS.length; i++) {
         if (Math.abs(ORDERS[i] - order) < Math.abs(ORDERS[best] - order)) {
            best = i;
         }
      }
      return best;
   }
}
