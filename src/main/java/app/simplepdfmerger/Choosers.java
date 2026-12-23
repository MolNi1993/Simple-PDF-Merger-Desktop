package app.simplepdfmerger;

import com.formdev.flatlaf.util.SystemFileChooser;
import java.awt.Component;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

/** The file dialogs of the operating system. FlatLaf falls back to a Java dialog where there is none. */
final class Choosers {
    private Choosers() {}

    private static SystemFileChooser chooser(String title, Path start) {
        SystemFileChooser chooser = new SystemFileChooser();
        chooser.setDialogTitle(title);
        if (start != null && Files.isDirectory(start)) chooser.setCurrentDirectory(start.toFile());
        return chooser;
    }

    static Path folder(Component owner, String title, Path start) {
        SystemFileChooser chooser = chooser(title, start);
        chooser.setFileSelectionMode(SystemFileChooser.DIRECTORIES_ONLY);
        if (chooser.showOpenDialog(owner) != SystemFileChooser.APPROVE_OPTION) return null;
        File file = chooser.getSelectedFile();
        return file == null ? null : file.toPath().toAbsolutePath().normalize();
    }

    static List<Path> pdfs(Component owner, String title, Path start) {
        SystemFileChooser chooser = chooser(title, start);
        chooser.setMultiSelectionEnabled(true);
        chooser.setFileFilter(new SystemFileChooser.FileNameExtensionFilter("PDF", "pdf"));
        if (chooser.showOpenDialog(owner) != SystemFileChooser.APPROVE_OPTION) return List.of();
        return Arrays.stream(chooser.getSelectedFiles()).map(File::toPath).toList();
    }

    static Path saveText(Component owner, Texts texts, String name) {
        SystemFileChooser chooser = chooser(texts.get("log_export"), Dirs.downloads());
        chooser.setSelectedFile(Dirs.downloads().resolve(name).toFile());
        chooser.setFileFilter(new SystemFileChooser.FileNameExtensionFilter("TXT", "txt"));
        if (chooser.showSaveDialog(owner) != SystemFileChooser.APPROVE_OPTION) return null;
        File file = chooser.getSelectedFile();
        return file == null ? null : file.toPath();
    }
}
