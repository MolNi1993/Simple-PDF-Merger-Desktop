package app.simplepdfmerger;

import java.awt.Desktop;
import java.io.IOException;
import java.nio.file.Path;

/** Opens files and folders with the programs of the desktop. */
final class Shell {
    private Shell() {}

    static void open(Path file) throws IOException {
        if (!Dirs.WINDOWS && start("xdg-open", file.toString())) return;
        Desktop.getDesktop().open(file.toFile());
    }

    /** Opens the folder of a file, with the file selected where the file manager supports it. */
    static void showInFolder(Path file) throws IOException {
        if (Dirs.WINDOWS) { new ProcessBuilder("explorer.exe", "/select,", file.toString()).start(); return; }
        Process call = null;
        try {
            call = quiet("dbus-send", "--session", "--print-reply", "--reply-timeout=3000", "--dest=org.freedesktop.FileManager1",
                    "/org/freedesktop/FileManager1", "org.freedesktop.FileManager1.ShowItems", "array:string:" + file.toUri().toASCIIString().replace(",", "%2C"), "string:").start();
            if (call.waitFor() == 0) return;
        } catch (IOException ignored) { /* no D-Bus tools: open the folder only */ }
        catch (InterruptedException ex) { call.destroy(); Thread.currentThread().interrupt(); }
        open(file.getParent());
    }

    static boolean start(String... command) {
        try { quiet(command).start(); return true; } catch (IOException ex) { return false; }
    }

    private static ProcessBuilder quiet(String... command) {
        return new ProcessBuilder(command).redirectOutput(ProcessBuilder.Redirect.DISCARD).redirectError(ProcessBuilder.Redirect.DISCARD);
    }
}
