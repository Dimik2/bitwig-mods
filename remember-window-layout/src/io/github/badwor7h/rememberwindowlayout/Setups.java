package io.github.badwor7h.rememberwindowlayout;

import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** The saved setups and how one is chosen. Plain Java, no Bitwig classes: tested on its own. */
final class Setups {
    static final int MAX_SETUPS = 30;
    static final char NORMAL = 'N', MAXIMIZED = 'M', FULLSCREEN = 'F';

    /** A rectangle in Bitwig's screen coordinates. */
    record Rect(int x, int y, int w, int h) {
        boolean sameSize(Rect o) { return w == o.w && h == o.h; }

        boolean near(Rect o, int by) {
            return Math.abs(x - o.x) <= by && Math.abs(y - o.y) <= by
                && Math.abs(w - o.w) <= by && Math.abs(h - o.h) <= by;
        }

        /** The area shared with {@code o}. */
        long shared(Rect o) {
            long sw = Math.min(x + w, o.x + o.w) - Math.max(x, o.x), sh = Math.min(y + h, o.y + o.h) - Math.max(y, o.y);
            return sw > 0 && sh > 0 ? sw * sh : 0;
        }

        Rect moved(int dx, int dy) { return new Rect(x + dx, y + dy, w, h); }

        boolean contains(Rect o) {
            return o.x >= x && o.y >= y && o.x + o.w <= x + w && o.y + o.h <= y + h;
        }

        /** This rectangle, made to fit inside {@code d}. */
        Rect fit(Rect d) {
            int nw = Math.min(w, d.w), nh = Math.min(h, d.h);
            return new Rect(Math.max(d.x, Math.min(x, d.x + d.w - nw)), Math.max(d.y, Math.min(y, d.y + d.h - nh)), nw, nh);
        }

        String text() { return x + "," + y + "," + w + "," + h; }

        static Rect parse(String s) {
            String[] p = s.split(",");
            if (p.length != 4) throw new IllegalArgumentException(s);
            return new Rect(Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]));
        }
    }

    /** One window: its monitor's position in the setup's list, its state, its size when not maximized (or null), its size as last seen. */
    record Window(int display, char mode, Rect normal, Rect shown) { }

    /** The windows of one of Bitwig's display profiles on one arrangement of monitors. */
    record Setup(String profile, List<Rect> displays, List<Window> windows) {
        boolean isFor(String profile, List<Rect> displays) {
            return this.profile.equals(profile) && this.displays.equals(displays);
        }
    }

    private Setups() { }

    // ---------------------------------------------------------------- text form

    static String format(List<Setup> setups) {
        StringBuilder b = new StringBuilder();
        for (Setup s : setups) {
            if (b.length() > 0) b.append(';');
            b.append(URLEncoder.encode(s.profile, StandardCharsets.UTF_8)).append('|');
            for (int i = 0; i < s.displays.size(); i++) b.append(i > 0 ? "/" : "").append(s.displays.get(i).text());
            b.append('|');
            for (int i = 0; i < s.windows.size(); i++) {
                Window w = s.windows.get(i);
                b.append(i > 0 ? "/" : "").append(w.display).append(':').append(w.mode).append(':')
                 .append(w.normal == null ? "-" : w.normal.text()).append(':').append(w.shown.text());
            }
        }
        return b.toString();
    }

    /** Reads the text form; an entry that can't be read is left out. */
    static List<Setup> parse(String text) {
        List<Setup> out = new ArrayList<>();
        if (text == null || text.isEmpty()) return out;
        for (String entry : text.split(";")) {
            try {
                String[] p = entry.split("\\|");
                List<Rect> displays = new ArrayList<>();
                for (String d : p[1].split("/")) displays.add(Rect.parse(d));
                List<Window> windows = new ArrayList<>();
                for (String w : p[2].split("/")) {
                    String[] f = w.split(":");
                    int display = Integer.parseInt(f[0]);
                    if (display < 0 || display >= displays.size()) throw new IllegalArgumentException(w);
                    windows.add(new Window(display, f[1].charAt(0), f[2].equals("-") ? null : Rect.parse(f[2]), Rect.parse(f[3])));
                }
                out.add(new Setup(URLDecoder.decode(p[0], StandardCharsets.UTF_8), displays, windows));
            } catch (RuntimeException unreadable) {
                // left out
            }
        }
        return out;
    }

    // ---------------------------------------------------------------- choosing and saving

    /** The setup saved for these monitors, or one for the same monitors placed differently, moved along; else null. */
    static Setup find(List<Setup> setups, String profile, List<Rect> displays) {
        for (Setup s : setups) if (s.isFor(profile, displays)) return s;
        for (Setup s : setups) {
            Setup moved = s.profile.equals(profile) ? rearranged(s, displays) : null;
            if (moved != null) return moved;
        }
        return null;
    }

    private static Setup rearranged(Setup s, List<Rect> displays) {
        if (s.displays.size() != displays.size()) return null;
        int[] to = new int[displays.size()];
        boolean[] taken = new boolean[displays.size()];
        for (int i = 0; i < to.length; i++) {
            to[i] = -1;
            for (int j = 0; j < to.length && to[i] < 0; j++) {
                if (!taken[j] && s.displays.get(i).sameSize(displays.get(j))) to[i] = j;
            }
            if (to[i] < 0) return null;
            taken[to[i]] = true;
        }
        List<Window> windows = new ArrayList<>();
        for (Window w : s.windows) {
            Rect from = s.displays.get(w.display), now = displays.get(to[w.display]);
            int dx = now.x - from.x, dy = now.y - from.y;
            windows.add(new Window(to[w.display], w.mode, w.normal == null ? null : w.normal.moved(dx, dy), w.shown.moved(dx, dy)));
        }
        return new Setup(s.profile, displays, windows);
    }

    /** Puts a setup first in the list, in place of an older one for the same monitors. */
    static List<Setup> with(List<Setup> setups, Setup now) {
        List<Setup> out = new ArrayList<>();
        out.add(now);
        for (Setup s : setups) {
            if (out.size() < MAX_SETUPS && !s.isFor(now.profile, now.displays)) out.add(s);
        }
        return out;
    }

    /** The monitor most of a window is on, as a position in the list; {@code otherwise} if it's on none. */
    static int displayOf(Rect window, List<Rect> displays, int otherwise) {
        int best = otherwise;
        long most = 0;
        for (int i = 0; i < displays.size(); i++) {
            long shared = window.shared(displays.get(i));
            if (shared > most) {
                most = shared;
                best = i;
            }
        }
        return best;
    }

    /**
     * What to save for a window that is {@code mode} at {@code shown}. A maximized window keeps the size it had
     * before, so Restore still has somewhere to go.
     */
    static Window window(int display, char mode, Rect shown, Window before) {
        if (mode == NORMAL) return new Window(display, mode, shown, shown);
        Rect normal = before != null && before.display == display ? before.normal : null;
        return new Window(display, mode, normal, shown);
    }

    /**
     * The bounds to open a window with. A maximized one opens at its smaller size and is maximized from there:
     * opened at full size, maximizing it again could shrink it (on macOS, zooming switches back and forth).
     */
    static Rect opening(Window w, List<Rect> displays) {
        Rect d = displays.get(w.display);
        if (w.mode == NORMAL) return onScreen(w.shown, w.display, displays);
        Rect n = w.normal;
        if (n == null || !d.contains(n) || (n.w >= d.w * 0.94 && n.h >= d.h * 0.88)) return smaller(d);
        return n;
    }

    static Rect smaller(Rect d) {
        int w = (int) (d.w * 0.8), h = (int) (d.h * 0.8);
        return new Rect(d.x + (d.w - w) / 2, d.y + (d.h - h) / 2, w, h);
    }

    /** The bounds as saved if they lie on the monitors, else made to fit on the window's own. */
    static Rect onScreen(Rect r, int display, List<Rect> displays) {
        int x0 = Integer.MAX_VALUE, y0 = x0, x1 = Integer.MIN_VALUE, y1 = x1;
        for (Rect d : displays) {
            x0 = Math.min(x0, d.x); y0 = Math.min(y0, d.y);
            x1 = Math.max(x1, d.x + d.w); y1 = Math.max(y1, d.y + d.h);
        }
        return new Rect(x0, y0, x1 - x0, y1 - y0).contains(r) ? r : r.fit(displays.get(display));
    }
}
