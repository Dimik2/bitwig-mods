import java.nio.file.*;
import java.util.*;
import jdk.internal.org.objectweb.asm.*;
import jdk.internal.org.objectweb.asm.commons.*;
/**
 * Moves the mod's classes out of the unnamed package into io/github/badwor7h/glass. Bitwig's own obfuscated classes are in the
 * unnamed package too, and Patchbay 0.37 takes a mod with classes there for the provider of all of them.
 */
public class Relocate {
   public static void main(String[] a) throws Exception {
      Path root = Path.of(a[0]);
      Map<String, String> names = new HashMap<>();
      List<Path> all = new ArrayList<>();
      try (var s = Files.walk(root)) {
         s.filter(p -> p.toString().endsWith(".class")).forEach(all::add);
      }
      for (Path p : all) {
         String n = root.relativize(p).toString().replace(".class", "");
         if (n.indexOf('/') < 0) {
            String to = "io/github/badwor7h/glass/" + n;
            if (Files.exists(root.resolve(to + ".class"))) throw new IllegalStateException("taken: " + to);
            names.put(n, to);
         }
      }
      Remapper map = new SimpleRemapper(names);
      for (Path p : all) {
         ClassReader r = new ClassReader(Files.readAllBytes(p));
         ClassWriter w = new ClassWriter(0);
         r.accept(new ClassRemapper(w, map), 0);
         Files.delete(p);
         Path out = root.resolve(map.map(r.getClassName()) == null ? r.getClassName() + ".class" : map.map(r.getClassName()) + ".class");
         Files.createDirectories(out.getParent());
         Files.write(out, w.toByteArray());
      }
      System.out.println("moved " + (names.size()) + " classes");
   }
}
