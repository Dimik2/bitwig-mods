package io.github.badwor7h.snapgrid;

import com.bitwig.graphics.ZtI;
import com.bitwig.graphics.haN;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Bitwig 5's Snap icon (two arrows meeting at a line, icons/snap_settings/snap.svg in Bitwig Studio 5),
 * served when Bitwig 6 loads its own snap_settings/snap.svg. Bitwig 6 still ships Bitwig 5's other
 * snap icons unchanged; only this one was redrawn.
 */
final class SnapIcon {
   static final String PATH = "snap_settings/snap.svg";
   private static final byte[] V5 = ("<svg version=\"1.1\" xmlns=\"http://www.w3.org/2000/svg\" width=\"17px\" height=\"17px\" viewBox=\"0 0 17 17\">"
      + "<rect x=\"8\" y=\"3\" width=\"1\" height=\"11\"/>"
      + "<polygon points=\"10,8.501 14,5.5 14,11.5 \"/>"
      + "<polygon points=\"7,8.501 3,11.5 3,5.5 \"/>"
      + "</svg>").getBytes(StandardCharsets.UTF_8);

   /** The icon path Bitwig's loader is opening on this thread. */
   private static final ThreadLocal<String> LOADING = new ThreadLocal<>();

   private SnapIcon() {
   }

   static void loading(String path) {
      LOADING.set(path);
   }

   /** Bitwig's loader turns the icon file into an icon: for snap.svg, Bitwig 5's SVG instead. */
   static haN load(ZtI graphics, InputStream in, String name, double scale) {
      String path = LOADING.get();
      if (path != null && (path.equals(PATH) || path.endsWith("/" + PATH))) {
         try {
            haN v5 = graphics.beI(new ByteArrayInputStream(V5), name, scale);
            if (v5 != null) {
               return v5;
            }
         } catch (Throwable t) {
            Mod.log("v5 Snap icon failed, keeping Bitwig's", t);
         }
      }
      return graphics.beI(in, name, scale);
   }
}
