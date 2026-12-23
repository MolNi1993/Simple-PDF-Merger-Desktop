package app.simplepdfmerger;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;

/** Shows, exports and locates the debug logs. */
final class LogsDialog extends JDialog {
    private static final int SHOWN_BYTES = 256 * 1024;
    private final App app;
    private final Texts texts;
    private final JList<Path> list;
    private final JTextArea content = new JTextArea();

    LogsDialog(JFrame owner, App app) {
        super(owner, app.texts.get("logs_title"), true);
        this.app = app;
        texts = app.texts;
        list = new JList<>(app.log.files().toArray(Path[]::new));
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setFixedCellHeight(Ui.px(28));
        list.setCellRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> source, Object value, int index, boolean selected, boolean focus) {
                long kb = 1;
                try { kb = Math.max(1, (Files.size((Path) value) + 1023) / 1024); } catch (IOException ignored) { /* deleted meanwhile */ }
                String time = ((Path) value).getFileName().toString().replaceFirst("^Simple_PDF_Merger_", "").replaceFirst("(\\d\\d)-(\\d\\d)-(\\d\\d)-\\d+\\.txt$", "$1:$2:$3").replace('_', ' ');
                super.getListCellRendererComponent(source, "\u2066" + time + "  ·  " + kb + " KB\u2069", index, selected, focus);
                setBorder(BorderFactory.createEmptyBorder(0, Ui.px(10), 0, Ui.px(10)));
                return this;
            }
        });
        content.setEditable(false);
        content.setFont(Ui.fontFor("Log 123", new Font(Font.MONOSPACED, Font.PLAIN, content.getFont().getSize() - 1)));
        content.setMargin(new java.awt.Insets(Ui.px(8), Ui.px(10), Ui.px(8), Ui.px(10)));
        JButton export = Ui.button(texts.get("log_export"), false, e -> export(this, app, list.getSelectedValue()));
        JButton folder = Ui.button(texts.get("btn_show_folder"), false, e -> {
            try { Shell.showInFolder(list.getSelectedValue()); } catch (IOException | RuntimeException ex) { app.fail("LOG FOLDER", ex); }
        });
        JButton close = Ui.button(texts.get("close"), false, e -> dispose());
        list.addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) show(list.getSelectedValue()); });

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.TRAILING, Ui.px(8), 0));
        buttons.add(export); buttons.add(folder); buttons.add(close);
        JScrollPane files = new JScrollPane(list), text = new JScrollPane(content);
        files.setPreferredSize(new Dimension(Ui.px(245), 0));
        JPanel body = new JPanel(new BorderLayout(Ui.px(10), Ui.px(12)));
        body.setBorder(BorderFactory.createEmptyBorder(Ui.px(16), Ui.px(16), Ui.px(16), Ui.px(16)));
        body.add(files, BorderLayout.LINE_START);
        body.add(text);
        body.add(buttons, BorderLayout.SOUTH);
        setContentPane(body);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        Ui.orient(this, texts);
        // Logs are English and contain paths: always left to right.
        content.setComponentOrientation(Ui.ltr());
        text.setComponentOrientation(Ui.ltr());
        if (list.getModel().getSize() > 0) list.setSelectedIndex(0);
        else { content.setText(texts.get("logs_empty")); export.setEnabled(false); folder.setEnabled(false); }
        setSize(Ui.px(960), Ui.px(560));
        setLocationRelativeTo(owner);
    }

    private void show(Path file) {
        if (file == null) return;
        try (RandomAccessFile in = new RandomAccessFile(file.toFile(), "r")) {
            long start = Math.max(0, in.length() - SHOWN_BYTES);
            in.seek(start);
            byte[] bytes = new byte[(int) (in.length() - start)];
            in.readFully(bytes);
            content.setText((start > 0 ? texts.get("log_truncated") + "\n\n" : "") + new String(bytes, StandardCharsets.UTF_8).replace("\r\n", "\n"));
            content.setCaretPosition(0);
        } catch (IOException ex) { content.setText(ex.toString()); }
    }

    static void export(Component owner, App app, Path file) {
        Path target = Choosers.saveText(owner, app.texts, file.getFileName().toString());
        if (target == null) return;
        try {
            Files.copy(file, target, StandardCopyOption.REPLACE_EXISTING);
            app.log.info("LOG EXPORTED", file.getFileName().toString());
            Ui.toast(owner, app.texts.get("log_exported"));
        } catch (IOException ex) {
            app.log.error("LOG EXPORT", ex);
            Ui.toast(owner, app.texts.get("msg_error", app.texts.get("err_log_target")));
        }
    }
}
