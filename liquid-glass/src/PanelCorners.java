import com.bitwig.base.geom.PPh;
import com.bitwig.graphics.mew;
import com.bitwig.graphics.vNx;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Map;

/**
 * Framework: Interface rounds panels with masks: it (before 1.0) sees a panel's square fill, works out the curve, and when the panel is
 * done paints the area outside the curve in the solid colour behind it. Glass isn't filled through Bitwig, so the framework
 * wouldn't see it, and its solid colour would show on glass.
 *
 * So it is told of every glass fill, and gets a canvas for its corners that paints them in the glass behind.
 * Without that framework, or if it changes inside, all this does nothing.
 */
final class PanelCorners {
   private PanelCorners() {
   }

   private static Map<Object, Object> masks, painting;
   private static MethodHandle background;
   private static final boolean FOUND = MacBackdrop.MAC && find();

   @SuppressWarnings("unchecked")
   private static Map<Object, Object> map(Class<?> shapes, String name) throws ReflectiveOperationException {
      Field f = shapes.getDeclaredField(name);
      f.setAccessible(true);
      return (Map<Object, Object>) f.get(null);
   }

   private static boolean find() {
      try {
         Class<?> shapes = Class.forName("bml.panels.Shapes");
         masks = map(shapes, "MASKS");
         painting = map(shapes, "PAINTING");
         Method m = shapes.getDeclaredMethod("background", mew.class, PPh.class, iK.class);
         m.setAccessible(true);
         background = MethodHandles.lookup().unreflect(m);
         return true;
      } catch (ClassNotFoundException | NoSuchFieldException e) {
         return false;   // not installed, or 1.0 and later, which round panels the way Bitwig does: SeeThrough.corners()
      } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
         MacBackdrop.log("the panel framework's corners stay solid", e);
         return false;
      }
   }

   /** A widget's background was painted as glass; the framework is shown the solid fill it stands for. */
   static void filled(mew canvas, PPh all, iK solid) {
      if (!FOUND) {
         return;
      }
      try {
         mew measuring = (mew) Proxy.newProxyInstance(mew.class.getClassLoader(), new Class<?>[] {mew.class},
            (self, method, args) -> method.getReturnType() == void.class ? null : call(canvas, method, args));   // nothing is drawn
         background.invokeExact(measuring, all, solid);
      } catch (Throwable t) {
         MacBackdrop.log("the panel framework's corners", t);
      }
   }

   /** After any widget's background: its corners, if the framework rounds it, are painted through glass. */
   static void corners(dws widget, mew canvas) {
      if (!FOUND || masks.isEmpty() || !masks.containsKey(widget)) {
         return;
      }
      boolean[] glassy = {false};
      painting.put(widget, Proxy.newProxyInstance(mew.class.getClassLoader(), new Class<?>[] {mew.class}, (self, method, args) -> {
         if (args != null && args.length == 1 && args[0] instanceof iK && method.getReturnType() == void.class) {
            iK glass = SeeThrough.area(widget) < 0 ? null : SeeThrough.behind(widget);
            if (glass != null) {
               canvas.Dmn();
               canvas.sxw(vNx.valueOf("SOURCE"));
               canvas.oUy(glass);
               glassy[0] = true;
               return null;
            }
         }
         Object result = call(canvas, method, args);
         if (glassy[0] && method.getName().equals("Nr") && args == null) {   // the fill
            glassy[0] = false;
            canvas.Jib();
         }
         return result;
      }));
   }

   private static Object call(mew canvas, Method method, Object[] args) throws Throwable {
      try {
         return method.invoke(canvas, args);
      } catch (InvocationTargetException e) {
         throw e.getCause();
      }
   }
}
