package app.simplepdfmerger;

import java.io.IOException;
import java.io.Reader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Properties;
import java.util.stream.IntStream;

/** Persistent settings and the last input list, stored in one UTF-8 text file. Safe to use from every thread. */
final class Settings {
    private final Path file;
    private final Properties values = new Properties();

    Settings(Path folder) {
        file = folder.resolve("settings.properties");
        try { Files.createDirectories(folder); } catch (IOException ex) { ex.printStackTrace(); }
        if (Files.isRegularFile(file)) try (Reader in = Files.newBufferedReader(file, StandardCharsets.UTF_8)) { values.load(in); }
        catch (IOException | IllegalArgumentException ex) { ex.printStackTrace(); }
    }

    synchronized String get(String key) { return values.getProperty(key); }
    synchronized String get(String key, String fallback) { return values.getProperty(key, fallback); }
    synchronized boolean is(String key, boolean fallback) { String v = get(key); return v == null ? fallback : Boolean.parseBoolean(v); }

    synchronized long number(String key, long fallback) {
        try { return Long.parseLong(get(key, "")); } catch (NumberFormatException ex) { return fallback; }
    }

    synchronized Path path(String key) {
        String v = get(key);
        try { return v == null ? null : Path.of(v); } catch (RuntimeException ex) { return null; }
    }

    /** Stores one value; null removes it. */
    synchronized void put(String key, Object value) { set(key, value); save(); }

    /** Stores several values at once: key, value, key, value … */
    synchronized void putAll(Object... pairs) {
        for (int i = 0; i < pairs.length; i += 2) set((String) pairs[i], pairs[i + 1]);
        save();
    }

    private void set(String key, Object value) { if (value == null) values.remove(key); else values.setProperty(key, value.toString()); }

    synchronized List<String> list(String key) {
        return IntStream.range(0, (int) number(key + ".count", 0)).mapToObj(i -> get(key + "." + i)).filter(v -> v != null).toList();
    }

    synchronized void putList(String key, List<String> items) {
        values.keySet().removeIf(k -> k.toString().startsWith(key + "."));
        for (int i = 0; i < items.size(); i++) values.setProperty(key + "." + i, items.get(i));
        put(key + ".count", items.size());
    }

    private void save() {
        Path next = file.resolveSibling(file.getFileName() + ".new");
        try {
            StringWriter text = new StringWriter();
            values.store(text, "Simple PDF Merger");
            Files.writeString(next, text.toString(), StandardCharsets.UTF_8);
            Files.move(next, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) { ex.printStackTrace(); }
    }
}
