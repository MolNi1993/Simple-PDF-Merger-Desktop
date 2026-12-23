package app.simplepdfmerger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Locale;

/** One input PDF. {@code size} is -1 if it is unknown. */
record Entry(Path path, String name, long size) {
    /** Alphabetical by file name, ignoring case; files with the same name are ordered by their path. */
    static final Comparator<Entry> ORDER = Comparator.comparing((Entry e) -> e.name.toLowerCase(Locale.ROOT)).thenComparing(e -> e.path.toString());

    static Entry of(Path file) {
        Path path = file.toAbsolutePath().normalize();
        long size = -1;
        try { size = Files.size(path); } catch (IOException ignored) { /* reported when the file is read */ }
        return new Entry(path, path.getFileName().toString(), size);
    }

    static boolean isPdf(Path file) {
        Path name = file.getFileName();
        return name != null && name.toString().toLowerCase(Locale.ROOT).endsWith(".pdf");
    }
}
