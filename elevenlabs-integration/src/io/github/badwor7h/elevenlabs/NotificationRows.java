package io.github.badwor7h.elevenlabs;

import bml.notifications.MessageRow;
import bml.notifications.Part;
import bml.notifications.RowProvider;
import bml.notifications.Rows;
import bml.notifications.TextLook;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * One line per piece of information in this mod's messages. The notifications framework turns line
 * breaks in a message's text into spaces, so a message posted through {@link Ui#lines} is posted as one
 * text and kept here as its lines; this message-row styler then shows those lines as separate wrapping
 * texts in place of the body. Every other message row is left exactly as Bitwig built it.
 *
 * <p>Registered in mod.json ({@code notification-rows}, {@code notification-rows.properties}). The
 * framework uses one message-row styler: if another mod also declares one, the one whose mod ID sorts
 * last wins (the framework logs which).
 */
public final class NotificationRows implements RowProvider {
    /** The body text as posted (lines joined with spaces) → its lines. */
    static final Map<String, List<String>> LINES = new ConcurrentHashMap<>();

    @Override
    public void declare(Rows rows) {
        rows.messageRows(NotificationRows::style);
        VoiceChanger.log("message rows: line breaks for this mod's messages");
    }

    private static void style(MessageRow row) {
        List<String> lines = LINES.get(norm(row.bodyText()));
        Part body = row.body();
        if (lines == null || body == null) return;
        Part column = row.column();
        int at = column.parts().indexOf(body);
        if (at < 0) return;
        for (int i = 0; i < lines.size(); i++) column.add(at + 1 + i, row.newText(lines.get(i), TextLook.SECONDARY));
        body.remove();
    }

    static String norm(String s) {
        return s == null ? "" : s.strip().replaceAll("\\s+", " ");
    }
}
