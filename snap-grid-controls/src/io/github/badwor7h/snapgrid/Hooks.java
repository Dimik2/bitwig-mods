package io.github.badwor7h.snapgrid;

import bitwig.obf.*;
import bml.api.Arg;
import bml.api.At;
import bml.api.Hook;
import bml.api.Return;
import bml.api.This;
import com.bitwig.flt.widget.core.timeline.lYN;
import com.bitwig.flt.widget.core.timeline.nVF;
import com.bitwig.graphics.ZtI;
import com.bitwig.graphics.ijY;
import com.bitwig.graphics.haN;
import java.io.InputStream;

/** All hooks of Snap & Grid Controls. */
public final class Hooks {
   private Hooks() {
   }

   /** Bitwig has just built the editor's side column (Snap, Follow Playback, Settings). */
   @Hook(target = lYN.class, method = "beI(LdXL;Lbkw;)V", at = At.BEFORE_RETURN, id = "snap-modes")
   public static void snapModes(@This Object panel, @Arg(0) dXL column, @Arg(1) bkw settings) {
      try {
         SnapStrip.add(column, settings);
      } catch (Throwable t) {
         Mod.log("snap modes", t);
      }
   }

   /** Bitwig's icon loader starts loading an SVG icon by its path. */
   @Hook(target = dou.class, method = "MgQ(Ljava/lang/String;D)Lcom/bitwig/graphics/haN;", at = At.ENTRY, id = "snap-icon-path")
   public static void iconLoading(@Arg(0) String path) {
      SnapIcon.loading(path);
   }

   /** The loader turns the file into an icon: snap_settings/snap.svg becomes Bitwig 5's Snap icon. */
   @Hook(target = dou.class, method = "MgQ(Ljava/lang/String;D)Lcom/bitwig/graphics/haN;", at = At.REPLACE_CALL,
      callOwner = ZtI.class, call = "beI(Ljava/io/InputStream;Ljava/lang/String;D)Lcom/bitwig/graphics/haN;", occurrence = 1, id = "snap-icon")
   public static haN iconLoad(ZtI graphics, InputStream in, String name, double scale) {
      return SnapIcon.load(graphics, in, name, scale);
   }

   /** A scroll bar starts painting its beat grid label. */
   @Hook(target = nVF.class, method = "beI(Lcom/bitwig/graphics/ijY;Lcom/bitwig/base/geom/uXa;DD)V", at = At.ENTRY, id = "grid-label-paint")
   public static void gridLabelPaint(@This nVF bar) {
      GridDrag.painting(bar);
   }

   /** The label's rounded box: noted, so a press on it can be recognised. */
   @Hook(target = nVF.class, method = "beI(Lcom/bitwig/graphics/ijY;Lcom/bitwig/base/geom/uXa;DD)V", at = At.REPLACE_CALL,
      callOwner = ijY.class, call = "MgQ(DDDDD)V", occurrence = 1, id = "grid-label-box")
   public static void gridLabelBox(ijY g, double x, double y, double w, double h, double r) {
      GridDrag.box(g, x, y, w, h, r);
   }

   /** The scroll bar is asked for a mouse handler at a point (on hover and on press). */
   @Hook(target = nVF.class, method = "beI(DDI)Ldtt;", at = At.ENTRY, id = "grid-press")
   public static void gridPress(@This nVF bar, @Arg(0) double x) {
      GridDrag.pointer(bar, x);
   }

   /** Bitwig's handler, or ours when the point is on the grid label. */
   @Hook(target = nVF.class, method = "beI(DDI)Ldtt;", at = At.WRAP_RETURN, id = "grid-drag")
   public static dtt gridDrag(@Return dtt handler) {
      try {
         return GridDrag.handler(handler);
      } catch (Throwable t) {
         Mod.log("grid drag", t);
         return handler;
      }
   }

   /** A drag handler starts filling Bitwig's info bar (CLICK, DRAG ...): noted for the grid label's entries. */
   @Hook(target = dtt.class, method = "beI(DDLeqx;Leqw;ILdsD;)V", at = At.ENTRY, id = "grid-info-bar")
   public static void gridInfoBar(@This dtt handler, @Arg(2) eqx button, @Arg(3) eqw mods, @Arg(4) int clicks, @Arg(5) dsD bar) {
      GridDrag.infoBarStart(handler, button, mods, clicks, bar);
   }

   /**
    * Any scroll bar looks for the child under the pointer (its zoom-area handle) before asking itself for
    * a handler. Over the grid label there is none for us: the label stays clickable under the handle.
    */
   @Hook(target = dUI.class, method = "Gef(Leqx;DDLeqw;I)Ldtt;", at = At.REPLACE_CALL,
      callOwner = dUI.class, call = "wGt(DD)LdwF;", occurrence = 1, id = "grid-label-over-handle")
   public static dwF childAt(dUI bar, double x, double y) {
      dwF child = bar.wGt(x, y);
      try {
         if (child != null && bar instanceof nVF grid && Mod.on(Mod.LABEL_OVER_ZOOM) && GridDrag.onLabel(grid, x)) {
            return null;
         }
      } catch (Throwable t) {
         Mod.log("grid label over the zoom handle", t);
      }
      return child;
   }
}
