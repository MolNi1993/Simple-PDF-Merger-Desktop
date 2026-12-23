package app.simplepdfmerger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.function.BooleanSupplier;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.PageMode;
import org.apache.pdfbox.pdmodel.encryption.AccessPermission;
import org.apache.pdfbox.pdmodel.encryption.StandardProtectionPolicy;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.interactive.documentnavigation.outline.PDDocumentOutline;
import org.apache.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MergerTest {
    @TempDir Path folder;
    private Path in, out, temp;
    private final List<Double> fractions = new ArrayList<>();
    private Path partial;

    @BeforeEach void folders() throws IOException {
        in = Files.createDirectory(folder.resolve("in"));
        out = Files.createDirectory(folder.resolve("out"));
        temp = folder.resolve("temp");
    }

    private Entry pdf(String name, int pages) throws IOException { return pdf(name, pages, null); }

    /** A PDF whose pages say "name#page", with an outline of its own. {@code user} is an optional password for opening it. */
    private Entry pdf(String name, int pages, String user) throws IOException {
        Path file = in.resolve(name);
        Files.createDirectories(file.getParent());
        try (PDDocument document = new PDDocument()) {
            PDDocumentOutline outline = new PDDocumentOutline();
            for (int i = 1; i <= pages; i++) {
                PDPage page = new PDPage();
                document.addPage(page);
                try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                    content.beginText();
                    content.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                    content.newLineAtOffset(50, 700);
                    content.showText(file.getFileName().toString().replaceAll("[^ -~]", "?") + "#" + i);
                    content.endText();
                }
                PDOutlineItem item = new PDOutlineItem();
                item.setTitle("old " + i);
                item.setDestination(page);
                outline.addLast(item);
            }
            document.getDocumentCatalog().setDocumentOutline(outline);
            if (user != null) document.protect(new StandardProtectionPolicy("owner", user, new AccessPermission()));
            document.save(file.toFile());
        }
        return Entry.of(file);
    }

    private Merger.Result merge(boolean bookmarks, BooleanSupplier cancelled, Entry... inputs) throws IOException {
        return new Merger(new Merger.Job(List.of(inputs), out, bookmarks, new Texts("de"), temp), cancelled, new Merger.Listener() {
            @Override public void progress(double fraction, Msg phase) { fractions.add(fraction); phase.render(new Texts("de")); }
            @Override public void log(String tag, String message) {}
            @Override public void partialOutput(Path file) { partial = file; }
        }).run();
    }

    private void assertNothingLeft() throws IOException {
        try (var files = Files.list(out)) { assertEquals(List.of(), files.toList()); }
        try (var files = Files.list(temp)) { assertEquals(List.of(), files.toList()); }
        assertNull(partial);
    }

    @Test void mergesInAlphabeticalOrderWithOneBookmarkPerFile() throws IOException {
        Merger.Result result = merge(true, () -> false, pdf("b_Zweites-Dokument.pdf", 2), pdf("Anhang.PDF", 1), pdf("c.pdf", 3), pdf("---.pdf", 1));
        assertEquals(4, result.documents());
        assertEquals(7, result.pages());
        assertTrue(result.file().getFileName().toString().matches("zusammengefuegt_\\d{8}_\\d{6}_\\d{3}\\.pdf"));
        try (PDDocument document = Loader.loadPDF(result.file().toFile())) {
            String text = new PDFTextStripper().getText(document).replaceAll("\\s+", " ").trim();
            assertEquals("---.pdf#1 Anhang.PDF#1 b_Zweites-Dokument.pdf#1 b_Zweites-Dokument.pdf#2 c.pdf#1 c.pdf#2 c.pdf#3", text);
            assertEquals(PageMode.USE_OUTLINES, document.getDocumentCatalog().getPageMode());
            List<String> titles = new ArrayList<>();
            for (PDOutlineItem item : document.getDocumentCatalog().getDocumentOutline().children())
                titles.add(item.getCOSObject().getString("Title") + "@" + document.getPages().indexOf(item.findDestinationPage(document)));
            assertEquals(List.of("Dokument 1@0", "Anhang@1", "b Zweites Dokument@2", "c@4"), titles);
        }
        for (int i = 1; i < fractions.size(); i++) assertTrue(fractions.get(i) >= fractions.get(i - 1), "progress never goes back");
        try (var files = Files.list(temp)) { assertEquals(0, files.count()); }
    }

    @Test void withoutBookmarksImportedOutlinesAreRemoved() throws IOException {
        try (PDDocument document = Loader.loadPDF(merge(false, () -> false, pdf("a.pdf", 1), pdf("b.pdf", 1)).file().toFile())) {
            assertNull(document.getDocumentCatalog().getDocumentOutline());
            assertEquals(PageMode.USE_NONE, document.getDocumentCatalog().getPageMode());
        }
    }

    @Test void bookmarkNames() {
        assertEquals("01 Kapitel Äpfel Öl", Merger.bookmarkName("01_Kapitel-(Äpfel)_&_Öl!.pdf"));
        assertEquals("Seite", Merger.bookmarkName("Seite.mht.pdf"));
        assertEquals("हिन्दी 2", Merger.bookmarkName("हिन्दी_2.PDF"));
        assertEquals("", Merger.bookmarkName("***.pdf"));
    }

    @Test void restrictedPdfsThatOpenWithoutPasswordAreMerged() throws IOException {
        try (PDDocument document = Loader.loadPDF(merge(true, () -> false, pdf("a.pdf", 2, ""), pdf("b.pdf", 1)).file().toFile())) {
            assertFalse(document.isEncrypted());
            assertTrue(new PDFTextStripper().getText(document).contains("a.pdf#2"));
        }
    }

    @Test void passwordProtectedPdfIsNamed() throws IOException {
        Entry open = pdf("a.pdf", 1), locked = pdf("geheim.pdf", 1, "secret");
        UserException ex = assertThrows(UserException.class, () -> merge(true, () -> false, open, locked));
        assertEquals("PDF ist passwortgeschützt: geheim.pdf. Bitte zuerst das Passwort entfernen.", ex.msg.render(new Texts("de")));
        assertNothingLeft();
    }

    @Test void damagedOrMissingPdfIsNamed() throws IOException {
        Entry good = pdf("a.pdf", 1), gone = pdf("weg.pdf", 1);
        Files.delete(gone.path());
        Files.writeString(in.resolve("kaputt.pdf"), "this is not a PDF");
        Entry damaged = Entry.of(in.resolve("kaputt.pdf"));
        assertEquals("err_unreadable", assertThrows(UserException.class, () -> merge(true, () -> false, good, damaged)).msg.key());
        assertEquals("Datei nicht lesbar: weg.pdf", assertThrows(UserException.class, () -> merge(true, () -> false, good, gone)).msg.render(new Texts("de")));
        assertNothingLeft();
    }

    @Test void cancellingRemovesTheUnfinishedFile() throws IOException {
        Entry a = pdf("a.pdf", 1), b = pdf("b.pdf", 1);
        assertThrows(CancellationException.class, () -> merge(true, () -> partial != null, a, b)); // while saving
        assertNothingLeft();
        assertThrows(CancellationException.class, () -> merge(true, () -> fractions.size() > 3, a, b)); // while merging
        assertNothingLeft();
    }

    @Test void missingOutputFolderIsReportedFirst() throws IOException {
        Entry a = pdf("a.pdf", 1);
        out = folder.resolve("nowhere");
        assertEquals("err_output_not_writable", assertThrows(UserException.class, () -> merge(true, () -> false, a)).msg.key());
    }
}
