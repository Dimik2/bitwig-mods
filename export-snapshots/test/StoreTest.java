package io.github.badwor7h.exportsnapshots;

import java.io.File;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Store and Json: names, cleaning, write / read round trip, delete. */
public class StoreTest {
    public static void main(String[] a) throws Exception {
        File dir = Files.createTempDirectory("es").toFile();
        Store s = new Store(dir);
        check(s.names().isEmpty(), "empty");
        check(s.nextName().equals("Snapshot 1"), "next 1");
        Map<String, Object> st = new LinkedHashMap<>();
        st.put("n", 3);
        st.put("d", 1.5);
        st.put("b", true);
        st.put("s", "a \"quoted\"\nline / ü");
        st.put("l", List.of(Map.of("id", "x"), "y"));
        st.put("e", new LinkedHashMap<>());
        s.write("State 1", st);
        s.write("stems: no fx", st);
        check(s.names().equals(List.of("State 1", "stems- no fx")), "names " + s.names());
        check(s.nextName().equals("Snapshot 1"), "next after State names");
        Map<String, Object> back = s.read("State 1");
        check(back.get("s").equals(st.get("s")), "string");
        check(((Number) back.get("n")).intValue() == 3 && ((Number) back.get("d")).doubleValue() == 1.5, "numbers");
        check(Boolean.TRUE.equals(back.get("b")), "bool");
        check(((List<?>) back.get("l")).size() == 2, "list");
        check(Store.clean("../a/b").equals("-a-b"), "clean " + Store.clean("../a/b"));
        check(Store.clean("  .hidden ").equals("hidden"), "clean dot");
        check(s.delete("State 1") && !s.exists("State 1"), "delete");
        check(s.exists("stems: no fx"), "exists via clean");
        System.out.println("STORE_TEST_OK");
    }

    static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }
}
