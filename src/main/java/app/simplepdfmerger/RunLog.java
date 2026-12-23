package app.simplepdfmerger;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Local UTF-8 debug logs (English, for comparable bug reports). Nothing is uploaded, PDF contents are never logged.
 *
 * <p>Logging is active
 * <ul>
 * <li>during the first 24 hours after the first start,
 * <li>afterwards for the configured period after each app start (default: 1 minute; up to permanently),
 * <li>while manually switched on in the menu or the settings,
 * <li>until the end of a merge that started while logging was active.
 * </ul>
 * A new .txt file is started for every app start and for every merge (only while logging is active).
 */
final class RunLog {
    static final int PERMANENT = -1, MAX_FILES = 100;
    private static final long HOUR = 60L * 60 * 1000, INSTALL_WINDOW = 24 * HOUR, MAX_AGE = 30 * 24 * HOUR;
    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss-SSS", Locale.ROOT);
    private static final DateTimeFormatter LINE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS", Locale.ROOT);

    private final Path folder;
    private final Settings settings;
    private final long firstStart, sessionStart = System.currentTimeMillis();
    private boolean mergeHold;
    private Path current;

    RunLog(Path folder, Settings settings) {
        this.folder = folder;
        this.settings = settings;
        if (settings.number("firstStart", 0) <= 0) settings.put("firstStart", sessionStart);
        firstStart = settings.number("firstStart", sessionStart);
        try { Files.createDirectories(folder); } catch (IOException ex) { ex.printStackTrace(); }
        cleanup();
    }

    // ----- Rules -----

    private String reason() {
        long now = System.currentTimeMillis();
        if (isManual()) return "switched on manually";
        if (now >= firstStart && now < firstStart + INSTALL_WINDOW) return "first 24 hours after installation";
        int minutes = minutes();
        if (minutes == PERMANENT) return "permanently";
        if (now < sessionStart + minutes * 60_000L) return minutes + " min after app start";
        return mergeHold ? "merge started while logging was active" : null;
    }

    synchronized boolean isActive() { return reason() != null; }
    synchronized boolean isManual() { return settings.is("logManual", false); }

    synchronized int minutes() {
        int value = (int) settings.number("logMinutesAfterStart", 1);
        return value == PERMANENT || value > 0 ? value : 1;
    }

    synchronized void setMinutes(int value) {
        boolean before = isActive();
        settings.put("logMinutesAfterStart", value);
        if (before || isActive()) write("INFO", "SETTINGS", "Logging after app start: " + (value == PERMANENT ? "permanently" : value + " min"), null, true);
    }

    synchronized void setManual(boolean on) {
        if (on) { settings.put("logManual", true); info("LOGGING", "Manual logging switched on"); }
        else { info("LOGGING", "Manual logging switched off"); settings.put("logManual", null); }
    }

    /** Starts a separate file for a merge and keeps logging until {@link #endMerge()} if logging is active now. */
    synchronized void beginMerge() {
        if (!isActive()) return;
        current = null;
        mergeHold = true;
        info("SESSION", "Merge run");
    }

    synchronized void endMerge() { mergeHold = false; }

    // ----- Writing -----

    synchronized void info(String tag, String message) { write("INFO", tag, message, null, false); }

    synchronized void error(String tag, Throwable error) {
        write("ERROR", tag, UserException.explain(error).render(Texts.ENGLISH), error, false);
    }

    private void write(String level, String tag, String message, Throwable error, boolean force) {
        String why = reason();
        if (why == null && !force) return;
        if (current == null) {
            current = folder.resolve("Simple_PDF_Merger_" + FILE_TIME.format(LocalDateTime.now()) + ".txt");
            append(line("INFO", "LOG", Main.NAME + " " + Main.VERSION + "; " + System.getProperty("os.name") + " " + System.getProperty("os.version")
                    + " " + System.getProperty("os.arch") + "; Java " + System.getProperty("java.version")
                    + "; logging active: " + (why == null ? "settings change" : why)));
        }
        String text = line(level, tag, message);
        if (error != null) {
            StringWriter trace = new StringWriter();
            error.printStackTrace(new PrintWriter(trace, true));
            text += trace;
        }
        append(text);
    }

    private static String line(String level, String tag, String message) {
        return LINE_TIME.format(LocalDateTime.now()) + " [" + level + "] " + tag + ": " + message + System.lineSeparator();
    }

    private void append(String text) {
        try { Files.writeString(current, text, StandardOpenOption.CREATE, StandardOpenOption.APPEND); }
        catch (IOException ex) { ex.printStackTrace(); }
    }

    // ----- Files -----

    synchronized Path current() { return current != null && Files.isRegularFile(current) ? current : null; }

    /** All logs, newest first. The start time is part of the name, so the names sort by age. */
    synchronized List<Path> files() {
        try (var all = Files.list(folder)) {
            return all.filter(f -> f.toString().endsWith(".txt") && Files.isRegularFile(f))
                    .sorted(Comparator.comparing((Path f) -> f.getFileName().toString()).reversed()).toList();
        } catch (IOException ex) { return List.of(); }
    }

    /** Removes logs older than 30 days and keeps at most {@link #MAX_FILES} files. */
    private void cleanup() {
        List<Path> files = files();
        long limit = System.currentTimeMillis() - MAX_AGE;
        for (int i = 0; i < files.size(); i++) try {
            if (i >= MAX_FILES || Files.getLastModifiedTime(files.get(i)).toMillis() < limit) Files.delete(files.get(i));
        } catch (IOException ignored) { /* tried again at the next start */ }
    }

    synchronized int deleteAll() {
        int count = 0;
        for (Path file : files()) try { Files.delete(file); count++; } catch (IOException ex) { ex.printStackTrace(); }
        current = null;
        info("LOGGING", "All logs deleted by the user (" + count + ")");
        return count;
    }

    // ----- Status for the settings -----

    synchronized String status(Texts texts) {
        long now = System.currentTimeMillis();
        int minutes = minutes();
        if (isManual()) return texts.get("log_status_manual");
        if (minutes == PERMANENT) return texts.get("log_status_permanent");
        if (now >= firstStart && now < firstStart + INSTALL_WINDOW) return texts.get("log_status_install", when(firstStart + INSTALL_WINDOW, now, texts));
        long until = sessionStart + minutes * 60_000L;
        if (now < until) return texts.get("log_status_until", when(until, now, texts));
        return texts.get(mergeHold ? "log_status_merge" : "log_status_inactive");
    }

    private static String when(long time, long now, Texts texts) {
        DateTimeFormatter format = time - now < 12 * HOUR ? DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
                : DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT);
        // Many fonts have no glyph for the narrow space that some languages put before "PM".
        return format.withLocale(texts.locale()).format(Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault())).replace('\u202F', ' ');
    }
}
