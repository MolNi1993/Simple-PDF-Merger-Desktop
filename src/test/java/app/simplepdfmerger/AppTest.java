package app.simplepdfmerger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AppTest {
    @TempDir Path folder;

    /** Uses the folder of the portable edition, so the tests never touch the settings of the user. */
    @BeforeEach void portable() throws IOException {
        Files.createDirectory(folder.resolve("data"));
        System.setProperty("app.dir", folder.toString());
    }

    @AfterEach void reset() { System.clearProperty("app.dir"); }

    private App app() {
        App app = new App(Dirs.find());
        assertEquals(folder.resolve("data"), app.dirs.data);
        return app;
    }

    private static void waitFor(App app) throws InterruptedException {
        for (int i = 0; i < 500 && app.isBusy(); i++) Thread.sleep(10);
        assertFalse(app.isBusy());
    }

    private Path file(String name) throws IOException {
        Path file = folder.resolve(name);
        Files.createDirectories(file.getParent());
        return Files.writeString(file, "x");
    }

    private static List<String> names(App app) { return app.entries().stream().map(Entry::name).toList(); }

    @Test void inputListKeepsOrderSkipsDuplicatesAndSurvivesARestart() throws Exception {
        Path b = file("pdfs/b.pdf"), extra = file("Äußere Datei.PDF");
        file("pdfs/sub/deeper/A.pdf"); file("pdfs/notes.txt");
        App app = app();
        app.openFolder(folder.resolve("pdfs"));
        waitFor(app);
        assertEquals(List.of("A.pdf", "b.pdf"), names(app));
        app.add(List.of(b, extra, folder.resolve("pdfs/notes.txt")));
        waitFor(app);
        assertEquals(List.of("A.pdf", "b.pdf", "Äußere Datei.PDF"), names(app));
        assertTrue(app.addedFiles());

        App restarted = app();
        assertEquals(names(app), names(restarted));
        assertEquals(folder.resolve("pdfs"), restarted.inputFolder());
        restarted.setOutputFolder(folder);
        restarted.clear();
        assertTrue(app().entries().isEmpty());
        assertEquals(folder, app().outputFolder());
    }

    @Test void anInterruptedRunIsCleanedUp() throws Exception {
        Path part = file("merged_1.pdf.part"), stale = file("data/temp/merge_job_1/x.tmp");
        Settings settings = new Settings(folder.resolve("data"));
        settings.putAll("running", true, "partialOutput", part);
        App app = app();
        assertFalse(Files.exists(part));
        assertFalse(Files.exists(stale));
        assertEquals("msg_interrupted", app.message.key());
        assertEquals("msg_welcome", app().message.key());
    }

    @Test void loggingFollowsItsRules() throws Exception {
        Settings settings = new Settings(folder.resolve("data"));
        Path logs = folder.resolve("data/logs");
        RunLog log = new RunLog(logs, settings);
        assertTrue(log.isActive(), "first 24 hours");
        settings.put("firstStart", System.currentTimeMillis() - 25L * 60 * 60 * 1000);
        settings.put("logMinutesAfterStart", 1);
        log = new RunLog(logs, settings);
        assertTrue(log.isActive(), "first minute");
        log.info("TEST", "Grüße");
        assertTrue(Files.readString(log.current(), StandardCharsets.UTF_8).contains("TEST: Grüße"));
        log.setManual(true);
        assertEquals("Status: switched on manually", log.status(Texts.ENGLISH));
        assertEquals(1, log.deleteAll());
        assertNotNull(log.current());
        for (Texts.Language language : Texts.LANGUAGES) assertFalse(log.status(new Texts(language.code())).isEmpty());
    }

    @Test void secondStartHandsItsFilesToTheFirst() throws IOException {
        SingleInstance first = new SingleInstance(folder);
        assertTrue(first.isFirst());
        assertNull(first.poll());
        first.send(List.of("/tmp/ä b.pdf", "/tmp/c.pdf"));
        assertEquals(List.of("/tmp/ä b.pdf", "/tmp/c.pdf"), first.poll());
        assertNull(first.poll());
        first.send(List.of());
        assertEquals(List.of(), first.poll());
    }

    /** Every text used in the code exists in every language, and no text is left over. */
    @Test void textsAreComplete() throws IOException {
        Set<String> used = new HashSet<>();
        Path sources = Path.of("src/main/java/app/simplepdfmerger");
        StringBuilder code = new StringBuilder();
        try (var files = Files.list(sources)) { for (Path file : files.toList()) code.append(Files.readString(file)); }
        Set<String> known = keys("en");
        var literal = Pattern.compile("\"([a-z][a-z_]+)\"").matcher(code);
        while (literal.find()) if (known.contains(literal.group(1))) used.add(literal.group(1));
        Set<String> unused = new HashSet<>(known);
        unused.removeAll(used);
        assertEquals(Set.of(), unused);
        for (Texts.Language language : Texts.LANGUAGES) assertEquals(known, keys(language.code()), language.code());
    }

    private static Set<String> keys(String language) throws IOException {
        Properties texts = new Properties();
        try (var in = Files.newBufferedReader(Path.of("src/main/resources/app/simplepdfmerger/strings/" + language + ".properties"))) { texts.load(in); }
        return texts.stringPropertyNames();
    }
}
