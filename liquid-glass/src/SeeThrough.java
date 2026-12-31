import com.bitwig.base.geom.PPh;       // a rectangle
import com.bitwig.graphics.Gvk;        // a gradient
import com.bitwig.graphics.IbV;        // a picture
import com.bitwig.graphics.mew;        // Bitwig's drawing canvas
import com.bitwig.graphics.vNx;        // blend modes (cairo's names)
import com.bitwig.graphics.zvK;        // a window's drawing surface
import com.bitwig.flt.widget.core.device.BCN;   // the device panel, in its several forms
import com.bitwig.flt.widget.core.device.BgD;
import com.bitwig.flt.widget.core.device.HcT;
import com.bitwig.flt.widget.core.device.SOS;   // one device
import com.bitwig.flt.widget.core.timeline.KQ1;   // the editor
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Gives the flat grey surfaces of Bitwig's main window an opacity by their kind, and changes nothing else.
 *
 * Surfaces lie on top of each other, so a see-through one replaces what is below it (blend mode SOURCE) instead of being
 * blended over it: an opacity stays the same however deep the nesting is. Rounded frames work the same way: Bitwig paints
 * a frame's corners over with the colour around the frame, and that colour gets the same treatment here.
 *
 * Menus and tooltips are windows of their own, with an opacity and a backdrop of their own. Windows with a title bar are left alone.
 *
 * Classes without a package are Bitwig's, by their names in 6.1.10 for macOS: dws a widget, aDi the main window's content,
 * egT a theme colour, iK a colour, dAa a frame's shape, doR a widget with a frame.
 */
public final class SeeThrough {
   private SeeThrough() {
   }

   private static final vNx SOURCE = vNx.valueOf("SOURCE"), OVER = vNx.valueOf("OVER"), CLEAR = vNx.valueOf("CLEAR"), DEST_OUT = vNx.valueOf("DEST_OUT");

   /** What is being painted; Bitwig paints on one thread per window. */
   private static final class Now {
      mew canvas;
      dws widget;
      boolean source;
      /** Of the glass that a shape is about to be filled with. */
      float alpha;
      /** Fading widgets being painted, the innermost first. */
      final ArrayDeque<Fading> fading = new ArrayDeque<>();
      /** The glass of the picture just taken, and of the one being laid over the window. */
      List<Glass> snapshot, layer;
      /** The last answer of area(): it is asked for several times while a widget is painted. */
      dws areaOf;
      int area;
   }

   private static final ThreadLocal<Now> NOW = ThreadLocal.withInitial(Now::new);
   private static final Set<dws> WINDOWS = Collections.newSetFromMap(new WeakHashMap<>());

   // ---- the rule ----

   /** What a surface is, for its opacity slider; in the order of GlassSettings.KINDS. AUTO: by its place and shade. */
   static final int AUTO = -1, BARS = 0, GREY = 1, BLACK = 2, WORKSPACE = 3, LANES = 4, DEVICES = 5, DASHBOARD = 6,
      BUTTONS = 7, TOOLBAR_BUTTONS = 8, KNOBS = 9, OUTLINES = 10, MENUS = 11, CONTROL_OUTLINES = 12, NOTIFICATIONS = 13;

   private static iK glass(iK colour, dws widget) {
      return glass(colour, widget, AUTO);
   }

   /** This surface's colour with the opacity set, or null if it is to stay as it is. */
   private static iK glass(iK colour, dws widget, int kind) {
      if (colour == null || widget == null || colour.t3() < 0.98f) {
         return null;
      }
      int r = colour.dKC(), g = colour.beK(), b = colour.z31();
      int max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
      boolean grey = max <= 110 && max - min <= 24;
      int area = area(widget);
      if (area < 0) {
         return null;
      }
      if (!grey) {
         return null;
      }
      if (kind == AUTO) {
         kind = kind(widget, area, max);
      }
      if (!GlassSettings.on(area)) {
         return null;
      }
      if (area == GlassSettings.MENUS && picked(widget, colour)) {
         return null;
      }
      float a = GlassSettings.alpha(kind);
      if (kind == NOTIFICATIONS) {
         // the clearer, the lighter its tint: so it doesn't get darker over a dark backdrop
         a = Math.max(a, 0.01f);   // a fully clear fill could be skipped, and the toolbar would show under the text
         float tint = Math.min(1, max / 255f / a) / max;
         return new iK(r * tint, g * tint, b * tint, a);
      }
      if (widget instanceof aZw && area != GlassSettings.DASHBOARD) {
         a *= GlassSettings.alpha(OUTLINES);   // of a panel's own colour only a rim shows, under its outline
      }
      return new iK(r / 255f, g / 255f, b / 255f, a);
   }

   private static int kind(dws widget, int area, int brightness) {
      if (notification(widget.alq())) {
         return NOTIFICATIONS;   // in the main window or in a popup
      }
      if (area == GlassSettings.MENUS) {
         return MENUS;
      }
      if (area == GlassSettings.DASHBOARD) {
         return DASHBOARD;
      }
      if (widget instanceof dON) {
         return BLACK;   // a number, a time or a slider, whatever its grey
      }
      dws w = widget;
      for (int i = 0; i < 3 && w != null; i++, w = w.alq()) {
         if (w instanceof aFE || w instanceof avW) {
            return BLACK;   // meters and MIDI lights without a signal
         }
      }
      // the theme's colours: Grey 0 is 15, Grey 1 is 26, Display Background is 28 (boxes), Grey 2 is 38, Grey 3 is 50
      boolean box = brightness >= 27 && brightness <= 30;
      if (!box && brightness <= 40 && (area == GlassSettings.ARRANGER || area == GlassSettings.MIXER || area == GlassSettings.EDITOR)) {
         return WORKSPACE;
      }
      if (brightness <= 30) {
         return BLACK;
      }
      if (area == GlassSettings.DEVICES) {
         for (w = widget; w != null; w = w.alq()) {
            if (w instanceof SOS) {
               return DEVICES;
            }
         }
      }
      return area == GlassSettings.BARS ? BARS : GREY;
   }

   /** The solid colours that backgrounds were painted in, or would have been without this mod. */
   private static final WeakHashMap<dws, iK> PAINTED = new WeakHashMap<>();

   /** What to paint a widget's corners in so that they look like what is behind them. */
   static iK behind(dws widget) {
      // Bitwig's own answer, tkJ(), can name a colour that a panel has but never paints: what was painted comes first
      for (dws w = widget.alq(); w != null; w = w.alq()) {
         iK solid = PAINTED.get(w);
         if (solid != null) {
            iK glass = glass(solid, w);
            return glass != null ? glass : solid;
         }
      }
      return widget.tkJ();
   }

   /** Whether this is the row under the mouse: painted unlike the menu it is in. It stays solid. */
   private static boolean picked(dws widget, iK colour) {
      if (!(widget instanceof dta)) {
         return false;
      }
      for (dws w = widget.alq(); w != null; w = w.alq()) {
         iK menu = PAINTED.get(w);
         if (menu != null) {
            return menu.dKC() != colour.dKC() || menu.beK() != colour.beK() || menu.z31() != colour.z31();
         }
      }
      return false;
   }

   private static void painted(dws widget, iK solid) {
      if (solid != null && solid.t3() >= 0.98f) {
         PAINTED.put(widget, solid);
      } else {
         PAINTED.remove(widget);
      }
   }

   /** The area of the main window a widget is in, or MENUS; -1 in any other window, and everywhere outside macOS. */
   static int area(dws widget) {
      if (!MacBackdrop.MAC) {
         return -1;
      }
      Now now = NOW.get();
      if (now.areaOf != widget) {
         now.area = find(widget);
         now.areaOf = widget;
      }
      return now.area;
   }

   private static int find(dws widget) {
      boolean bars = false, dashboard = false, inspector = false, devices = false, browser = false, arranger = false, mixer = false, editor = false;
      dws top = widget;
      for (dws w = widget; w != null; w = w.alq()) {
         browser |= w instanceof cHg || w instanceof cHk;
         dashboard |= w instanceof aCg || w instanceof dtT || notification(w);   // the Dashboard, which holds Settings; a dialog; a notification
         bars |= w instanceof aCX || w instanceof dLO || statusBar(w);
         inspector |= w instanceof aML || w instanceof aYS || w instanceof aZy;
         devices |= w instanceof HcT || w instanceof BgD || w instanceof BCN || w instanceof aZn;
         arranger |= w instanceof aZc;
         mixer |= w instanceof aZE || w instanceof aZM;
         editor |= w instanceof bai || w instanceof KQ1;
         top = w;
      }
      if (!(top instanceof aDi)) {
         return top instanceof dub ? GlassSettings.MENUS : -1;
      }
      synchronized (WINDOWS) {
         WINDOWS.add(top);
      }
      return dashboard ? GlassSettings.DASHBOARD : browser ? GlassSettings.BROWSER : inspector ? GlassSettings.INSPECTOR : devices ? GlassSettings.DEVICES
         : arranger ? GlassSettings.ARRANGER : mixer ? GlassSettings.MIXER : editor ? GlassSettings.EDITOR
         : bars ? GlassSettings.BARS : GlassSettings.REST;
   }

   /** The bottom bar: a frame in the project's column, beside the toolbar and the panels. */
   private static boolean statusBar(dws w) {
      dws column = w.alq();
      return w.getClass() == doR.class && column instanceof dXW && column.alq() instanceof bbd && column.alq().alq() instanceof aCO;
   }

   private static void fill(mew canvas, double x, double y, double w, double h, iK colour) {
      canvas.Dmn();   // save
      canvas.sxw(SOURCE);
      canvas.oUy(colour);
      canvas.Ac();   // new path
      canvas.PDZ(x, y, w, h);
      canvas.Nr();   // fill
      canvas.Ac();
      canvas.Jib();   // restore
   }

   private static void mode(mew canvas, boolean source) {
      Now now = NOW.get();
      if (source || now.source) {
         canvas.sxw(source ? SOURCE : OVER);
      }
      now.source = source;
   }

   // ---- hooks ----

   /** Every widget's background step. */
   public static void backing(dws widget, mew canvas) {
      Now now = NOW.get();
      now.canvas = canvas;
      now.widget = widget;
      now.source = false;
      now.areaOf = null;
      widget.a_(canvas);
      mode(canvas, false);
      PanelCorners.corners(widget, canvas);
   }

   /** The plain background: painted here; a fully clear colour goes back, for which Bitwig skips its own fill. */
   public static iK background(egT theme, dws widget) {
      iK colour = notification(widget, theme.sxw(widget));
      iK glass = glass(colour, widget);
      mew canvas = NOW.get().canvas;
      painted(widget, colour);
      if (glass == null || canvas == null || NOW.get().widget != widget) {
         return colour;
      }
      PPh all = canvas.ny_();
      fill(canvas, all.upb(), all.FUU(), all.cyM(), all.t3(), glass);
      faded(widget, null, glass.t3());
      PanelCorners.filled(canvas, all, colour);
      return colour.sxw(0f);
   }

   /** Widgets that fill a shape of their own: the colour is set here, the fill follows. */
   public static void colour(mew canvas, iK colour) {
      iK glass = glass(colour, NOW.get().widget);
      mode(canvas, glass != null);
      canvas.oUy(glass != null ? glass : colour);
      NOW.get().alpha = glass != null ? glass.t3() : 1;
   }

   /** As above, where the colour goes into a gradient first. */
   public static iK gradientColour(egT theme, dws widget) {
      iK colour = theme.sxw(widget);
      iK glass = glass(colour, widget);
      mew canvas = NOW.get().canvas;
      if (canvas == null || NOW.get().widget != widget) {
         return colour;
      }
      mode(canvas, glass != null);
      return glass != null ? glass : colour;
   }

   /** The end of a step in which colour() was used. */
   public static void done() {
      mew canvas = NOW.get().canvas;
      if (canvas != null) {
         mode(canvas, false);
      }
   }

   /** colour() for a frame that fills its own shape. */
   public static void frameColour(mew canvas, iK colour) {
      dws widget = NOW.get().widget;
      colour = notification(widget, colour);
      painted(widget, colour);
      colour(canvas, colour);
   }

   // ---- notifications ----

   /** Bitwig's two kinds: a running task's or a plain message, and one with details or buttons, such as a missing audio device's. */
   private static boolean notification(dws widget) {
      return widget instanceof ecx || widget instanceof dNR;
   }

   private static final String NOTIFICATION = "Grey 5";

   /**
    * A widget's own colour, except for a notification's background: that is light, and see-through it would turn a middling grey
    * no text can be read on. The list of running tasks is light too, a line between two of them; it would show at their corners.
    */
   private static iK notification(dws widget, iK own) {
      if (widget == null || own.pHP()) {
         return own;
      }
      dws parent = widget.alq();
      boolean list = parent instanceof ecK;
      return (list || notification(parent)) && darkNotifications(widget) ? list ? own.sxw(0f) : widget.iEL().sxw(NOTIFICATION).sxw(widget) : own;
   }

   /** Whether notifications take one of the theme's dark greys: not in a light theme. */
   private static boolean darkNotifications(dws widget) {
      return MacBackdrop.MAC && GlassSettings.on(GlassSettings.DASHBOARD)
         && contrast(widget.iEL().sxw(NOTIFICATION).sxw(widget), widget.iEL().sxw("Light Text").sxw(widget)) >= 4.5;
   }

   private static dws built;
   private static boolean dark;

   /** A notification is about to be built. Its text, dark in Bitwig, is chosen then: light on the dark grey. */
   public static void building(dws widget) {
      built = widget;
      dark = darkNotifications(widget);
   }

   /** Its title's teal or red, lightened until it can be read on the grey. */
   public static egT notificationTitle(egZ theme, String name) {
      egT own = theme.sxw(name);
      if (!dark) {
         return own;
      }
      iK grey = theme.sxw(NOTIFICATION).sxw(built), c = own.sxw(built), title = c;
      for (float white = 0.05f; white < 1 && contrast(grey, title) < 3; white += 0.05f) {
         title = new iK(mix(c.dKC(), 255, white), mix(c.beK(), 255, white), mix(c.z31(), 255, white), 1f);
      }
      return egT.PDZ(name + " on glass", title);
   }

   public static egT notificationText(egZ theme) {
      return dark ? theme.sxw("Light Text") : theme.cGX();
   }

   public static egT notificationDetails(egZ theme) {
      return dark ? theme.sxw("Light Text") : theme.Mnm();
   }

   /** The style of its close button, whose cross is black. */
   public static void notificationClose(dBm button, String style) {
      button.z31(dark ? "Close button" : style);
   }

   /** As WCAG defines it: 1 for the same colour, 21 for black on white. */
   private static double contrast(iK a, iK b) {
      double x = luminance(a) + 0.05, y = luminance(b) + 0.05;
      return Math.max(x, y) / Math.min(x, y);
   }

   private static double luminance(iK c) {
      return 0.2126 * linear(c.dKC()) + 0.7152 * linear(c.beK()) + 0.0722 * linear(c.z31());
   }

   private static double linear(int channel) {
      double v = channel / 255.0;
      return v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
   }

   public static void shape(dAa shape, mew canvas, double x, double y, double w, double h) {
      if (NOW.get().source) {
         faded(NOW.get().widget, shape, NOW.get().alpha);
      }
      shape.PDZ(canvas, x, y, w, h);
      mode(canvas, false);
   }

   public static void shapeWithCorners(dAa shape, mew canvas, double x, double y, double w, double h, EnumSet corners) {
      shape.PDZ(canvas, x, y, w, h, corners);
      mode(canvas, false);
   }

   /** A rounded frame's corners, painted over with the colour around the frame. */
   public static void corners(dAa shape, mew canvas, dws widget, double x, double y, double w, double h, EnumSet corners) {
      iK behind = area(widget) < 0 ? null : behind(widget);
      if (behind == null) {
         shape.sxw(canvas, widget, x, y, w, h, corners);
         return;
      }
      canvas.Dmn();
      canvas.sxw(SOURCE);
      canvas.oUy(behind);
      shape.sxw(canvas, widget, x, y, w, h, corners);
      canvas.Jib();
   }

   /** Before a step that isn't a background: whose it is. */
   public static void enter(dws widget, mew canvas) {
      Now now = NOW.get();
      now.canvas = canvas;
      now.widget = widget;
      now.source = false;
      now.areaOf = null;
   }

   /** An arranger or editor lane's base. */
   public static void lane(mew canvas, double x, double y, double w, double h, iK colour) {
      iK glass = glass(colour, NOW.get().widget, LANES);
      if (glass == null) {
         canvas.sxw(x, y, w, h, colour);
      } else {
         fill(canvas, x, y, w, h, glass);
      }
   }

   /** A level meter's track, below its level. */
   public static void meterTrack(mew canvas, iK colour) {
      iK glass = glass(colour, NOW.get().widget, BLACK);
      mode(canvas, glass != null);
      canvas.oUy(glass != null ? glass : colour);
   }

   /** The fill after colour() or meterTrack(), where more is drawn after it. */
   public static void lastFill(mew canvas) {
      canvas.Nr();
      mode(canvas, false);
   }

   /** A MIDI light: Bitwig mixes the colour around it with the lit colour. Dark, it is only as solid as the black panels are. */
   public static iK light(iK dark, iK lit, float level) {
      iK mixed = dark.sxw(lit, level);
      iK glass = glass(dark, NOW.get().widget, BLACK);
      if (glass == null || NOW.get().canvas == null) {
         return mixed;
      }
      mode(NOW.get().canvas, true);
      float a = glass.t3(), t = Math.clamp(level, 0f, 1f);
      return new iK(mix(glass.dKC(), lit.dKC(), t), mix(glass.beK(), lit.beK(), t), mix(glass.z31(), lit.z31(), t), a + (1 - a) * t);
   }

   private static float mix(int from, int to, float share) {
      return (from + (to - from) * share) / 255f;
   }

   // ---- controls: thinner than Bitwig draws them, over the panel's glass ----

   /** Whether the surface under a control is glass. On one that stays solid, such as a light notification, controls stay Bitwig's or the theme's. */
   private static boolean onGlass(dws widget) {
      return glassFrom(widget.alq());
   }

   private static boolean glassFrom(dws first) {
      for (dws w = first; w != null; w = w.alq()) {
         iK solid = PAINTED.get(w);
         if (solid != null) {
            return glass(solid, w) != null;
         }
      }
      return true;
   }

   /** The opacity of a control, or 1 where nothing is to change. */
   private static float control(dws widget, int kind) {
      int area = widget == null ? -1 : area(widget);
      if (area < 0 || area == GlassSettings.MENUS || !GlassSettings.on(area) || !onGlass(widget)) {
         return 1;
      }
      return GlassSettings.alpha(kind == BUTTONS && area == GlassSettings.BARS ? TOOLBAR_BUTTONS : kind);
   }

   private static dws button;
   private static iK buttonFill;

   /** A button or a dropdown is about to be painted, in this colour shaded towards its top and bottom. */
   public static void button(dws widget, iK fill) {
      button = widget;
      buttonFill = fill;
   }

   /**
    * One of the three colours of a button's gradient. The fill gets see-through. Its shading (Bitwig's, or the amount set in
    * the panel framework) stays as strong as on a solid button: light above and dark below, laid over the fill.
    * Coloured and light buttons, those that are on, stay as they are. So do tick boxes, which are only a fill and a line.
    */
   public static void buttonColour(Gvk gradient, double at, iK colour) {
      iK fill = buttonFill;
      int max = Math.max(fill.dKC(), Math.max(fill.beK(), fill.z31())), min = Math.min(fill.dKC(), Math.min(fill.beK(), fill.z31()));
      float a = max - min > 24 || max > 160 || button instanceof dAK ? 1 : control(button, BUTTONS);
      if (a >= 1) {
         gradient.sxw(at, colour);
         return;
      }
      float shade = (colour.dKC() + colour.beK() + colour.z31() - fill.dKC() - fill.beK() - fill.z31()) / 765f * fill.t3();
      float over = Math.min(0.7f, shade > 0 ? shade * 1.25f : -shade * 2), light = shade > 0 ? over : 0;
      float below = fill.t3() * a * (1 - over), all = over + below;
      gradient.sxw(at, all == 0 ? fill.sxw(0f) : new iK((light + fill.dKC() / 255f * below) / all, (light + fill.beK() / 255f * below) / all,
         (light + fill.z31() / 255f * below) / all, all));
   }

   /** A knob's body, a picture Bitwig keeps. */
   public static void knob(IbV body, mew canvas, double x, double y) {
      float a = control(NOW.get().widget, KNOBS);
      if (a >= 1) {
         body.PDZ(canvas, x, y);
      } else if (a > 0) {
         body.sxw(canvas, x, y, a);
      }
   }

   /** The dark part of the ring around a knob; it fades less than the body, so the range stays visible. */
   public static void knobRing(mew canvas, iK colour) {
      float a = control(NOW.get().widget, KNOBS);
      canvas.oUy(a < 1 ? colour.sxw((float) Math.sqrt(a)) : colour);
   }

   /**
    * The line around a frame, in the colour the theme and the panel framework give it: only how see-through it is changes, and
    * only on glass. Coloured lines mark what is selected or focused, so on controls they stay.
    */
   public static iK outline(egT theme, dws widget) {
      iK colour = theme.sxw(widget);
      if (colour.pHP()) {
         return colour;
      }
      int area = area(widget);
      if (area < 0 || area == GlassSettings.MENUS || !GlassSettings.on(area)) {
         return colour;
      }
      // in dialogs, the frames that hold something: the Dashboard's own, and boxes within it. Buttons and dropdowns aren't of this class
      if (widget instanceof aZw || area == GlassSettings.DASHBOARD && widget instanceof doR && !notification(widget.alq())) {
         return glassFrom(widget) ? colour.sxw(GlassSettings.alpha(OUTLINES)) : colour;
      }
      if (!onGlass(widget)) {
         return colour;
      }
      if (widget instanceof dAK) {
         float light = 0.55f;   // a tick box that is off is nothing but this dark line
         return new iK(mix(colour.dKC(), 255, light), mix(colour.beK(), 255, light), mix(colour.z31(), 255, light), 1f);
      }
      int max = Math.max(colour.dKC(), Math.max(colour.beK(), colour.z31())), min = Math.min(colour.dKC(), Math.min(colour.beK(), colour.z31()));
      return max - min <= 24 ? colour.sxw(GlassSettings.alpha(CONTROL_OUTLINES)) : colour;
   }

   /** The patch behind the beat grid's indicator ("1/16") or a cue marker's name, a see-through grey: it's left out on glass. */
   public static void textPatch(mew canvas, iK colour) {
      dws widget = NOW.get().widget;
      int area = widget == null ? -1 : area(widget);
      canvas.oUy(area >= 0 && GlassSettings.on(area) ? colour.sxw(0f) : colour);
   }

   /** The shadow at the edges of scrolled content, a solid grey fading out: a dark smear on glass. */
   public static iK scrollShadow(egT theme, dws widget) {
      iK colour = theme.sxw(widget);
      return glass(colour, widget) != null ? colour.sxw(0f) : colour;
   }

   /** Bitwig keeps pictures of timelines, whose blending over glass would double it: drawn directly instead. */
   public static boolean timelinePicture(rp2 setting) {
      return !MacBackdrop.MAC && setting.getBoolValue();
   }

   // ---- fading ----

   /** A widget's glass: its rectangle in the widget that fades, or its shape there. */
   private record Glass(dws widget, dAa shape, float alpha, PPh at) {
   }

   /** A widget that is painted into a picture, and the glass in it. */
   private record Fading(dws root, List<Glass> glass) {
   }

   /** The glass in the pictures that Bitwig keeps while it animates them. */
   private static final Map<dom, List<Glass>> LAYERS = Collections.synchronizedMap(new WeakHashMap<>());

   private static void faded(dws widget, dAa shape, float alpha) {
      Fading f = NOW.get().fading.peek();
      if (f == null || alpha >= 1) {
         return;
      }
      for (dws w = widget; w != null; w = w.alq()) {
         for (Glass outer : f.glass) {
            if (outer.widget == w) {
               return;   // it lies on glass that is counted already
            }
         }
      }
      f.glass.add(new Glass(widget, shape, alpha, epF.sxw(widget, f.root)));
   }

   /** Bitwig fades some widgets by painting them into a picture for every frame. */
   public static void fading(dws widget, mew picture) {
      NOW.get().fading.push(new Fading(widget, new ArrayList<>()));
      widget.oUy(picture);
   }

   public static void fade(IbV picture, mew canvas, double x, double y, double fade) {
      Fading f = NOW.get().fading.poll();
      if (f != null) {
         clear(f.glass, canvas, fade);
      }
      picture.sxw(canvas, x, y, fade);
   }

   /** Of others, such as the opening Dashboard, it takes one picture and animates that. */
   public static void snapshot(dws widget, mew picture, double opacity) {
      Now now = NOW.get();
      Fading f = new Fading(widget, new ArrayList<>());
      now.fading.push(f);
      try {
         widget.sxw(picture, opacity);
      } finally {
         now.fading.remove(f);
         now.snapshot = f.glass;
      }
   }

   public static void layerMade(dom layer) {
      Now now = NOW.get();
      if (now.snapshot != null && !now.snapshot.isEmpty()) {
         LAYERS.put(layer, now.snapshot);
      }
      now.snapshot = null;
   }

   /** A kept picture is about to be laid over the window. */
   public static void layer(dom layer) {
      NOW.get().layer = LAYERS.get(layer);
   }

   public static void layerSolid(IbV picture, mew canvas, double x, double y) {
      clear(NOW.get().layer, canvas, 1);
      picture.PDZ(canvas, x, y);
   }

   public static void layerFaded(IbV picture, mew canvas, double x, double y, double fade) {
      clear(NOW.get().layer, canvas, fade);
      picture.sxw(canvas, x, y, fade);
   }

   /**
    * Laid over the window, glass in a picture would show the interface below it, until the widget is painted directly and what is
    * behind the window appears with a jump. So what is below the glass goes in step with the fade: by
    * 1 - (1 - fade) / (1 - alpha * fade), as the picture itself hides alpha * fade of it.
    */
   private static void clear(List<Glass> glass, mew canvas, double fade) {
      if (glass == null) {
         return;
      }
      for (Glass g : glass) {
         canvas.Dmn();
         canvas.sxw(DEST_OUT);
         canvas.oUy(new iK(0f, 0f, 0f, (float) (1 - (1 - fade) / (1 - g.alpha * fade))));
         if (g.shape != null) {
            g.shape.PDZ(canvas, g.at.upb(), g.at.FUU(), g.at.cyM(), g.at.t3());
         } else {
            canvas.Ac();
            canvas.PDZ(g.at.upb(), g.at.FUU(), g.at.cyM(), g.at.t3());
            canvas.Nr();
            canvas.Ac();
         }
         canvas.Jib();
      }
   }

   // ---- the window ----

   /** A popup window has opened; nothing is painted in it yet. */
   public static void opened(dvT window) {
      if (MacBackdrop.MAC && window instanceof dub && GlassSettings.on(GlassSettings.MENUS)) {
         MacBackdrop.menu(window);
      }
   }

   private static boolean wiping;

   /**
    * A window's surface is about to give its canvas for a repaint.
    *
    * On a Mac each window has two buffers. Opening the canvas first copies the last frame into the other buffer, but
    * blended over what that buffer held two frames ago. That is invisible while everything is opaque; see-through parts
    * would get denser with each frame and old contents would show through. So the canvas is opened once more before,
    * the buffer it gives is emptied, and Bitwig's own opening then blends the last frame over nothing: an exact copy.
    * The buffers swap only at the end of the frame, so both openings are of the same buffer.
    */
   public static void beforeRepaint(zvK surface) {
      if (wiping || !MacBackdrop.MAC) {
         return;
      }
      MacBackdrop.start();
      wiping = true;
      try {
         mew canvas = surface.sxw();
         try {
            canvas.Dmn();
            canvas.sxw(CLEAR);
            canvas.oUy(new iK(0f, 0f, 0f, 1f));   // CLEAR ignores the colour; an opaque one can't be skipped as invisible
            canvas.Ac();
            canvas.PDZ(0, 0, Math.max(surface.cyM(), 1), Math.max(surface.FUU(), 1));
            canvas.Nr();
            canvas.Ac();
            canvas.Jib();
         } finally {
            canvas.iy_();   // close
         }
      } catch (RuntimeException e) {
         MacBackdrop.log("emptying the buffer", e);
      } finally {
         wiping = false;
      }
   }

   /** A setting changed. */
   static void repaint() {
      dws[] all;
      synchronized (WINDOWS) {
         all = WINDOWS.toArray(new dws[0]);
      }
      for (dws w : all) {
         try {
            if (w.vN() > 0 && w.COd() > 0) {
               w.PDZ(0L, 0L, w.vN(), w.COd());
            }
         } catch (RuntimeException | AssertionError e) {
            // a window that has closed
         }
      }
   }
}
