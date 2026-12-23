package app.simplepdfmerger;

import java.io.BufferedOutputStream;
import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.channels.ClosedByInterruptException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CancellationException;
import java.util.function.BooleanSupplier;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.io.MemoryUsageSetting;
import org.apache.pdfbox.multipdf.PDFMergerUtility;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDDocumentCatalog;
import org.apache.pdfbox.pdmodel.PageMode;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.apache.pdfbox.pdmodel.interactive.documentnavigation.destination.PDPageFitDestination;
import org.apache.pdfbox.pdmodel.interactive.documentnavigation.outline.PDDocumentOutline;
import org.apache.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem;

/** The PDF processing. Knows nothing about windows or settings; everything it needs is passed in. */
final class Merger {
    /** Share of the progress bar for reading and merging; the rest is saving. */
    private static final double MERGE_SHARE = .70;
    /** Up to this size the working data of a document stays in memory, beyond that it goes to a temporary file. */
    private static final long MEMORY_PER_DOCUMENT = 64L * 1024 * 1024;

    interface Listener {
        void progress(double fraction, Msg phase);
        void log(String tag, String message);
        /** The unfinished output file, or null once it is complete or removed. */
        void partialOutput(Path file);
    }

    record Job(List<Entry> inputs, Path outputFolder, boolean bookmarks, Texts texts, Path tempFolder) {}

    record Result(Path file, int documents, int pages) {}

    private final Job job;
    private final BooleanSupplier cancelled;
    private final Listener listener;

    Merger(Job job, BooleanSupplier cancelled, Listener listener) {
        this.job = job; this.cancelled = cancelled; this.listener = listener;
    }

    private void check() { if (cancelled.getAsBoolean() || Thread.currentThread().isInterrupted()) throw new CancellationException(); }

    private void update(double fraction, Msg phase) { check(); listener.progress(fraction, phase); }

    Result run() throws IOException {
        List<Entry> inputs = job.inputs().stream().sorted(Entry.ORDER).toList();
        int n = inputs.size();
        if (n == 0) throw new UserException("err_no_inputs");
        // Checked first: a missing output folder should not show up only after a long run.
        if (!Files.isDirectory(job.outputFolder()) || !Files.isWritable(job.outputFolder())) throw new UserException("err_output_not_writable");
        Path work;
        try {
            Files.createDirectories(job.tempFolder());
            work = Files.createTempDirectory(job.tempFolder(), "merge_job_");
        } catch (IOException ex) { throw new UserException(ex, "err_tempdir"); }
        try { return merge(inputs, work); }
        catch (ClosedByInterruptException ex) { throw new CancellationException(); }
        finally { deleteTree(work); }
    }

    private Result merge(List<Entry> inputs, Path work) throws IOException {
        int n = inputs.size();
        MemoryUsageSetting memory = MemoryUsageSetting.setupMixed(MEMORY_PER_DOCUMENT).setTempDir(work.toFile());
        // Files of unknown size count as average ones.
        long known = 0; int knownCount = 0;
        for (Entry e : inputs) if (e.size() > 0) { known += e.size(); knownCount++; }
        double average = knownCount == 0 ? 1 : Math.max(1, known / (double) knownCount), total = 0, completed = 0;
        for (Entry e : inputs) total += e.size() > 0 ? e.size() : average;

        int[] starts = new int[n];
        int expectedPages = 0;
        try (PDDocument document = new PDDocument(memory.streamCache)) {
            PDFMergerUtility merger = new PDFMergerUtility();
            for (int i = 0; i < n; i++) {
                Entry e = inputs.get(i);
                double weight = e.size() > 0 ? e.size() : average;
                update(MERGE_SHARE * completed / total, new Msg("phase_read", i + 1, n, e.name()));
                listener.log("READ", (i + 1) + ". " + e.path() + "; bytes=" + e.size());
                try (PDDocument source = load(e, memory)) {
                    int pages = source.getNumberOfPages();
                    if (pages == 0) throw new UserException("err_no_pages", e.name());
                    update(MERGE_SHARE * (completed + .3 * weight) / total, new Msg("phase_merge", i + 1, n, e.name()));
                    starts[i] = document.getNumberOfPages();
                    expectedPages += pages;
                    merger.appendDocument(document, source);
                    listener.log("IMPORT", e.name() + "; pages=" + pages + "; firstPage=" + (starts[i] + 1));
                } catch (UserException | ClosedByInterruptException ex) { throw ex; }
                catch (IOException | RuntimeException ex) {
                    check(); // an interrupted read also ends up here
                    throw new UserException(ex, "err_unreadable", e.name());
                }
                completed += weight;
                update(MERGE_SHARE * completed / total, new Msg("phase_merge", i + 1, n, e.name()));
            }
            if (document.getNumberOfPages() != expectedPages) throw new UserException("err_page_count");
            outline(document, inputs, starts);
            Path file = save(document, total, expectedPages);
            return new Result(file, n, expectedPages);
        }
    }

    private static PDDocument load(Entry e, MemoryUsageSetting memory) throws IOException {
        try { return Loader.loadPDF(e.path().toFile(), memory.streamCache); }
        catch (InvalidPasswordException ex) { throw new UserException(ex, "err_password", e.name()); }
    }

    /** Replaces imported outlines with one bookmark per file, or removes them entirely. */
    private void outline(PDDocument document, List<Entry> inputs, int[] starts) {
        PDDocumentCatalog catalog = document.getDocumentCatalog();
        catalog.setDocumentOutline(null);
        catalog.setPageMode(PageMode.USE_NONE);
        if (!job.bookmarks()) return;
        PDDocumentOutline root = new PDDocumentOutline();
        for (int i = 0; i < inputs.size(); i++) {
            String title = bookmarkName(inputs.get(i).name());
            PDPageFitDestination destination = new PDPageFitDestination();
            destination.setPage(document.getPage(starts[i]));
            PDOutlineItem item = new PDOutlineItem();
            item.setTitle(title.isEmpty() ? job.texts().get("bookmark_fallback", i + 1) : title);
            item.setDestination(destination);
            root.addLast(item);
        }
        root.openNode();
        catalog.setDocumentOutline(root);
        catalog.setPageMode(PageMode.USE_OUTLINES);
    }

    /** Writes to a ".part" file next to the target and renames it at the end, so an incomplete PDF never looks finished. */
    private Path save(PDDocument document, double expectedBytes, int pages) throws IOException {
        update(MERGE_SHARE, new Msg("phase_save"));
        listener.log("SAVE", "pages=" + pages + "; bookmarks=" + job.bookmarks());
        String name = job.texts().get("output_prefix") + "_" + new SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.ROOT).format(new Date()) + ".pdf";
        Path file = job.outputFolder().resolve(name), part = job.outputFolder().resolve(name + ".part");
        Msg phase = new Msg("phase_write_file", name);
        boolean complete = false;
        listener.partialOutput(part);
        try {
            OutputStream raw;
            try { raw = Files.newOutputStream(part, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE); }
            catch (IOException ex) { throw new UserException(ex, "err_output_not_writable"); }
            try (OutputStream out = new Counter(new BufferedOutputStream(raw, 1 << 16)) {
                @Override void written(long bytes) { update(MERGE_SHARE + (1 - MERGE_SHARE) * Math.min(1, bytes / expectedBytes), phase); }
            }) { document.save(out); }
            check();
            try { Files.move(part, file, StandardCopyOption.ATOMIC_MOVE); }
            catch (AtomicMoveNotSupportedException ex) { Files.move(part, file); }
            complete = true;
            return file;
        } finally {
            if (!complete) {
                Thread.interrupted(); // the file must be removed even after a cancellation
                try { Files.deleteIfExists(part); }
                catch (IOException ex) { listener.log("REMOVE INCOMPLETE OUTPUT", ex.toString()); }
            }
            listener.partialOutput(null);
        }
    }

    private abstract static class Counter extends FilterOutputStream {
        private static final long STEP = 256 * 1024;
        private long bytes, reported;
        Counter(OutputStream out) { super(out); }
        abstract void written(long bytes);
        private void add(int count) { bytes += count; if (bytes - reported >= STEP) { reported = bytes; written(bytes); } }
        @Override public void write(int b) throws IOException { out.write(b); add(1); }
        @Override public void write(byte[] data, int offset, int length) throws IOException { out.write(data, offset, length); add(length); }
    }

    /** Bookmark title from a file name: letters, their combining marks and digits are kept, every other character becomes a space. */
    static String bookmarkName(String filename) {
        return filename.replaceAll("(?i)(?:\\.mht)?\\.pdf$", "").replaceAll("[^\\p{L}\\p{M}\\p{N}]+", " ").trim();
    }

    static void deleteTree(Path folder) {
        if (!Files.exists(folder)) return;
        List<Path> all = new ArrayList<>();
        try (var files = Files.walk(folder)) { files.forEach(all::add); } catch (IOException | RuntimeException ignored) { return; }
        for (Path file : all.reversed()) try { Files.deleteIfExists(file); } catch (IOException ignored) { /* removed at the next start */ }
    }
}
