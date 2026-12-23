package app.simplepdfmerger;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Makes sure that only one copy of the app works with the settings. A second start leaves its files as a small
 * request file; the running copy picks it up and comes to the front. No network port is involved.
 */
final class SingleInstance {
    private final Path requests;
    private final FileLock lock;

    SingleInstance(Path folder) {
        requests = folder.resolve("requests");
        FileLock held = null;
        boolean usable = true;
        try {
            Files.createDirectories(requests);
            // The channel stays open for the whole life of the process; closing it would release the lock.
            FileChannel channel = FileChannel.open(folder.resolve("instance.lock"), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
            held = channel.tryLock();
        } catch (IOException | OverlappingFileLockException ex) { usable = false; ex.printStackTrace(); }
        lock = held;
        first = held != null || !usable; // without locks (some network drives) every start counts as the first
        if (held != null) poll();
    }

    private final boolean first;

    boolean isFirst() { return first; }

    /** Called by a second start. */
    void send(List<String> files) throws IOException {
        Path file = requests.resolve(System.nanoTime() + ".tmp");
        Files.write(file, files);
        Files.move(file, requests.resolve(System.nanoTime() + ".request"));
    }

    /** The files of all second starts since the last call, or null if there was none. */
    List<String> poll() {
        if (lock == null) return null;
        List<String> result = null;
        try (var all = Files.newDirectoryStream(requests, "*.request")) {
            for (Path file : all) {
                if (result == null) result = new ArrayList<>();
                result.addAll(Files.readAllLines(file));
                Files.delete(file);
            }
        } catch (IOException ex) { return result; }
        return result;
    }
}
