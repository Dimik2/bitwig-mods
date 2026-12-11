package io.github.badwor7h.randomsample;

import bitwig.obf.CT;   // a library result
import bitwig.obf.EN;   // Bitwig's library
import bitwig.obf.Jy;   // a browser session: its source, locations, filters and search text
import bitwig.obf.LSF;  // a set of library sources
import bitwig.obf.PE;   // a file the query run is at
import bitwig.obf.Smh;  // a query run's visitor
import bitwig.obf.ZWh;  // anything the query run is at
import bitwig.obf.aH1;  // what a query run does next: CONTINUE, TERMINATE
import bitwig.obf.drf;  // Bitwig's UI
import bitwig.obf.jma;  // a library query
import bitwig.obf.oiy;  // a query run's context

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;

/**
 * The audio files the side browser shows right now: its own query (source, chosen locations or
 * folder, filters, search text) over its own sources, run again on the library's thread, as the
 * browser runs it, keeping only audio files. An empty search field means every audio file there.
 */
final class Library {
    private Library() { }

    static final int LIMIT = 100_000;

    /** Audio file types Bitwig loads as samples. */
    private static final Set<String> AUDIO = Set.of("wav", "wave", "aif", "aiff", "aifc", "flac", "mp3", "ogg", "oga", "opus", "wv", "m4a", "caf");

    static boolean audio(File f) {
        String n = f.getName();
        int dot = n.lastIndexOf('.');
        return dot > 0 && AUDIO.contains(n.substring(dot + 1).toLowerCase(Locale.ROOT));
    }

    /** The browser's audio results. Call on the UI thread; {@code done} runs on the UI thread. */
    static void samples(Jy session, Consumer<List<File>> done, Consumer<String> failed) {
        jma query;
        LSF sources;
        try {
            query = session.Fhl();    // the browser's whole query: filters, kind, search text
            sources = session.QDQ();  // where the browser looks: its source and chosen locations
        } catch (Throwable t) {
            RandomSample.log("reading the browser's query failed", t);
            failed.accept("can't read the browser's search");
            return;
        }
        String described = String.valueOf(query);
        EN.unz().beI(() -> { // on the library's thread
            long started = System.nanoTime();
            List<File> files = new ArrayList<>();
            int results = 0, sourceCount = -1;
            String problem = null;
            try {
                sourceCount = sources.beI().size();
                Collector collector = new Collector(LIMIT);
                sources.beI(query, collector);
                results = collector.found.size();
                for (CT result : collector.found) {
                    File f = result.dvk();
                    if (f != null && audio(f)) files.add(f);
                }
            } catch (Throwable t) {
                RandomSample.log("the library query failed", t);
                problem = String.valueOf(t.getMessage());
                files.clear();
            }
            RandomSample.log(String.format("browser query %s: %d sources, %d results, %d audio files, %d ms",
                described, sourceCount, results, files.size(), (System.nanoTime() - started) / 1_000_000));
            String p = problem;
            drf.EO().asyncExec(() -> {
                if (p != null) failed.accept(p);
                else done.accept(files);
            });
        });
    }

    /**
     * Collects the files a library query matches, up to a limit (after Framework: Browser's
     * collector): the run hands over each result it is at and says when it matches.
     */
    private static final class Collector implements Smh {
        final int limit;
        final List<CT> found = new ArrayList<>();
        PE current;

        Collector(int limit) {
            this.limit = limit;
        }

        @Override public void beI(oiy context) { }

        @Override
        public Smh beI(ZWh result) {
            if (!(result instanceof PE file)) {
                current = null;
                return null;
            }
            current = file;
            return this;
        }

        @Override public aH1 beI() { return aH1.beI; } // CONTINUE

        @Override
        public aH1 Gef() { // the result matches
            if (current != null && found.size() < limit) found.add(current.qJX());
            return found.size() >= limit ? aH1.Gef : aH1.beI; // TERMINATE at the limit
        }

        @Override public aH1 sCA() { return aH1.beI; }
        @Override public void MgQ() { }
        @Override public void BBg() { }
        @Override public void unz() { }
        @Override public void Anf() { }
    }
}
