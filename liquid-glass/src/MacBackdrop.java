
import bml.api.Bml;
import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemoryLayout;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SegmentAllocator;
import java.lang.foreign.StructLayout;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Makes Bitwig's main windows see-through and puts one of macOS's own materials behind them. No native code is shipped; AppKit is asked through the Objective-C runtime.
 *
 * Bitwig draws into a CAMetalLayer whose frames keep their alpha, but it marks the layer and the window opaque.
 * Here both become non-opaque, and an NSVisualEffectView or NSGlassEffectView goes below Bitwig's own view.
 * Only top-level windows without an owner and popups (menus, tooltips) are changed: windows with an owner, such as undocked panels, stay opaque.
 *
 * AppKit runs on the process's main thread, which isn't Bitwig's UI thread. Everything that touches a window runs
 * there: from window notifications, or queued with dispatch_async_f.
 */
public final class MacBackdrop {
   private MacBackdrop() {
   }

   public static final boolean MAC = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("mac");

   private static final int FROSTED = 1, GLASS = 2, WALLPAPER = 3, GLASS_CLEAR = 4;
   // NSVisualEffectMaterial
   private static final long HUD_WINDOW = 13, UNDER_WINDOW_BACKGROUND = 21;
   // NSGlassEffectViewStyle
   private static final long STYLE_REGULAR = 0, STYLE_CLEAR = 1;
   private static final long WIDTH_AND_HEIGHT_SIZABLE = 18, BELOW = -1;

   private static final ValueLayout.OfLong J = ValueLayout.JAVA_LONG;
   private static final ValueLayout.OfDouble D = ValueLayout.JAVA_DOUBLE;
   private static final StructLayout RECT = MemoryLayout.structLayout(D, D, D, D);

   private static boolean tried, ok, started;
   private static MethodHandle setBlur, connection, getClass, sel, isMain, dispatchAsync;
   private static MethodHandle msgP, msgPP, msgPDD, msgZ, msgZP, msgV, msgVP, msgVL, msgVB, msgVD, msgVRect, msgPRect, msgVPLP, msgRect;
   private static MemorySegment mainQueue, applyStub, nsApp;
   private static final Map<String, MemorySegment> SELECTORS = new HashMap<>(), CLASSES = new HashMap<>();

   /** What was put behind a window: the material, a black or white layer over it; and the choice it was made for. */
   private record Behind(long view, long shade, int mode, boolean menu) {
      long[] all() {
         return new long[] {view, shade};
      }
   }

   /** Bitwig's handles of its popup windows. */
   private static final Map<Object, Boolean> MENUS = Collections.synchronizedMap(new WeakHashMap<>());

   /** By NSWindow address; main thread only. */
   private static final Map<Long, Behind> WINDOWS = new HashMap<>();

   // ---- used by the rest of the mod ----

   /** The choices, in the order of the modes from FROSTED on. */
   public static String[] options() {
      boolean glass = !init() || hasGlass();
      String old = glass ? "" : " (macOS 26 or newer, uses Frosted)";
      return new String[] {"Frosted blur", "Liquid Glass" + old, "Wallpaper tint", "Liquid Glass, clear" + old};
   }

   /** The backdrop setting changed: applied at once. */
   public static void changed() {
      queue();
   }

   /** The blur, the luminance or the overall opacity changed. */
   static void adjusted() {
      queue();
   }

   /** A popup window has opened. */
   static void menu(dvT window) {
      try {
         Object handle = field(window, "DDn").get(window);
         if (handle != null) {
            MENUS.put(handle, true);
            queue();
         }
      } catch (ReflectiveOperationException | RuntimeException e) {
         log("menu window", e);
      }
   }

   private static Field field(Object of, String name) throws ReflectiveOperationException {
      for (Class<?> c = of.getClass(); c != null; c = c.getSuperclass()) {
         try {
            Field f = c.getDeclaredField(name);
            f.setAccessible(true);
            return f;
         } catch (NoSuchFieldException e) {
            // in a class above
         }
      }
      throw new NoSuchFieldException(name);
   }

   /** Whether a native window is one of the menus'. Bitwig keeps a window's number. */
   private static boolean isMenu(MemorySegment w) throws Throwable {
      long number = get(w, "windowNumber").address();
      synchronized (MENUS) {
         for (Object handle : MENUS.keySet()) {
            if (number > 0 && field(handle, "KvU").getLong(handle) == number) {
               return true;
            }
         }
      }
      return false;
   }

   /** From the mod's start-up hooks, any thread, any number of times. */
   public static void start() {
      synchronized (MacBackdrop.class) {
         if (started || !MAC) {
            return;
         }
         started = true;
      }
      if (!init()) {
         return;
      }
      try {
         observe();
      } catch (Throwable t) {
         log("window notifications", t);
      }
      queue();
   }

   private static final Set<String> TOLD = ConcurrentHashMap.newKeySet();

   /** To Bitwig's log, once for each kind of error: paints and window changes come by the hundreds. */
   static void log(String what, Throwable t) {
      if (TOLD.add(what)) {
         Bml.mod(GlassSettings.ID).log(what, t);
      }
   }

   // ---- Objective-C ----

   private static synchronized boolean init() {
      if (tried) {
         return ok;
      }
      tried = true;
      if (!MAC) {
         return false;
      }
      try {
         Linker l = Linker.nativeLinker();
         SymbolLookup objc = SymbolLookup.libraryLookup("/usr/lib/libobjc.A.dylib", Arena.global());
         SymbolLookup sys = l.defaultLookup().or(objc);
         ValueLayout P = ValueLayout.ADDRESS;
         ValueLayout Z = ValueLayout.JAVA_BOOLEAN;
         getClass = l.downcallHandle(objc.find("objc_getClass").orElseThrow(), FunctionDescriptor.of(P, P));
         sel = l.downcallHandle(objc.find("sel_registerName").orElseThrow(), FunctionDescriptor.of(P, P));
         MemorySegment send = objc.find("objc_msgSend").orElseThrow();
         msgP = l.downcallHandle(send, FunctionDescriptor.of(P, P, P));
         msgPP = l.downcallHandle(send, FunctionDescriptor.of(P, P, P, P));
         msgPDD = l.downcallHandle(send, FunctionDescriptor.of(P, P, P, D, D));
         msgZ = l.downcallHandle(send, FunctionDescriptor.of(Z, P, P));
         msgZP = l.downcallHandle(send, FunctionDescriptor.of(Z, P, P, P));
         msgV = l.downcallHandle(send, FunctionDescriptor.ofVoid(P, P));
         msgVP = l.downcallHandle(send, FunctionDescriptor.ofVoid(P, P, P));
         msgVL = l.downcallHandle(send, FunctionDescriptor.ofVoid(P, P, J));
         msgVB = l.downcallHandle(send, FunctionDescriptor.ofVoid(P, P, Z));
         msgVD = l.downcallHandle(send, FunctionDescriptor.ofVoid(P, P, D));
         msgVRect = l.downcallHandle(send, FunctionDescriptor.ofVoid(P, P, RECT));
         msgPRect = l.downcallHandle(send, FunctionDescriptor.of(P, P, P, RECT));
         msgVPLP = l.downcallHandle(send, FunctionDescriptor.ofVoid(P, P, P, J, P));
         boolean arm = System.getProperty("os.arch", "").contains("aarch64");   // Intel returns a struct this big through objc_msgSend_stret
         msgRect = l.downcallHandle(arm ? send : objc.find("objc_msgSend_stret").orElseThrow(), FunctionDescriptor.of(RECT, P, P));
         isMain = l.downcallHandle(sys.find("pthread_main_np").orElseThrow(), FunctionDescriptor.of(ValueLayout.JAVA_INT));
         mainQueue = sys.find("_dispatch_main_q").orElseThrow();   // dispatch_get_main_queue() is &_dispatch_main_q
         dispatchAsync = l.downcallHandle(sys.find("dispatch_async_f").orElseThrow(), FunctionDescriptor.ofVoid(P, P, P));
         applyStub = l.upcallStub(MethodHandles.lookup().findStatic(MacBackdrop.class, "applyAll",
            MethodType.methodType(void.class, MemorySegment.class)), FunctionDescriptor.ofVoid(P), Arena.global());
         // the global NSApp: unlike +sharedApplication, reading it never creates the application
         nsApp = SymbolLookup.libraryLookup("/System/Library/Frameworks/AppKit.framework/AppKit", Arena.global())
            .find("NSApp").orElseThrow().reinterpret(8);
         try {   // private, but what terminals use for their blur since many macOS versions
            SymbolLookup cg = SymbolLookup.libraryLookup("/System/Library/Frameworks/ApplicationServices.framework/ApplicationServices", Arena.global())
               .or(SymbolLookup.libraryLookup("/System/Library/Frameworks/CoreGraphics.framework/CoreGraphics", Arena.global()));
            ValueLayout I = ValueLayout.JAVA_INT;
            connection = l.downcallHandle(cg.find("CGSMainConnectionID").orElseThrow(), FunctionDescriptor.of(I));
            setBlur = l.downcallHandle(cg.find("CGSSetWindowBackgroundBlurRadius").orElseThrow(), FunctionDescriptor.of(I, I, I, I));
         } catch (RuntimeException e) {
            setBlur = null;
            log("no extra blur", e);
         }
         ok = true;
      } catch (Throwable t) {
         log("macOS calls unavailable", t);
      }
      return ok;
   }

   private static MemorySegment named(MethodHandle lookup, String name) throws Throwable {
      try (Arena a = Arena.ofConfined()) {
         byte[] utf8 = name.getBytes(StandardCharsets.UTF_8);
         MemorySegment c = a.allocate(utf8.length + 1L);
         MemorySegment.copy(utf8, 0, c, ValueLayout.JAVA_BYTE, 0, utf8.length);
         return (MemorySegment) lookup.invokeExact(c);
      }
   }

   private static MemorySegment sel(String name) throws Throwable {
      synchronized (SELECTORS) {
         MemorySegment s = SELECTORS.get(name);
         if (s == null) {
            SELECTORS.put(name, s = named(sel, name));
         }
         return s;
      }
   }

   private static MemorySegment cls(String name) throws Throwable {
      synchronized (CLASSES) {
         MemorySegment c = CLASSES.get(name);
         if (c == null) {
            c = named(getClass, name);
            if (c.address() != 0) {
               CLASSES.put(name, c);
            }
         }
         return c;
      }
   }

   private static boolean hasGlass() {
      try {
         return cls("NSGlassEffectView").address() != 0;
      } catch (Throwable t) {
         return false;
      }
   }

   private static MemorySegment get(MemorySegment o, String name) throws Throwable {
      return (MemorySegment) msgP.invokeExact(o, sel(name));
   }

   private static boolean is(MemorySegment o, String name) throws Throwable {
      return (boolean) msgZ.invokeExact(o, sel(name));
   }

   private static boolean responds(MemorySegment o, String name) throws Throwable {
      return (boolean) msgZP.invokeExact(o, sel("respondsToSelector:"), sel(name));
   }

   private static void set(MemorySegment o, String name, boolean v) throws Throwable {
      msgVB.invokeExact(o, sel(name), v);
   }

   private static void set(MemorySegment o, String name, long v) throws Throwable {
      msgVL.invokeExact(o, sel(name), v);
   }

   private static void set(MemorySegment o, String name, MemorySegment v) throws Throwable {
      msgVP.invokeExact(o, sel(name), v);
   }

   /** An autoreleased NSString. */
   private static MemorySegment string(String s) throws Throwable {
      try (Arena a = Arena.ofConfined()) {
         byte[] utf8 = s.getBytes(StandardCharsets.UTF_8);
         MemorySegment c = a.allocate(utf8.length + 1L);
         MemorySegment.copy(utf8, 0, c, ValueLayout.JAVA_BYTE, 0, utf8.length);
         return (MemorySegment) msgPP.invokeExact(cls("NSString"), sel("stringWithUTF8String:"), c);
      }
   }

   // ---- when ----

   private static void queue() {
      if (!init()) {
         return;
      }
      try {
         dispatchAsync.invokeExact(mainQueue, MemorySegment.NULL, applyStub);
      } catch (Throwable t) {
         log("queueing", t);
      }
   }

   /** CFNotificationCenter's local centre is the one AppKit posts its window notifications to. */
   private static void observe() throws Throwable {
      Linker l = Linker.nativeLinker();
      ValueLayout P = ValueLayout.ADDRESS;
      SymbolLookup cf = SymbolLookup.libraryLookup("/System/Library/Frameworks/CoreFoundation.framework/CoreFoundation", Arena.global());
      MethodHandle local = l.downcallHandle(cf.find("CFNotificationCenterGetLocalCenter").orElseThrow(), FunctionDescriptor.of(P));
      MethodHandle add = l.downcallHandle(cf.find("CFNotificationCenterAddObserver").orElseThrow(), FunctionDescriptor.ofVoid(P, P, P, P, P, J));
      MethodHandle makeString = l.downcallHandle(cf.find("CFStringCreateWithCString").orElseThrow(), FunctionDescriptor.of(P, P, P, ValueLayout.JAVA_INT));
      FunctionDescriptor callback = FunctionDescriptor.ofVoid(P, P, P, P, P);
      MethodType type = MethodType.methodType(void.class, MemorySegment.class, MemorySegment.class, MemorySegment.class, MemorySegment.class, MemorySegment.class);
      MemorySegment changed = l.upcallStub(MethodHandles.lookup().findStatic(MacBackdrop.class, "windowChanged", type), callback, Arena.global());
      MemorySegment closed = l.upcallStub(MethodHandles.lookup().findStatic(MacBackdrop.class, "windowClosed", type), callback, Arena.global());
      MemorySegment centre = (MemorySegment) local.invokeExact();
      String[] names = {"NSWindowDidChangeOcclusionStateNotification", "NSWindowDidBecomeKeyNotification", "NSWindowDidResizeNotification",
         "NSWindowDidEnterFullScreenNotification", "NSWindowDidExitFullScreenNotification", "NSWindowWillCloseNotification"};
      for (String n : names) {
         MemorySegment name;
         try (Arena a = Arena.ofConfined()) {
            byte[] ascii = n.getBytes(StandardCharsets.US_ASCII);
            MemorySegment c = a.allocate(ascii.length + 1L);
            MemorySegment.copy(ascii, 0, c, ValueLayout.JAVA_BYTE, 0, ascii.length);
            name = (MemorySegment) makeString.invokeExact(MemorySegment.NULL, c, 0x08000100);   // kCFStringEncodingUTF8; kept for good
         }
         MemorySegment to = n.startsWith("NSWindowWillClose") ? closed : changed;
         add.invokeExact(centre, applyStub, to, name, MemorySegment.NULL, 4L);   // deliver immediately; applyStub is only an identity
      }
   }

   // ---- on the main thread; these are called from native code, so nothing may be thrown out of them ----

   private static void windowChanged(MemorySegment centre, MemorySegment observer, MemorySegment name, MemorySegment window, MemorySegment info) {
      try {
         apply(window);
      } catch (Throwable t) {
         log("window", t);
      }
   }

   private static void windowClosed(MemorySegment centre, MemorySegment observer, MemorySegment name, MemorySegment window, MemorySegment info) {
      try {
         Behind was = WINDOWS.remove(window.address());
         if (was != null) {
            remove(was);
         }
      } catch (Throwable t) {
         log("window closing", t);
      }
   }

   private static void applyAll(MemorySegment context) {
      try {
         MemorySegment app = nsApp.get(ValueLayout.ADDRESS, 0);
         if (app.address() == 0) {
            return;   // Bitwig hasn't made its application yet: the notifications bring its windows
         }
         MemorySegment windows = get(app, "windows");
         long n = get(windows, "count").address();
         MemorySegment each = get(windows, "objectEnumerator");
         Set<Long> open = new HashSet<>();
         for (long i = 0; i < n; i++) {
            MemorySegment w = get(each, "nextObject");
            if (w.address() == 0) {
               break;
            }
            open.add(w.address());
            apply(w);
         }
         for (Long gone : WINDOWS.keySet().stream().filter(w -> !open.contains(w)).toList()) {   // menus that went without a word
            remove(WINDOWS.remove(gone));
         }
      } catch (Throwable t) {
         log("windows", t);
      }
   }

   private static void apply(MemorySegment w) throws Throwable {
      if (w.address() == 0 || (int) isMain.invokeExact() != 1) {
         return;
      }
      MemorySegment bw = cls("BWWindow");
      if (bw.address() == 0 || !(boolean) msgZP.invokeExact(w, sel("isKindOfClass:"), bw)) {
         return;
      }
      boolean menu = is(w, "isPopup") && isMenu(w);
      if (!menu && (is(w, "isPopup") || get(w, "ownerWindow").address() != 0)) {
         return;   // other popups and dialogs stay as they are
      }
      MemorySegment content = get(w, "contentView");
      if (content.address() == 0) {
         return;
      }
      MemorySegment layer = get(content, "layer"), frameView = get(content, "superview");
      if (layer.address() == 0 || frameView.address() == 0) {
         return;
      }
      int mode = GlassSettings.backdrop();
      if ((mode == GLASS || mode == GLASS_CLEAR) && !hasGlass()) {
         mode = FROSTED;
      }
      Behind now = WINDOWS.get(w.address());
      if (now != null && now.mode == mode && get(MemorySegment.ofAddress(now.view), "superview").address() == frameView.address()) {
         for (long view : now.all()) {
            place(MemorySegment.ofAddress(view), content);
         }
         adjust(w, now);
         return;
      }
      // also for a known address: a closed menu's window can leave it to a new one
      MemorySegment nearlyClear = (MemorySegment) msgPDD.invokeExact(cls("NSColor"), sel("colorWithWhite:alpha:"), 0.0, 0.001);
      set(w, "setOpaque:", false);
      set(w, "setBackgroundColor:", nearlyClear);
      set(w, "setIgnoresMouseEvents:", false);   // said outright, clicks on fully clear parts stay in Bitwig
      set(layer, "setOpaque:", false);
      set(layer, "setBackgroundColor:", MemorySegment.NULL);
      if (now != null) {
         remove(now);
      }
      WINDOWS.remove(w.address());
      MemorySegment view = make(mode, content);
      if (menu && responds(view, "setCornerRadius:")) {
         msgVD.invokeExact(view, sel("setCornerRadius:"), 0.0);   // Liquid Glass rounds itself, a menu's window is square
      }
      Behind made = new Behind(view.address(), shade(content).address(), mode, menu);
      for (long each : made.all()) {   // each right below Bitwig's view, so above the one before
         msgVPLP.invokeExact(frameView, sel("addSubview:positioned:relativeTo:"), MemorySegment.ofAddress(each), BELOW, content);
      }
      adjust(w, made);
      msgV.invokeExact(w, sel("invalidateShadow"));
      WINDOWS.put(w.address(), made);
   }

   /** The blur last set, by window number. */
   private static final Map<Integer, Integer> BLURS = new HashMap<>();

   /** The blur, the luminance, and how solid a menu's material is. */
   private static void adjust(MemorySegment w, Behind b) throws Throwable {
      MemorySegment view = MemorySegment.ofAddress(b.view), shade = MemorySegment.ofAddress(b.shade);
      double light = GlassSettings.luminance(), blur = GlassSettings.blur();
      if (b.menu) {
         msgVD.invokeExact(view, sel("setAlphaValue:"), (double) GlassSettings.menuMaterial());
         blur = Math.max(blur, 0.4);   // text lies on it, and a thin material doesn't blur enough
      }
      set(shade, "setHidden:", light == 0);
      set(get(shade, "layer"), "setBackgroundColor:", get(get(cls("NSColor"), light < 0 ? "blackColor" : "whiteColor"), "CGColor"));
      msgVD.invokeExact(shade, sel("setAlphaValue:"), light < 0 ? -light * 0.85 : light * 0.5);
      // the window server blurs what is behind the window before the material gets to see it
      int number = (int) get(w, "windowNumber").address(), radius = (int) Math.round(blur * 60);
      if (setBlur == null || number <= 0 || BLURS.getOrDefault(number, 0) == radius) {
         return;
      }
      BLURS.put(number, radius);
      int error = (int) setBlur.invokeExact((int) connection.invokeExact(), number, Math.max(radius, 1));   // 0 could switch it off for good
      if (error != 0) {
         log("the blur", new IllegalStateException("error " + error));
      }
   }

   private static void remove(Behind b) throws Throwable {
      for (long each : b.all()) {
         msgV.invokeExact(MemorySegment.ofAddress(each), sel("removeFromSuperview"));
         msgV.invokeExact(MemorySegment.ofAddress(each), sel("release"));
      }
   }

   /** A view for one colour, retained. */
   private static MemorySegment shade(MemorySegment content) throws Throwable {
      MemorySegment view = get(cls("NSView"), "alloc");
      try (Arena a = Arena.ofConfined()) {
         view = (MemorySegment) msgPRect.invokeExact(view, sel("initWithFrame:"), rect(a, content));
      }
      set(view, "setAutoresizingMask:", WIDTH_AND_HEIGHT_SIZABLE);
      MemorySegment layer = get(cls("CALayer"), "layer");
      set(view, "setLayer:", layer);
      set(view, "setWantsLayer:", true);
      return view;
   }

   private static MemorySegment rect(Arena a, MemorySegment view) throws Throwable {
      return (MemorySegment) msgRect.invokeExact((SegmentAllocator) a, view, sel("frame"));
   }

   private static void place(MemorySegment view, MemorySegment content) throws Throwable {
      try (Arena a = Arena.ofConfined()) {
         MemorySegment want = rect(a, content);
         if (want.mismatch(rect(a, view)) >= 0) {
            msgVRect.invokeExact(view, sel("setFrame:"), want);
         }
      }
   }

   /** The material's view, retained. */
   private static MemorySegment make(int mode, MemorySegment content) throws Throwable {
      boolean glass = mode == GLASS || mode == GLASS_CLEAR;
      MemorySegment view = get(cls(glass ? "NSGlassEffectView" : "NSVisualEffectView"), "alloc");
      try (Arena a = Arena.ofConfined()) {
         view = (MemorySegment) msgPRect.invokeExact(view, sel("initWithFrame:"), rect(a, content));
      }
      set(view, "setAutoresizingMask:", WIDTH_AND_HEIGHT_SIZABLE);
      // Bitwig is dark whatever the system's appearance is
      MemorySegment dark = (MemorySegment) msgPP.invokeExact(cls("NSAppearance"), sel("appearanceNamed:"), string("NSAppearanceNameDarkAqua"));
      if (dark.address() != 0) {
         set(view, "setAppearance:", dark);
      }
      if (glass) {
         if (responds(view, "setStyle:")) {
            set(view, "setStyle:", mode == GLASS ? STYLE_REGULAR : STYLE_CLEAR);
         }
      } else {
         set(view, "setMaterial:", mode == WALLPAPER ? UNDER_WINDOW_BACKGROUND : HUD_WINDOW);
         set(view, "setBlendingMode:", 0L);   // behind the window
         set(view, "setState:", 1L);   // active also while another app is in front
      }
      return view;
   }
}
