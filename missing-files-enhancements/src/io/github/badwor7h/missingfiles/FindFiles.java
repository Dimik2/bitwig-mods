package io.github.badwor7h.missingfiles;

import bitwig.obf.Kpw;  // a file type
import bitwig.obf.MkI;  // a file's state
import bitwig.obf.cLW;  // points a project's file at another file on disk
import bitwig.obf.cMk;  // the Project panel's file list
import bitwig.obf.dBz;  // a button
import bitwig.obf.dMt;  // a menu
import bitwig.obf.dQF;  // where a menu opens at a widget
import bitwig.obf.dQP;  // the same
import bitwig.obf.drf;  // Bitwig's UI
import bitwig.obf.dwF;  // a widget
import com.bitwig.base.io.Lpf; // a file
import com.bitwig.flt.app.Hvv; // Bitwig
import com.bitwig.flt.document.core.iface.bMt; // a project
import com.bitwig.flt.document.core.iface.rMD; // a file the project uses
import com.bitwig.flt.document.core.master.Qgw; // the same, with its size and checksum
import com.bitwig.flt.document.core.master.fRJ; // an audio file's use, with its length, sample rate and channels
import com.bitwig.flt.library.metadata.master.YjF; // what an audio file is
import com.bitwig.flt.library.metadata.reader.eKb; // reads what a file is
import com.bitwig.windowing_system.JSA; // told when a file dialog closes
import com.bitwig.windowing_system.Jpp; // a file dialog
import bml.notifications.Notifications;
import bml.notifications.Task;
import io.github.badwor7h.missingfiles.Matcher.Audio;
import io.github.badwor7h.missingfiles.Matcher.Match;
import io.github.badwor7h.missingfiles.Matcher.Suspect;
import io.github.badwor7h.missingfiles.Matcher.Wanted;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/** Finds missing files and replaces files with the same audio in another format. */
final class FindFiles {
    /** Every audio format Bitwig opens. */
    private static final String[] AUDIO = { "wav", "aif", "aiff", "aifc", "flac", "mp3", "ogg", "opus", "m4a", "aac", "mka", "wma" };
    /** The icon of Bitwig's Find All button. */
    private static final String SEARCH_ICON = "find_file.svg";
    private static boolean busy;

    private FindFiles() { }

    private record Missing(rMD file, Wanted wanted) { }

    /** What the last search left: the files the user can choose from, by missing file. */
    private static final Map<rMD, List<Suspect>> SUSPECTS = new java.util.WeakHashMap<>();
    private static final Map<cMk, java.lang.ref.WeakReference<dBz>> BUTTONS = new java.util.WeakHashMap<>();
    /** Longer than this after the click, a menu would open while the user does something else. */
    private static final long MENU_WITHIN = 4000; // ms
    /** The longest search without a chosen folder. */
    private static final long EVERYWHERE = 12_000; // ms

    static void button(cMk list, dBz button) {
        if (list != null) BUTTONS.put(list, new java.lang.ref.WeakReference<>(button));
    }

    /** Find All: looks around where the files were. What's left goes into a menu at the button. UI thread. */
    static void everywhere(cMk list, Jpp dialog) {
        List<Missing> missing = missing(list.ie().ocs().beI());
        if (missing.isEmpty()) {
            MissingFiles.toast("No files are missing");
            return;
        }
        if (busy) {
            MissingFiles.toast("Still looking for missing files");
            return;
        }
        long clicked = System.currentTimeMillis();
        search(missing, list, null, (found, cancelled) -> {
            List<Missing> left = still(missing);
            if (left.isEmpty()) {
                MissingFiles.toast(missing.size() == 1 ? "Found " + missing.get(0).wanted.name() : "Found all " + missing.size() + " missing files");
                return;
            }
            if (found > 0) MissingFiles.toast("Found " + found + " of " + missing.size() + " missing files");
            java.lang.ref.WeakReference<dBz> ref = BUTTONS.get(list);
            dBz button = ref == null ? null : ref.get();
            boolean late = System.currentTimeMillis() - clicked > MENU_WITHIN;
            if (cancelled || button == null || button.L_() || !button.vTn() || late) {
                if (found == 0) MissingFiles.toast(count(left.size()) + " still missing. Right-click one to choose or search in a folder");
                return;
            }
            dMt menu = dMt.MgQ(button);
            int shown = 0;
            for (Missing m : left) {
                List<Suspect> suspects = SUSPECTS.get(m.file);
                if (suspects == null || suspects.isEmpty() || shown++ >= 4) continue;
                menu.Gef("Replace " + m.wanted.name() + " with");
                addSuspects(menu, m.file, suspects);
            }
            if (shown == 0) menu.Gef(left.size() == 1 ? left.get(0).wanted.name() + " not found" : left.size() + " files not found");
            else menu.fpX();
            String what = shown == 0 ? "Search in a Folder\u2026"
                : left.size() == 1 ? "Search for " + left.get(0).wanted.name() + " in a Folder\u2026" : "Search for " + left.size() + " Files in a Folder\u2026";
            menu.beI(what, (Runnable) () -> chooseFolder(list, left)).wGt(SEARCH_ICON);
            menu.beI(new dQP((dwF) button, dQF.Gef, dQF.BBg), true); // as Bitwig's dropdowns open
        });
    }

    /** In a missing file's right-click menu: the files it could be, and the search in a folder. */
    static void addTo(dMt menu, cMk list, List<rMD> files) {
        List<Missing> missing = missing(files);
        if (missing.isEmpty()) return;
        List<Suspect> suspects = missing.size() == 1 ? SUSPECTS.get(missing.get(0).file) : null;
        if (suspects != null && !suspects.isEmpty()) addSuspects(menu.sCA("Replace With"), missing.get(0).file, suspects);
        menu.beI("Search in a Folder\u2026", (Runnable) () -> chooseFolder(list, missing)).wGt(SEARCH_ICON);
    }

    private static void addSuspects(dMt menu, rMD file, List<Suspect> suspects) {
        for (Suspect s : suspects) {
            File f = s.file();
            String about = f.getParentFile() == null ? "" : f.getParentFile().getName();
            if (s.seconds() > 0) about += (about.isEmpty() ? "" : ", ") + Matcher.length(s.seconds());
            menu.beI(about.isEmpty() ? f.getName() : f.getName() + "  (" + about + ")", (Runnable) () -> {
                try {
                    if (file.L_()) return;
                    if (!f.isFile()) {
                        MissingFiles.toast(f.getName() + " isn't there any more");
                        return;
                    }
                    Runnable check = beforeReplacing(file, f);
                    link(file, f);
                    if (check != null) check.run();
                } catch (Throwable t) {
                    MissingFiles.fail("replacing with the chosen file failed", t);
                }
            });
        }
    }

    private static void chooseFolder(cMk list, List<Missing> missing) {
        try {
            Jpp dialog = list.eRI();
            dialog.beI(missing.size() == 1 ? "Select a folder to search for " + missing.get(0).wanted.name()
                : "Select a folder to search for " + missing.size() + " missing files");
            dialog.beI(com.bitwig.windowing_system.Lpf.sCA); // folders
            dialog.beI((JSA) closed -> {
                if (closed.Heb() || closed.unz() == null) return; // cancelled
                List<rMD> files = new ArrayList<>();
                for (Missing m : still(missing)) files.add(m.file);
                inFolder(files, closed.unz());
            });
            dialog.wGt();
        } catch (Throwable t) {
            MissingFiles.fail("asking for a folder failed", t);
        }
    }

    /** A folder was chosen, for all missing files or one of them. UI thread. */
    static void inFolder(List<?> files, File folder) {
        List<Missing> missing = missing(files);
        if (missing.isEmpty()) return;
        if (busy) {
            MissingFiles.toast("Still looking for missing files");
            return;
        }
        search(missing, null, folder, (found, cancelled) -> {
            List<Missing> left = still(missing);
            if (left.isEmpty()) {
                MissingFiles.toast(missing.size() == 1 ? "Found " + missing.get(0).wanted.name() : "Found all " + missing.size() + " missing files");
                return;
            }
            StringBuilder names = new StringBuilder();
            boolean suspects = false;
            for (int i = 0; i < left.size(); i++) {
                List<Suspect> could = SUSPECTS.get(left.get(i).file);
                suspects |= could != null && !could.isEmpty();
                if (i < 3) names.append(i == 0 ? "" : ", ").append(left.get(i).wanted.name());
            }
            if (left.size() > 3) names.append(" and ").append(left.size() - 3).append(" more");
            MissingFiles.toast((cancelled ? "Search cancelled. " : "")
                + (found == 0 ? "Not found in " + folder.getName() + ": " : "Found " + found + " of " + missing.size() + ". Still missing: ") + names
                + (suspects ? ". Right-click for similar files" : ""));
        });
    }

    private static String count(int files) {
        return files == 1 ? "1 file" : files + " files";
    }

    /** Points the project's file at another one. UI thread. */
    static void link(rMD file, File with) {
        cLW.beI(file, with);
    }

    private interface Done {
        void run(int found, boolean cancelled);
    }

    /** {@code folder} null: around where the files were. */
    private static void search(List<Missing> missing, cMk list, File folder, Done done) {
        busy = true;
        AtomicBoolean stop = new AtomicBoolean();
        Task task = task(missing.size() == 1 ? "Looking for " + missing.get(0).wanted.name() : "Looking for " + missing.size() + " missing files",
            () -> stop.set(true));
        List<List<Places.Place>> rounds = new ArrayList<>();
        if (folder == null) {
            List<Wanted> wanted = new ArrayList<>();
            for (Missing m : missing) wanted.add(m.wanted);
            rounds.addAll(Places.rounds(wanted, projectFolder(list.ie()), usedFolders(list.ie()), new File(System.getProperty("user.home"))));
        }
        Thread thread = new Thread(() -> {
            Map<Missing, Match> matches = new HashMap<>();
            try {
                matches.putAll(find(missing, rounds, folder, stop, task));
            } catch (Throwable t) {
                MissingFiles.fail("looking for missing files failed", t);
            }
            drf.EO().asyncExec(() -> {
                busy = false;
                int linked = 0;
                try {
                    if (task != null) task.finish();
                    for (Map.Entry<Missing, Match> e : matches.entrySet()) {
                        rMD file = e.getKey().file;
                        if (file.L_() || file.PJ3() != MkI.beI) continue; // gone, or found meanwhile
                        if (e.getValue().file() == null) {
                            SUSPECTS.put(file, e.getValue().suspects());
                            continue;
                        }
                        SUSPECTS.remove(file);
                        link(file, e.getValue().file());
                        linked++;
                    }
                } catch (Throwable t) {
                    MissingFiles.fail("linking the found files failed", t);
                }
                int count = linked;
                Runnable report = () -> {
                    try {
                        done.run(count, stop.get());
                    } catch (Throwable t) {
                        MissingFiles.fail("reporting the search failed", t);
                    }
                };
                // Bitwig marks a file as found a moment later, once it has looked at it
                if (count > 0) drf.EO().beI(report, 500L);
                else report.run();
            });
        }, MissingFiles.ID + "-search");
        thread.setDaemon(true);
        thread.start();
    }

    /** Not on the UI thread. */
    private static Map<Missing, Match> find(List<Missing> missing, List<List<Places.Place>> rounds, File folder, AtomicBoolean stop, Task task) {
        long began = System.nanoTime();
        List<Wanted> wanted = new ArrayList<>();
        for (Missing m : missing) wanted.add(m.wanted);
        Places.Found found = new Places.Found(wanted);
        Reading reading = new Reading();
        java.util.function.BooleanSupplier enough = () -> stop.get() || (folder == null && System.nanoTime() - began > EVERYWHERE * 1_000_000);
        long[] last = {0};
        Consumer<File> at = dir -> {
            long now = System.nanoTime();
            if (task == null || now - last[0] < 200_000_000L) return;
            last[0] = now;
            task.status(dir.getName());
        };
        Map<Missing, Match> out = new HashMap<>();
        if (folder != null) {
            Places.lookInAll(folder, found, enough, at);
            choose(missing, found, true, true, reading, out);
        } else {
            for (List<Places.Place> places : rounds) {
                if (enough.getAsBoolean()) break;
                Places.look(places, found, enough, at);
                choose(missing, found, false, false, reading, out);
                int certain = 0;
                for (Match m : out.values()) if (m.file() != null && m.how().certain()) certain++;
                if (certain == missing.size()) break;
            }
            choose(missing, found, false, true, reading, out);
        }
        return out;
    }

    private static void choose(List<Missing> missing, Places.Found found, boolean nameIsEnough, boolean last, Reading reading, Map<Missing, Match> out) {
        for (Missing m : missing) {
            Match before = out.get(m);
            if (before != null && before.file() != null && (last || before.how().certain())) continue;
            out.put(m, Matcher.choose(m.wanted, found.forFile(m.wanted), last ? found.near() : List.of(), nameIsEnough, reading));
        }
    }

    private static Task task(String title, Runnable cancel) {
        try {
            Task task = Notifications.task(title, cancel);
            if (task != null) task.progressUnknown();
            return task;
        } catch (RuntimeException | LinkageError failure) {
            return null;
        }
    }

    // ---------------------------------------------------------------- what the project knows

    private static List<Missing> missing(List<?> files) {
        List<Missing> out = new ArrayList<>();
        for (Object o : files) {
            if (o instanceof rMD f && !f.L_() && f.PJ3() == MkI.beI) out.add(new Missing(f, wanted(f)));
        }
        return out;
    }

    private static List<Missing> still(List<Missing> files) {
        List<Missing> out = new ArrayList<>();
        for (Missing m : files) if (!m.file.L_() && m.file.PJ3() == MkI.beI) out.add(m);
        return out;
    }

    private static Wanted wanted(rMD f) {
        String path = LastPath.path(f);
        String name = f.sCA();
        if (name == null || name.isEmpty()) name = path.substring(path.lastIndexOf('/') + 1);
        long size = f instanceof Qgw q ? q.qJX() : 0;
        byte[] sum = sum(f, name, size);
        return new Wanted(name, size, sum == null ? null : sum.clone(), path, audio(f));
    }

    /** A file's checksum is empty while Bitwig computes it, and again after Undo: the last one known is used then. */
    private static byte[] sum(rMD f, String name, long size) {
        if (size <= 0) return null;
        byte[] sum = f instanceof Qgw q && q.XnJ() != null ? q.XnJ().byf() : null;
        if (sum == null) return SUMS.get(name + "|" + size);
        SUMS.put(name + "|" + size, sum);
        return sum;
    }

    private static final Map<String, byte[]> SUMS = new HashMap<>();

    /** Remembers the checksums of the project's files. UI thread. */
    static void remember(cMk list) {
        for (Object o : list.ie().ocs().beI()) if (o instanceof Qgw f && !f.L_() && f.sCA() != null) sum(f, f.sCA(), f.qJX());
    }

    /** Where the project's other files are, the most used first. */
    private static List<File> usedFolders(bMt project) {
        Map<File, Integer> uses = new HashMap<>();
        for (Object o : project.ocs().beI()) {
            if (!(o instanceof rMD f) || f.L_() || f.PJ3() == MkI.beI || f.BBg() == null || f.BBg().getParentFile() == null) continue;
            uses.merge(f.BBg().getParentFile(), 1, Integer::sum);
        }
        List<File> out = new ArrayList<>(uses.keySet());
        out.sort((a, b) -> uses.get(b) - uses.get(a));
        return out.size() > 40 ? new ArrayList<>(out.subList(0, 40)) : out;
    }

    private static Audio audio(rMD f) {
        for (Object use : f.tWW()) {
            if (use instanceof fRJ a && a.Bqk() > 0) return new Audio(a.Bqk(), a.byf(), a.ymo());
        }
        return null;
    }

    private static File projectFolder(bMt project) {
        try {
            return project.PJ3() == null ? null : project.PJ3().beI();
        } catch (RuntimeException failure) {
            return null;
        }
    }

    /** Reads files with Bitwig's own readers, each once. */
    private static final class Reading implements Matcher.Reader {
        private final Map<File, byte[]> sums = new HashMap<>();
        private final Map<File, Audio> audio = new HashMap<>();

        @Override
        public byte[] sum(File f) {
            return sums.computeIfAbsent(f, k -> {
                try {
                    return Hvv.mEL().dYz().beI(k);
                } catch (Exception failure) {
                    return null;
                }
            });
        }

        @Override
        public Audio audio(File f) {
            return audio.computeIfAbsent(f, FindFiles::read);
        }
    }

    static Audio read(File f) {
        try {
            Object what = eKb.BBg().MgQ(new Lpf(f));
            return what instanceof YjF a ? new Audio(a.zzi(), a.ogS(), a.UIe()) : null;
        } catch (Exception failure) {
            return null;
        }
    }

    // ---------------------------------------------------------------- replacing one file

    static void allowOtherFormats(Jpp dialog, Kpw type) {
        List<Kpw> audio = new ArrayList<>();
        for (String ext : AUDIO) {
            Kpw t = Kpw.beI(ext);
            if (t != null && !audio.contains(t)) audio.add(t);
        }
        if (!audio.contains(type)) return;
        for (Kpw t : audio) if (t != type) dialog.beI(t);
    }

    /** Notes the audio now. What it returns runs after the replacement and says when the new file's audio is another length. */
    static Runnable beforeReplacing(rMD file, File with) {
        Audio before = audio(file);
        String name = file.sCA();
        if (before == null || Matcher.ext(name).equals(Matcher.ext(with.getName()))) return null; // Bitwig's own case
        return () -> {
            Thread thread = new Thread(() -> {
                Audio after = read(with);
                if (after == null) return;
                boolean lossy = Matcher.LOSSY.contains(Matcher.ext(name)) || Matcher.LOSSY.contains(Matcher.ext(with.getName()));
                if (Math.abs(before.seconds() - after.seconds()) > (lossy ? Matcher.SAME_LOSSY : Matcher.SAME)) {
                    String text = String.format(Locale.ROOT, "%s is %.2f s long, %s was %.2f s", with.getName(), after.seconds(), name, before.seconds());
                    MissingFiles.toast(text);
                }
            }, MissingFiles.ID + "-compare");
            thread.setDaemon(true);
            thread.start();
        };
    }
}
