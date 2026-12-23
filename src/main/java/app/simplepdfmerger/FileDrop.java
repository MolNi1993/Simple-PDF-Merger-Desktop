package app.simplepdfmerger;

import java.awt.Component;
import java.awt.Container;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.Transferable;
import java.io.File;
import java.net.URI;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import javax.swing.JComponent;
import javax.swing.TransferHandler;
import javax.swing.text.JTextComponent;

/** Accepts files and folders that are dropped anywhere on a window. */
final class FileDrop extends TransferHandler {
    private static final DataFlavor URI_LIST = flavor();
    private final BooleanSupplier ready;
    private final Consumer<List<Path>> action;

    FileDrop(BooleanSupplier ready, Consumer<List<Path>> action) { this.ready = ready; this.action = action; }

    private static DataFlavor flavor() {
        try { return new DataFlavor("text/uri-list;class=java.lang.String"); } catch (ClassNotFoundException ex) { throw new IllegalStateException(ex); }
    }

    /** Swing hands a drop to the innermost component that has a handler, so every component gets one. */
    void install(Component c) {
        if (c instanceof JComponent j) j.setTransferHandler(this);
        if (c instanceof Container p) for (Component child : p.getComponents()) install(child);
    }

    @Override public boolean canImport(TransferSupport support) {
        if (!support.isDrop() || !ready.getAsBoolean()) return false;
        if (!support.isDataFlavorSupported(DataFlavor.javaFileListFlavor) && !support.isDataFlavorSupported(URI_LIST)) return false;
        if ((support.getSourceDropActions() & COPY) != 0) support.setDropAction(COPY);
        return true;
    }

    @Override public boolean importData(TransferSupport support) {
        if (!canImport(support)) return false;
        List<Path> paths = new ArrayList<>();
        try {
            Transferable data = support.getTransferable();
            if (support.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
                for (Object file : (List<?>) data.getTransferData(DataFlavor.javaFileListFlavor)) paths.add(((File) file).toPath());
            } else for (String line : ((String) data.getTransferData(URI_LIST)).split("\\R")) {
                if (line.startsWith("file:")) paths.add(Path.of(URI.create(line.trim())));
            }
        } catch (Exception ex) { return false; }
        action.accept(paths);
        return !paths.isEmpty();
    }

    // Copying selected text must keep working.
    @Override public int getSourceActions(JComponent c) { return c instanceof JTextComponent ? COPY : NONE; }

    @Override protected Transferable createTransferable(JComponent c) {
        String text = c instanceof JTextComponent t ? t.getSelectedText() : null;
        return text == null ? null : new StringSelection(text);
    }
}
