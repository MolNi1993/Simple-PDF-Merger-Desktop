package app.simplepdfmerger;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Where the app keeps its files. */
final class Dirs {
    static final boolean WINDOWS = System.getProperty("os.name", "").startsWith("Windows");

    /** Settings and logs. */
    final Path data;
    /** Working files of a running merge. */
    final Path temp;

    private Dirs(Path data, Path temp) { this.data = data; this.temp = temp; }

    Path logs() { return data.resolve("logs"); }

    /**
     * A folder "data" next to the program (portable edition) wins over the usual places:
     * Windows: %APPDATA%\Simple-PDF-Merger and %LOCALAPPDATA%\Simple-PDF-Merger\temp,
     * Linux: ~/.config/simple-pdf-merger and ~/.cache/simple-pdf-merger.
     */
    static Dirs find() {
        String program = System.getProperty("app.dir", System.getenv("SIMPLE_PDF_MERGER_DIR")); // set by the Windows launcher
        if (program != null) {
            Path portable = Path.of(program, "data");
            if (Files.isDirectory(portable) && Files.isWritable(portable)) return new Dirs(portable, portable.resolve("temp"));
        }
        Path home = Path.of(System.getProperty("user.home"));
        if (WINDOWS) return new Dirs(env("APPDATA", home.resolve("AppData/Roaming")).resolve("Simple-PDF-Merger"),
                env("LOCALAPPDATA", home.resolve("AppData/Local")).resolve("Simple-PDF-Merger").resolve("temp"));
        return new Dirs(env("XDG_CONFIG_HOME", home.resolve(".config")).resolve("simple-pdf-merger"),
                env("XDG_CACHE_HOME", home.resolve(".cache")).resolve("simple-pdf-merger"));
    }

    private static Path env(String name, Path fallback) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) return fallback;
        Path path = Path.of(value);
        return path.isAbsolute() ? path : fallback;
    }

    /** The user's Downloads folder, also if it was moved or has a translated name. */
    static Path downloads() {
        Path home = Path.of(System.getProperty("user.home")), found = null;
        try { found = WINDOWS ? Windows.downloads() : linuxDownloads(home); }
        catch (Throwable ignored) { /* the default below is used */ }
        if (found != null && Files.isDirectory(found)) return found;
        Path fallback = home.resolve("Downloads");
        try { Files.createDirectories(fallback); } catch (IOException ignored) { /* reported when the output is written */ }
        return fallback;
    }

    private static Path linuxDownloads(Path home) throws IOException {
        Path file = env("XDG_CONFIG_HOME", home.resolve(".config")).resolve("user-dirs.dirs");
        if (!Files.isRegularFile(file)) return null;
        Matcher m = Pattern.compile("(?m)^\\s*XDG_DOWNLOAD_DIR=\"(.*)\"").matcher(Files.readString(file, StandardCharsets.UTF_8));
        return m.find() ? Path.of(m.group(1).replace("$HOME", home.toString())) : null;
    }
}
