package io.github.badwor7h.elevenlabs;

import bitwig.obf.drf; // Bitwig's application: EO() it, asyncExec its UI event loop
import bml.notifications.Message;
import bml.notifications.Notifications;
import bml.notifications.Severity;

/** Bitwig's UI thread and the mod's messages (Framework: Notifications). Safe from any thread. */
final class Ui {
    private Ui() { }

    static void later(Runnable action) {
        drf.EO().asyncExec(() -> {
            try {
                action.run();
            } catch (Throwable t) {
                VoiceChanger.log("UI task failed", t);
            }
        });
    }

    static void toast(String text) {
        VoiceChanger.log("toast: " + text);
        try {
            Notifications.toast(text);
        } catch (Throwable t) {
            VoiceChanger.log("toast failed", t);
        }
    }

    static void info(String title, String text) {
        VoiceChanger.log("message: " + title + ": " + text);
        try {
            // Line breaks: the framework turns them into spaces, so the lines are kept for
            // NotificationRows, which shows each on its own line
            if (text.indexOf('\n') >= 0) {
                java.util.List<String> lines = new java.util.ArrayList<>();
                for (String l : text.split("\n")) if (!l.isBlank()) lines.add(l.strip());
                text = String.join(" ", lines);
                NotificationRows.LINES.put(NotificationRows.norm(text), lines);
            }
            Notifications.message(Severity.INFORMATION, title, text).dismissAfterSeconds(20).post();
        } catch (Throwable t) {
            VoiceChanger.log("message failed", t);
        }
    }

    static void error(String title, String text) {
        VoiceChanger.log("error: " + title + ": " + text);
        try {
            Message.Builder m = Notifications.message(Severity.ERROR, title, text);
            m.post();
        } catch (Throwable t) {
            VoiceChanger.log("message failed", t);
        }
    }
}
