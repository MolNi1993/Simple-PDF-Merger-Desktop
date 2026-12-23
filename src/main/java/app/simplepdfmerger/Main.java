package app.simplepdfmerger;

import java.awt.EventQueue;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;

/** Entry point. Files and folders given on the command line are added to the input list. */
public final class Main {
    static final String NAME = "Simple PDF Merger", VERSION = version();
    /** Holds the lock of this process as long as it lives. */
    private static SingleInstance instance;

    private Main() {}

    private static String version() {
        Properties build = new Properties();
        try (var in = Main.class.getResourceAsStream("build.properties")) { build.load(in); }
        catch (IOException ex) { throw new UncheckedIOException(ex); }
        return build.getProperty("version");
    }

    public static void main(String[] args) throws IOException {
        if (args.length == 1 && args[0].equals("--version")) { System.out.println(NAME + " " + VERSION); return; }
        List<String> files = Arrays.stream(args).filter(a -> !a.isBlank() && !a.startsWith("--")).map(a -> Path.of(a).toAbsolutePath().toString()).toList();
        Dirs dirs = Dirs.find();
        instance = new SingleInstance(dirs.data);
        if (!instance.isFirst()) { instance.send(files); return; }
        App app = new App(dirs);
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            app.log.error("UNCAUGHT / " + thread.getName(), error);
            error.printStackTrace();
        });
        EventQueue.invokeLater(() -> {
            Ui.install(app.texts);
            if (app.needsLanguageChoice()) {
                String code = LanguageDialog.choose(app.texts);
                if (code == null) System.exit(0);
                app.setLanguage(code);
                Ui.apply(app.texts);
            }
            MainWindow window = new MainWindow(app, instance);
            window.setVisible(true);
            app.log.info("UI", "Main window shown; language=" + app.texts.language.code());
            app.add(files.stream().map(Path::of).toList());
        });
    }
}
