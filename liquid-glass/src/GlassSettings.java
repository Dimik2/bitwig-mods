import bml.api.Bml;
import bml.api.Settings;
import bml.preferences.NumberField;
import bml.preferences.Page;
import bml.preferences.PreferenceProvider;
import bml.preferences.Preferences;
import bml.preferences.Section;

/** The settings, in Settings > Mods. Everything applies at once. */
public final class GlassSettings implements PreferenceProvider {
   static final String ID = "liquid-glass";

   /** Where in the main window a surface is; the order of AREAS. */
   static final int BARS = 0, ARRANGER = 1, MIXER = 2, BROWSER = 3, INSPECTOR = 4, DEVICES = 5, EDITOR = 6,
      DASHBOARD = 7, REST = 8,   // REST: the seams between panels, always on
      MENUS = 9;   // on while their slider is below 100
   private static final String[][] AREAS = {
      {"area_bars", "Toolbar, project tabs and bottom bar"}, {"area_arranger", "Arranger and clip launcher"}, {"area_mixer", "Mixer"},
      {"area_browser", "Browser"}, {"area_inspector", "Inspector"}, {"area_devices", "Devices"}, {"area_editor", "Editor"},
      {"area_dashboard", "Dialogs"}};

   /** An opacity slider for each kind of surface. */
   private record Kind(String key, String label, String hint) {
   }

   /** In the order of SeeThrough's kinds. */
   private static final Kind[] KINDS = {
      new Kind("bars", "Toolbar and bottom bar", "The project tabs, the toolbar and the bottom bar"),
      new Kind("grey", "Grey panels", "Panel backgrounds, track headers and channel strips"),
      new Kind("black", "Black panels", "Lists, displays, sliders, number and text boxes, the transport display, idle meters and MIDI lights"),
      new Kind("workspace", "Workspace background", "Behind the tracks, the mixer and the editor"),
      new Kind("lanes", "Track lanes", "Where clips lie in the arranger and the editor"),
      new Kind("devices", "Devices", "The grey bodies of devices"),
      new Kind("dashboard", "Dialogs", "The Dashboard, Settings and dialogs such as Export Audio"),
      new Kind("buttons", "Buttons", "Buttons and dropdowns in the panels. One that is on stays solid"),
      new Kind("toolbar_buttons", "Toolbar buttons", "Buttons in the toolbar and the bottom bar. One that is on stays solid"),
      new Kind("knobs", "Knobs", "Their bodies and idle rings"),
      new Kind("panel_outlines", "Panel outlines", "The lines around whole panels, the Dashboard and dialogs. 100 is Bitwig's own"),
      new Kind("menus", "Menus and tooltips", "Right-click menus, dropdown lists and tooltips. 100 is solid, below 30 the glass itself gets thinner"),
      new Kind("control_outlines", "Control outlines", "The lines around buttons, dropdowns, boxes and toolbar groups. 100 is Bitwig's own, or your theme's"),
      new Kind("notifications", "Notifications", "Messages and running tasks at the top right. 0 is the bare glass")};
   /** The order they are listed in. */
   private static final int[] LISTED = {SeeThrough.BARS, SeeThrough.TOOLBAR_BUTTONS, SeeThrough.GREY, SeeThrough.BLACK, SeeThrough.WORKSPACE,
      SeeThrough.LANES, SeeThrough.DEVICES, SeeThrough.BUTTONS, SeeThrough.KNOBS, SeeThrough.MENUS, SeeThrough.NOTIFICATIONS,
      SeeThrough.DASHBOARD, SeeThrough.OUTLINES, SeeThrough.CONTROL_OUTLINES};

   /** Opacities that go together, in the order of KINDS. */
   private record Preset(String name, int... percent) {
   }

   private static final Preset[] PRESETS = {
      //                                  bars grey black workspace lanes devices dialogs buttons toolbar knobs outlines menus control outlines notifications
      new Preset("Keep the darks",         0, 50, 80, 70, 90,  0, 75, 0, 25, 90, 20, 20,  40, 0),
      new Preset("See through the darks", 50, 90, 30, 30,  0, 90, 75, 0, 50, 50, 30, 10, 100, 0)};

   private static volatile int backdrop = 2;   // MacBackdrop's modes: 1 to 4
   private static final float[] ALPHA = new float[KINDS.length];
   // these three are kept for each backdrop
   /** -1 to 1: below 0 all surfaces get clearer, above 0 more solid, in proportion. */
   private static volatile float overall;
   /** -1 to 1: below 0 what is behind the window gets darker, above 0 lighter. */
   private static volatile float luminance;
   /** 0 to 1: how much what is behind the window is blurred, on top of what the material does. */
   private static volatile float blur;
   private static final boolean[] ON = new boolean[AREAS.length + 1];

   static {
      try {
         backdrop = Math.clamp(store().getInt("backdrop", 2), 1, 4);
         readBackdrop();
         ON[REST] = true;
         for (int i = 0; i < AREAS.length; i++) {
            ON[i] = store().getBoolean(AREAS[i][0], true);
         }
         for (int i = 0; i < KINDS.length; i++) {
            ALPHA[i] = Math.clamp(store().getInt("opacity_" + KINDS[i].key, PRESETS[0].percent[i]), 0, 100) / 100f;
         }
      } catch (RuntimeException e) {
         MacBackdrop.log("reading the settings", e);
      }
   }

   private static Settings store() {
      return Bml.mod(ID).settings();
   }

   static int backdrop() {
      return backdrop;
   }

   static float alpha(int kind) {
      float a = scaled(kind);
      return kind == SeeThrough.MENUS ? Math.max(0, (a - THIN) / (1 - THIN)) : a;
   }

   /** Up to here the menus' slider thins the material behind them; from here on Bitwig's grey comes over it. */
   private static final float THIN = 0.3f;

   /** How solid the material behind menus is. */
   static float menuMaterial() {
      return Math.min(1, 0.3f + 0.7f * scaled(SeeThrough.MENUS) / THIN);
   }

   private static float scaled(int kind) {
      float a = ALPHA[kind], o = overall;
      if (kind == SeeThrough.DASHBOARD || kind == SeeThrough.NOTIFICATIONS || kind == SeeThrough.OUTLINES || kind == SeeThrough.CONTROL_OUTLINES) {
         return a;   // Settings and notifications stay readable while the slider is moved; outlines are no surface
      }
      return o < 0 ? a * (1 + o) : a + (1 - a) * o;
   }

   static float luminance() {
      return luminance;
   }

   static float blur() {
      return blur;
   }

   static boolean on(int area) {
      return area == MENUS ? alpha(SeeThrough.MENUS) < 1 : ON[area];
   }

   private static float read(String key, int otherwise) {
      return Math.clamp(store().getInt(key + "_" + backdrop, otherwise), -100, 100) / 100f;
   }

   private static void readBackdrop() {
      overall = read("overall", 0);
      luminance = read("luminance", 0);
      blur = Math.max(0, read("blur", backdrop == 4 ? 30 : 0));   // clear Liquid Glass hardly blurs by itself
   }

   private static float store(String key, double value, int least) {
      int v = (int) Math.clamp(Math.round(value), least, 100);
      store().putInt(key + "_" + backdrop, v);
      return v / 100f;
   }

   private static void overall(double value) {
      if (Math.round(value) != Math.round(overall * 100)) {
         overall = store("overall", value, -100);
         MacBackdrop.adjusted();   // the menus' material
         SeeThrough.repaint();
      }
   }

   private static void luminance(double value) {
      if (Math.round(value) != Math.round(luminance * 100)) {
         luminance = store("luminance", value, -100);
         MacBackdrop.adjusted();
      }
   }

   private static void blur(double value) {
      if (Math.round(value) != Math.round(blur * 100)) {
         blur = store("blur", value, 0);
         MacBackdrop.adjusted();
      }
   }

   private static void choose(int option) {
      int value = option + 1;
      if (value == backdrop || value < 1 || value > 4) {
         return;
      }
      backdrop = value;
      store().putInt("backdrop", value);
      readBackdrop();
      MacBackdrop.changed();
      refresh();
      SeeThrough.repaint();
   }

   private static void opacity(int kind, double value) {
      int before = preset();
      if (set(kind, (int) Math.clamp(Math.round(value), 0, 100))) {
         if (preset() != before) {
            refresh();   // the preset's name, not at every step of a drag
         }
         SeeThrough.repaint();
      }
   }

   private static boolean set(int kind, int percent) {
      if (percent == Math.round(ALPHA[kind] * 100)) {
         return false;
      }
      ALPHA[kind] = percent / 100f;
      store().putInt("opacity_" + KINDS[kind].key, percent);
      return true;
   }

   /** The preset the sliders are at, else the last option, "Custom". */
   private static int preset() {
      next:
      for (int i = 0; i < PRESETS.length; i++) {
         for (int k = 0; k < KINDS.length; k++) {
            if (PRESETS[i].percent[k] != Math.round(ALPHA[k] * 100)) {
               continue next;
            }
         }
         return i;
      }
      return PRESETS.length;
   }

   private static void preset(int option) {
      if (option >= 0 && option < PRESETS.length) {
         for (int k = 0; k < KINDS.length; k++) {
            set(k, PRESETS[option].percent[k]);
         }
         SeeThrough.repaint();
      }
      refresh();
   }

   private static String[] presetNames() {
      String[] names = new String[PRESETS.length + 1];
      for (int i = 0; i < PRESETS.length; i++) {
         names[i] = PRESETS[i].name;
      }
      names[PRESETS.length] = "Custom";
      return names;
   }

   private static void hint(NumberField field, String text) {
      try {
         field.hint(text);
      } catch (LinkageError e) {
         // before Framework: Settings 1.3
      }
   }

   /** Shows changed values on the open Settings page. */
   private static void refresh() {
      try {
         Preferences.refreshSettings();
      } catch (LinkageError e) {
         // before Framework: Settings 1.3: shown the next time Settings opens
      }
   }

   private static void on(int area, boolean value) {
      ON[area] = value;
      store().putBoolean(AREAS[area][0], value);
      SeeThrough.repaint();
   }

   @Override
   public void declare(Preferences p) {
      if (!MacBackdrop.MAC) {
         return;
      }
      Page mods = p.page("mods", "Mods");
      Section s = p.section(mods, "liquid_glass", "Liquid Glass");
      p.dropdown("glass_backdrop", "Behind the window", MacBackdrop.options()).in(s).value(() -> backdrop - 1, GlassSettings::choose);
      NumberField soft = p.slider("glass_blur", "Blur", 0, 100).wholeNumbers().in(s)
         .value(() -> Math.round(blur * 100), GlassSettings::blur);
      hint(soft, "Extra blur for what is behind the window. Most useful with Liquid Glass");
      NumberField light = p.slider("glass_luminance", "Luminance", -100, 100).wholeNumbers().in(s)
         .value(() -> Math.round(luminance * 100), GlassSettings::luminance);
      hint(light, "Below 0 what is behind the window gets darker, above 0 lighter. Panels keep their colours");
      p.dropdown("glass_preset", "Opacity preset", presetNames()).in(s).value(GlassSettings::preset, GlassSettings::preset);
      NumberField all = p.slider("glass_overall", "Overall opacity", -100, 100).wholeNumbers().in(s)
         .value(() -> Math.round(overall * 100), GlassSettings::overall);
      hint(all, "Below 0 all panels get clearer, above 0 more solid. The sliders below keep their proportions");
      for (int kind : LISTED) {
         NumberField f = p.slider("glass_opacity_" + KINDS[kind].key, KINDS[kind].label + " (%)", 0, 100).wholeNumbers().in(s)
            .value(() -> Math.round(ALPHA[kind] * 100), v -> opacity(kind, v));
         hint(f, KINDS[kind].hint);
      }
      for (int i = 0; i < AREAS.length; i++) {
         int area = i;
         p.checkbox("glass_" + AREAS[i][0], "See-through: " + AREAS[i][1]).in(s).value(() -> ON[area], v -> on(area, v));
      }
   }
}
