package app.simplepdfmerger;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.EventQueue;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.RootPaneContainer;
import javax.swing.SwingUtilities;

/**
 * Draws the pictures in docs/screenshots with invented file names. All of them have the same size.
 * Needs a screen of at least 2100 x 1700 pixels, for example Xvfb. The drawing runs at twice the normal size, so the pictures are sharp.
 * Usage: java -Dflatlaf.uiScale=2 -cp target/classes:target/test-classes:target/lib/* app.simplepdfmerger.Screenshots docs/screenshots en de fr ru zh hi
 */
final class Screenshots {
    private static final int SCALE = 2, WIDTH = 980 * SCALE, HEIGHT = 770 * SCALE;
    private static final Map<String, List<String>> NAMES = Map.of(
            "en", List.of("Documents/Report", "01_Cover.pdf", "02_Introduction.pdf", "03_Chapter-1.pdf", "04_Chapter-2.pdf", "05_Chapter-3.pdf", "06_Sources.pdf", "07_Appendix.pdf"),
            "de", List.of("Dokumente/Bericht", "01_Deckblatt.pdf", "02_Einleitung.pdf", "03_Kapitel-1.pdf", "04_Kapitel-2.pdf", "05_Kapitel-3.pdf", "06_Quellen.pdf", "07_Anhang.pdf"),
            "fr", List.of("Documents/Rapport", "01_Couverture.pdf", "02_Introduction.pdf", "03_Chapitre-1.pdf", "04_Chapitre-2.pdf", "05_Chapitre-3.pdf", "06_Sources.pdf", "07_Annexe.pdf"),
            "ru", List.of("Документы/Отчёт", "01_Обложка.pdf", "02_Введение.pdf", "03_Глава-1.pdf", "04_Глава-2.pdf", "05_Глава-3.pdf", "06_Источники.pdf", "07_Приложение.pdf"),
            "zh", List.of("文档/报告", "01_封面.pdf", "02_引言.pdf", "03_第一章.pdf", "04_第二章.pdf", "05_第三章.pdf", "06_参考资料.pdf", "07_附录.pdf"),
            "hi", List.of("दस्तावेज़/रिपोर्ट", "01_आवरण.pdf", "02_परिचय.pdf", "03_अध्याय-1.pdf", "04_अध्याय-2.pdf", "05_अध्याय-3.pdf", "06_स्रोत.pdf", "07_परिशिष्ट.pdf"));

    private Screenshots() {}

    public static void main(String[] args) {
        try { run(args); } catch (Exception ex) { ex.printStackTrace(); System.exit(1); }
        System.exit(0);
    }

    private static void run(String[] args) throws Exception {
        Path target = Path.of(args[0]);
        for (int i = 1; i < args.length; i++) {
            Path program = Files.createTempDirectory("screenshots");
            Files.createDirectory(program.resolve("data"));
            System.setProperty("app.dir", program.toString());
            Files.createDirectories(target.resolve(args[i]));
            shoot(target.resolve(args[i]), args[i]);
            Merger.deleteTree(program);
        }
    }

    private static void shoot(Path target, String language) throws Exception {
        App app = new App(Dirs.find());
        List<String> names = NAMES.getOrDefault(language, NAMES.get("en"));
        Path folder = Path.of("/home/demo").resolve(names.getFirst());
        EventQueue.invokeAndWait(() -> Ui.install(app.texts));
        app.setLanguage(language);
        MainWindow[] window = new MainWindow[1];
        EventQueue.invokeAndWait(() -> Ui.apply(app.texts));

        // 1 Language selection
        JDialog[] dialog = new JDialog[1];
        EventQueue.invokeLater(() -> LanguageDialog.choose(app.texts));
        dialog[0] = await();
        save(target.resolve("1-language.png"), null, dialog[0]);

        // 2 Main window
        set(app, "entries", names.stream().skip(1).map(n -> new Entry(folder.resolve(n), n, 1000)).toList());
        set(app, "inputFolder", folder);
        app.message = new Msg("msg_folder_selected", names.size() - 1);
        EventQueue.invokeAndWait(() -> {
            window[0] = new MainWindow(app, new SingleInstance(app.dirs.data));
            window[0].setVisible(true);
            window[0].setSize(WIDTH + window[0].getInsets().left + window[0].getInsets().right, HEIGHT + window[0].getInsets().top + window[0].getInsets().bottom);
        });
        Thread.sleep(1200);
        save(target.resolve("2-main.png"), window[0], null);

        // 3 Progress
        app.progress.begin();
        set(app.progress, "started", (Long) get(app.progress, "started") - 74_000);
        app.message = new Msg("msg_started");
        app.progress.update(.62, new Msg("phase_merge", 5, 7, names.get(5)));
        Thread.sleep(600);
        save(target.resolve("3-progress.png"), window[0], null);

        // 4 Settings
        app.progress.reset();
        app.message = new Msg("msg_folder_selected", names.size() - 1);
        EventQueue.invokeLater(() -> new SettingsDialog(window[0], app, () -> {}).setVisible(true));
        dialog[0] = await();
        save(target.resolve("4-settings.png"), window[0], dialog[0]);
        EventQueue.invokeAndWait(window[0]::dispose);
    }

    private static JDialog await() throws InterruptedException {
        for (int i = 0; i < 200; i++) {
            Thread.sleep(50);
            for (Window w : Window.getWindows()) if (w instanceof JDialog d && d.isShowing()) { Thread.sleep(400); return d; }
        }
        throw new IllegalStateException("No dialog");
    }

    private static void save(Path file, JFrame window, JDialog dialog) throws Exception {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        EventQueue.invokeAndWait(() -> {
            Graphics2D g = image.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(new Color(0xDCE6EB));
            g.fillRect(0, 0, WIDTH, HEIGHT);
            if (window != null) window.getRootPane().paint(g);
            if (dialog != null) {
                if (window != null) { g.setColor(new Color(0x66172F43, true)); g.fillRect(0, 0, WIDTH, HEIGHT); }
                var pane = ((RootPaneContainer) dialog).getRootPane();
                int w = pane.getWidth(), h = pane.getHeight(), x = (WIDTH - w) / 2, y = (HEIGHT - h) / 2;
                Graphics2D part = (Graphics2D) g.create();
                part.translate(x, y);
                part.setColor(new Color(0x22000000, true));
                part.fillRoundRect(-6, 0, w + 12, h + 12, 24, 24);
                part.clipRect(0, 0, w, h);
                pane.paint(part);
                part.dispose();
                g.setColor(new Color(0x9FB0BB));
                g.setStroke(new BasicStroke(SCALE));
                g.drawRect(x - 1, y - 1, w + 1, h + 1);
                dialog.dispose();
            }
            g.dispose();
        });
        try { ImageIO.write(image, "png", file.toFile()); } catch (IOException ex) { throw new IllegalStateException(ex); }
        SwingUtilities.invokeAndWait(() -> {});
    }

    private static Object get(Object target, String field) throws ReflectiveOperationException {
        Field f = target.getClass().getDeclaredField(field);
        f.setAccessible(true);
        return f.get(target);
    }

    private static void set(Object target, String field, Object value) throws ReflectiveOperationException {
        Field f = target.getClass().getDeclaredField(field);
        f.setAccessible(true);
        f.set(target, value);
    }
}
