package app.simplepdfmerger;

import java.io.IOException;
import java.nio.file.FileVisitOption;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CancellationException;

/** The state of the app and the merge that runs in its own thread, independent of any window. */
final class App {
    final Dirs dirs;
    final Settings settings;
    final RunLog log;
    final Progress progress = new Progress();
    volatile Texts texts;
    volatile Msg message = new Msg("msg_welcome");
    volatile boolean scanning;
    /** Sorted input list. Replaced as a whole, never changed. */
    private volatile List<Entry> entries;
    private volatile Path inputFolder, outputFolder, result;
    private volatile boolean addedFiles, cancelled;
    private volatile Thread worker;

    App(Dirs dirs) {
        this.dirs = dirs;
        settings = new Settings(dirs.data);
        log = new RunLog(dirs.logs(), settings);
        texts = new Texts(settings.get("language", Texts.DEFAULT));
        inputFolder = settings.path("inputFolder");
        outputFolder = settings.path("outputFolder");
        Path last = settings.path("lastResult");
        result = last != null && Files.isRegularFile(last) ? last : null;
        addedFiles = settings.is("addedFiles", false);
        List<Entry> restored = new ArrayList<>();
        for (String file : settings.list("selection")) try {
            Path path = Path.of(file);
            if (Files.isRegularFile(path)) restored.add(Entry.of(path));
        } catch (RuntimeException ex) { log.error("RESTORE SELECTION", ex); }
        entries = restored.stream().sorted(Entry.ORDER).toList();
        if (entries.isEmpty()) { inputFolder = null; addedFiles = false; }
        if (settings.is("running", false)) {
            Path partial = settings.path("partialOutput");
            if (partial != null && partial.toString().endsWith(".part")) try { Files.deleteIfExists(partial); }
            catch (IOException ex) { log.error("REMOVE INCOMPLETE OUTPUT", ex); }
            message = new Msg("msg_interrupted");
            log.info("INTERRUPTED", "The previous run was stopped; input list restored");
            settings.putAll("running", null, "partialOutput", null);
        }
        Merger.deleteTree(dirs.temp); // working files contain nothing reusable
        log.info("SETTINGS", "language=" + texts.language.code() + "; bookmarks=" + bookmarks() + "; inputs=" + entries.size()
                + "; output=" + (outputFolder == null ? "Downloads" : outputFolder) + "; logMinutes=" + log.minutes() + "; manualLog=" + log.isManual());
    }

    List<Entry> entries() { return entries; }
    Path inputFolder() { return inputFolder; }
    Path outputFolder() { return outputFolder; }
    /** The last finished PDF, or null if there is none (any more). */
    Path result() { return result; }
    boolean addedFiles() { return addedFiles; }
    boolean isBusy() { return scanning || progress.snapshot().running(); }
    boolean isRunning() { return progress.snapshot().running(); }

    void setLanguage(String code) {
        texts = new Texts(code);
        settings.putAll("language", code, "languageChosen", true);
        log.info("SETTINGS", "Interface language=" + code);
    }

    boolean needsLanguageChoice() { return !settings.is("languageChosen", false); }

    boolean bookmarks() { return settings.is("bookmarks", true); }

    void setBookmarks(boolean on) {
        settings.put("bookmarks", on);
        log.info("BOOKMARKS", on ? "on" : "off (no outline in the output)");
    }

    /** null = Downloads. */
    void setOutputFolder(Path folder) {
        outputFolder = folder;
        settings.put("outputFolder", folder);
        message = new Msg(folder == null ? "msg_output_downloads" : "msg_output_saved");
        log.info("OUTPUT", folder == null ? "Downloads (default)" : folder.toString());
    }

    // ----- Input list -----

    void clear() {
        store(List.of(), null, false);
        progress.reset();
        message = new Msg("msg_cleared");
        log.info("RESET", "Input list cleared; output folder and settings kept");
    }

    /** Replaces the list with all PDFs of a folder, including its subfolders. */
    void openFolder(Path folder) {
        scan(() -> {
            List<Entry> found = new ArrayList<>();
            collect(folder, found);
            store(found, folder, false);
            message = new Msg("msg_folder_selected", entries.size());
            log.info("INPUT FOLDER", folder + "; PDFs=" + entries.size());
        });
    }

    /** Adds PDFs and the PDFs of folders to the list. Files that are already in it are left out. */
    void add(List<Path> paths) {
        if (paths.isEmpty() || isBusy()) return;
        if (paths.size() == 1 && entries.isEmpty() && Files.isDirectory(paths.getFirst())) { openFolder(paths.getFirst()); return; }
        scan(() -> {
            List<Entry> found = new ArrayList<>(entries);
            int before = found.size();
            for (Path path : paths) {
                if (Files.isDirectory(path)) collect(path, found);
                else if (Entry.isPdf(path) && Files.isRegularFile(path)) found.add(Entry.of(path));
            }
            store(found, inputFolder, addedFiles || found.size() > before);
            message = new Msg("msg_files_selected", entries.size());
            log.info("FILE SELECTION", paths.size() + " chosen; list=" + entries.size());
        });
    }

    private interface Scan { void run() throws IOException; }

    private synchronized void scan(Scan task) {
        if (isBusy()) return;
        scanning = true;
        message = new Msg("msg_scanning");
        Thread thread = new Thread(() -> {
            try { task.run(); progress.reset(); }
            catch (Exception ex) { fail("SCAN", ex); }
            finally { scanning = false; }
        }, "PDF-Scan");
        thread.setDaemon(true);
        thread.start();
    }

    private void collect(Path folder, List<Entry> out) throws IOException {
        if (!Files.isReadable(folder)) throw new UserException("err_folder_unreadable");
        Files.walkFileTree(folder, EnumSet.of(FileVisitOption.FOLLOW_LINKS), Integer.MAX_VALUE, new SimpleFileVisitor<>() {
            @Override public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) {
                if (attributes.isRegularFile() && Entry.isPdf(file)) out.add(Entry.of(file));
                return FileVisitResult.CONTINUE;
            }
            @Override public FileVisitResult visitFileFailed(Path file, IOException ex) { return skip(file, ex); }
            @Override public FileVisitResult postVisitDirectory(Path file, IOException ex) { return ex == null ? FileVisitResult.CONTINUE : skip(file, ex); }
            private FileVisitResult skip(Path file, IOException ex) {
                log.info("SKIPPED", file + ": " + ex); // for example a protected system folder or a circular link
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private void store(List<Entry> list, Path folder, boolean files) {
        Map<Path, Entry> unique = new LinkedHashMap<>();
        for (Entry e : list) unique.putIfAbsent(e.path(), e);
        entries = unique.values().stream().sorted(Entry.ORDER).toList();
        inputFolder = folder;
        addedFiles = files;
        settings.putAll("inputFolder", folder, "addedFiles", files);
        settings.putList("selection", entries.stream().map(e -> e.path().toString()).toList());
    }

    // ----- Merge -----

    synchronized void startMerge() {
        if (isBusy() || entries.isEmpty()) return;
        log.beginMerge();
        cancelled = false;
        progress.begin();
        message = new Msg("msg_started");
        Path target = outputFolder == null ? Dirs.downloads() : outputFolder;
        Merger.Job job = new Merger.Job(entries, target, bookmarks(), texts, dirs.temp);
        settings.put("running", true);
        log.info("START", job.inputs().size() + " PDF(s); output=" + target + "; bookmarks=" + job.bookmarks());
        worker = new Thread(() -> work(job), "PDF-Merge");
        worker.start();
    }

    private void work(Merger.Job job) {
        try (KeepAwake awake = new KeepAwake(log)) {
            Merger.Result done = new Merger(job, () -> cancelled, new Merger.Listener() {
                @Override public void progress(double fraction, Msg phase) { progress.update(fraction, phase); }
                @Override public void log(String tag, String text) { log.info(tag, text); }
                @Override public void partialOutput(Path file) { settings.put("partialOutput", file); }
            }).run();
            result = done.file();
            settings.put("lastResult", done.file());
            String name = done.file().getFileName().toString();
            message = new Msg("msg_done", name, done.documents(), done.pages());
            progress.finish(true, new Msg("phase_done", name));
            log.info("DONE", done.file() + "; PDFs=" + done.documents() + "; pages=" + done.pages()
                    + "; duration=" + Texts.ENGLISH.duration(progress.snapshot().elapsed()));
        } catch (Throwable ex) {
            if (cancelled || ex instanceof CancellationException) {
                message = new Msg("msg_cancelled");
                progress.finish(false, message);
                log.info("CANCELLED", "Merge cancelled; input list kept");
            } else fail("MERGE", ex);
        } finally {
            settings.putAll("running", null, "partialOutput", null);
            log.endMerge();
        }
    }

    void fail(String tag, Throwable error) {
        log.error(tag, error);
        message = new Msg("msg_error", UserException.explain(error));
        if (isRunning()) progress.finish(false, message);
    }

    void cancel() {
        Thread thread = worker;
        if (thread == null || !isRunning()) return;
        log.info("CANCEL", "Requested by the user");
        cancelled = true;
        thread.interrupt();
    }

    /** Waits until a cancelled merge has removed its files. */
    void awaitWorker(long millis) {
        Thread thread = worker;
        if (thread != null) try { thread.join(millis); } catch (InterruptedException ex) { Thread.currentThread().interrupt(); }
    }
}
