package app.simplepdfmerger;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.GraphicsConfiguration;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import javax.swing.AbstractListModel;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import javax.swing.ScrollPaneConstants;
import javax.swing.Scrollable;
import javax.swing.Timer;

/** The main window. It only shows the state of {@link App} and passes on what the user does. */
final class MainWindow extends JFrame {
    private final App app;
    private final Background background;
    private Texts texts;
    private JButton folderButton, filesButton, clearButton, outputButton, outputResetButton, mergeButton, openButton, showButton, cancelButton;
    private JCheckBox bookmarks;
    private JProgressBar progress;
    private JLabel percent, elapsed, remaining;
    private Ui.Text summary, output, phase, status, note;
    private JList<Entry> list;
    private List<Entry> shown;
    private boolean wasRunning;

    MainWindow(App app, SingleInstance instance) {
        super(Main.NAME);
        this.app = app;
        setIconImages(Ui.icons());
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { exit(); }
            @Override public void windowOpened(WindowEvent e) { (app.entries().isEmpty() ? folderButton : mergeButton).requestFocusInWindow(); }
        });
        background = new Background(app, this);
        build();
        restoreBounds();
        new Timer(200, e -> render()).start();
        new Timer(500, e -> {
            List<String> files = instance.poll();
            if (files == null) return;
            background.restore();
            app.add(files.stream().map(Path::of).toList());
        }).start();
    }

    // ----- Layout -----

    private void build() {
        texts = app.texts;
        shown = null;

        // Header
        JPanel titles = Ui.column(0, Ui.label(Main.NAME, 9, Ui.INK, true), Ui.label(texts.get("app_tagline"), 0, Ui.MUTED, false));
        JButton menu = Ui.button("", false, e -> showMenu((Component) e.getSource()));
        menu.setIcon(new Ui.MenuIcon());
        menu.putClientProperty("FlatLaf.style", "background: #E7F1F2; hoverBackground: #D8E9EA; pressedBackground: #C8DFE1; borderWidth: 0; margin: 8,9,8,9");
        menu.setToolTipText(texts.get("menu_desc"));
        menu.getAccessibleContext().setAccessibleName(texts.get("menu_desc"));
        JPanel menuHolder = new JPanel(new FlowLayout(FlowLayout.TRAILING, 0, Ui.px(4)));
        menuHolder.add(menu);
        JPanel header = new JPanel(new BorderLayout(Ui.px(12), 0));
        header.setBorder(BorderFactory.createEmptyBorder(Ui.px(14), Ui.px(20), Ui.px(12), Ui.px(20)));
        header.add(new JLabel(Ui.icon(48)), BorderLayout.LINE_START);
        header.add(titles);
        header.add(menuHolder, BorderLayout.LINE_END);

        // 01 Input
        folderButton = Ui.button(texts.get("btn_folder"), false, e -> chooseFolder());
        filesButton = Ui.button(texts.get("btn_files"), false, e -> chooseFiles());
        clearButton = Ui.button(texts.get("btn_clear"), false, e -> { app.clear(); render(); });
        summary = Ui.text("", 0, Ui.INK, true);
        list = new JList<>() {
            @Override public String getToolTipText(MouseEvent e) {
                int row = locationToIndex(e.getPoint());
                return row >= 0 && getCellBounds(row, row).contains(e.getPoint()) ? getModel().getElementAt(row).path().toString() : null;
            }
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getModel().getSize() > 0) return;
                Ui.Text hint = Ui.text(texts.get("drop_hint"), 0, Ui.MUTED, false);
                hint.setComponentOrientation(getComponentOrientation());
                int width = Math.min(getWidth() - Ui.px(40), Ui.px(390)), height = hint.heightFor(width);
                hint.setSize(width, height);
                g.translate((getWidth() - width) / 2, Math.max(Ui.px(10), (getHeight() - height) / 2));
                hint.paint(g);
            }
        };
        list.setFixedCellHeight(Ui.px(26));
        list.setFixedCellWidth(Ui.px(100));
        list.setCellRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> source, Object value, int index, boolean selected, boolean focus) {
                String name = ((Entry) value).name();
                // The marks keep number and name in order for names in every script.
                super.getListCellRendererComponent(source, (index + 1) + ".  \u2068" + name + "\u2069", index, selected, false);
                setFont(Ui.fontFor(name, source.getFont()));
                setBorder(BorderFactory.createEmptyBorder(0, Ui.px(10), 0, Ui.px(10)));
                return this;
            }
        });
        JScrollPane files = new JScrollPane(list, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        files.setPreferredSize(new Dimension(Ui.px(200), Ui.px(170)));
        files.setBorder(BorderFactory.createLineBorder(Ui.LINE));
        JPanel input = Ui.card(Ui.label(texts.get("sec_input"), -1, Ui.TEAL, true), Ui.label(texts.get("input_title"), 5, Ui.INK, true),
                Ui.text(texts.get("input_order"), 0, Ui.MUTED, false), Ui.above(new Ui.Row(folderButton, filesButton), 6),
                Ui.above(summary, 6), files, Ui.above(clearButton, 4));
        ((Ui.Column) input.getLayout()).stretch(files);

        // 02 Output
        output = Ui.text("", 0, Ui.INK, true);
        outputButton = Ui.button(texts.get("btn_output"), false, e -> chooseOutput());
        outputResetButton = Ui.button(texts.get("btn_output_reset"), false, e -> { app.setOutputFolder(null); render(); });
        bookmarks = new JCheckBox(texts.get("chk_bookmarks"), app.bookmarks());
        bookmarks.setOpaque(false);
        bookmarks.addActionListener(e -> app.setBookmarks(bookmarks.isSelected()));
        JPanel outputCard = Ui.card(Ui.label(texts.get("sec_output"), -1, Ui.TEAL, true), output, Ui.above(new Ui.Row(outputButton, outputResetButton), 2),
                Ui.above(bookmarks, 2), Ui.text(texts.get("bookmarks_note"), -1, Ui.MUTED, false));

        // While a merge is running, the cancel button takes the place of the start button, so it is always in view.
        mergeButton = Ui.button(texts.get("btn_merge"), true, e -> { app.startMerge(); render(); });
        cancelButton = Ui.button(texts.get("btn_cancel_run"), false, e -> confirmCancel());
        cancelButton.setVisible(false);
        cancelButton.putClientProperty("FlatLaf.style", "background: #DCEBEC; foreground: #087F83; hoverBackground: #CFE3E5; pressedBackground: #BFD9DB; borderWidth: 0;"
                + "font: bold +1; margin: 12,16,12,16");

        // 03 Progress
        percent = Ui.label("", 21, Ui.INK, true);
        progress = new JProgressBar(0, 100);
        phase = Ui.text("", 0, Ui.INK, true);
        elapsed = Ui.label("", 0, Ui.MUTED, false);
        remaining = Ui.label("", 0, Ui.MUTED, false);
        status = Ui.text("", 0, Ui.INK, false).selectable();
        openButton = Ui.button(texts.get("btn_open"), false, e -> openResult(false));
        showButton = Ui.button(texts.get("btn_show_folder"), false, e -> openResult(true));
        note = Ui.text(texts.get("background_note"), -1, Ui.MUTED, false);
        JPanel times = Ui.column(2, elapsed, remaining);
        JPanel progressCard = Ui.card(Ui.label(texts.get("sec_progress"), -1, Ui.TEAL, true), percent, progress, Ui.above(phase, 4), times, Ui.above(status, 4),
                note, Ui.above(new Ui.Row(openButton, showButton), 2));

        JPanel end = Ui.column(12, outputCard, mergeButton, cancelButton, progressCard);
        ((Ui.Column) end.getLayout()).stretch(progressCard);
        Body body = new Body(input, end);
        body.setBorder(BorderFactory.createEmptyBorder(0, Ui.px(20), Ui.px(4), Ui.px(20)));
        JScrollPane scroll = new JScrollPane(body, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().putClientProperty("FlatLaf.style", "track: #F4F7FA");
        scroll.getVerticalScrollBar().setUnitIncrement(Ui.px(18));

        // Footer
        Box buttons = Box.createHorizontalBox();
        buttons.add(Ui.button(texts.get("btn_settings"), false, e -> showSettings()));
        buttons.add(Box.createHorizontalStrut(Ui.px(8)));
        buttons.add(Ui.button(texts.get("btn_logs"), false, e -> showLogs()));
        buttons.add(Box.createHorizontalStrut(Ui.px(8)));
        buttons.add(Ui.button(texts.get("btn_exit"), false, e -> exit()));
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBorder(BorderFactory.createEmptyBorder(Ui.px(8), Ui.px(21), Ui.px(14), Ui.px(20)));
        footer.add(Ui.label(texts.get("footer", Main.VERSION), -1, Ui.MUTED, false), BorderLayout.LINE_START);
        footer.add(buttons, BorderLayout.LINE_END);

        JPanel content = new JPanel(new BorderLayout());
        content.add(header, BorderLayout.NORTH);
        content.add(scroll);
        content.add(footer, BorderLayout.SOUTH);
        setContentPane(content);
        getRootPane().setDefaultButton(mergeButton);
        shortcut(KeyEvent.VK_O, 0, folderButton);
        shortcut(KeyEvent.VK_O, KeyEvent.SHIFT_DOWN_MASK, filesButton);
        new FileDrop(() -> !app.isBusy(), app::add).install(getRootPane());
        Ui.orient(this, texts);
        render();
        revalidate();
        repaint();
        folderButton.requestFocusInWindow();
    }

    private void shortcut(int key, int extra, JButton button) {
        getRootPane().registerKeyboardAction(e -> button.doClick(), KeyStroke.getKeyStroke(key, Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx() | extra),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    /** Two columns side by side, or one below the other in a narrow window. */
    private static final class Body extends JPanel implements Scrollable {
        private final JPanel start, end;

        Body(JPanel start, JPanel end) { super(null); this.start = start; this.end = end; add(start); add(end); }

        private int inner(int width) { Insets in = getInsets(); return width - in.left - in.right; }
        private boolean narrow(int width) { return width < Ui.px(780); }
        private static int height(JPanel panel, int width) { return ((Ui.Column) panel.getLayout()).height(panel, width); }

        private int height(int width) {
            Insets in = getInsets();
            int w = inner(width), gap = Ui.px(14), half = (w - gap) / 2;
            return in.top + in.bottom + (narrow(width) ? height(start, w) + gap + height(end, w) : Math.max(height(start, half), height(end, half)));
        }

        @Override public Dimension getPreferredSize() {
            int width = getParent() == null || getParent().getWidth() == 0 ? Ui.px(980) : getParent().getWidth();
            return new Dimension(width, height(width));
        }

        @Override public void doLayout() {
            Insets in = getInsets();
            int w = inner(getWidth()), gap = Ui.px(14), half = (w - gap) / 2;
            if (narrow(getWidth())) {
                int h = height(start, w);
                start.setBounds(in.left, in.top, w, h);
                end.setBounds(in.left, in.top + h + gap, w, height(end, w));
            } else {
                int h = getHeight() - in.top - in.bottom;
                boolean ltr = getComponentOrientation().isLeftToRight();
                (ltr ? start : end).setBounds(in.left, in.top, half, h);
                (ltr ? end : start).setBounds(in.left + half + gap, in.top, half, h);
            }
        }

        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle r, int orientation, int direction) { return Ui.px(18); }
        @Override public int getScrollableBlockIncrement(Rectangle r, int orientation, int direction) { return r.height * 9 / 10; }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return getParent().getHeight() > height(getParent().getWidth()); }
    }

    private void restoreBounds() {
        setMinimumSize(new Dimension(Ui.px(560), Ui.px(480)));
        String[] saved = app.settings.get("window", "").split(",");
        if (saved.length == 4) try {
            Rectangle r = new Rectangle(Integer.parseInt(saved[0]), Integer.parseInt(saved[1]), Integer.parseInt(saved[2]), Integer.parseInt(saved[3]));
            for (var device : java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getScreenDevices()) {
                Rectangle visible = device.getDefaultConfiguration().getBounds().intersection(r);
                if (visible.width > 200 && visible.height > 200) { setBounds(r); return; } // the screen may have been unplugged
            }
        } catch (NumberFormatException ignored) { /* use the default size */ }
        pack();
        GraphicsConfiguration screen = getGraphicsConfiguration();
        Insets bars = Toolkit.getDefaultToolkit().getScreenInsets(screen);
        Rectangle area = screen.getBounds();
        setSize(Math.min(Math.max(getWidth(), Ui.px(980)), area.width - bars.left - bars.right),
                Math.min(Math.max(getHeight(), Ui.px(750)), area.height - bars.top - bars.bottom));
        setLocationRelativeTo(null);
    }

    // ----- State -----

    private void render() {
        Progress.Snapshot state = app.progress.snapshot();
        boolean running = state.running(), busy = running || app.scanning;
        List<Entry> entries = app.entries();
        for (JButton b : new JButton[]{folderButton, filesButton, outputButton, outputResetButton, clearButton}) b.setEnabled(!busy);
        outputResetButton.setEnabled(!busy && app.outputFolder() != null);
        mergeButton.setEnabled(!busy && !entries.isEmpty());
        bookmarks.setEnabled(!busy);
        int count = entries.size();
        Path folder = app.inputFolder();
        if (folder != null) summary.setText(texts.get(app.addedFiles() ? "input_summary_folder_files" : "input_summary_folder", count, folder));
        else summary.setText(texts.get(app.addedFiles() ? "input_summary_files" : "input_summary_plain", count));
        if (entries != shown) {
            shown = entries;
            list.setModel(new AbstractListModel<>() {
                @Override public int getSize() { return entries.size(); }
                @Override public Entry getElementAt(int i) { return entries.get(i); }
            });
        }
        output.setText(app.outputFolder() == null ? texts.get("output_default") : texts.get("output_folder", app.outputFolder()));
        percent.setText(texts.get("percent", state.percent()));
        progress.setValue(state.percent());
        phase.setText(app.scanning ? texts.get("phase_scanning") : state.phase().render(texts));
        elapsed.setText(texts.get("elapsed", texts.duration(state.elapsed())));
        remaining.setText(texts.get("remaining", state.remaining(texts)));
        status.setText(app.message.render(texts));
        visible(status, !status.getText().equals(phase.getText())); // after an error or a cancellation both say the same
        if (cancelButton.isVisible() != running) {
            boolean focused = mergeButton.isFocusOwner() || cancelButton.isFocusOwner();
            visible(cancelButton, running);
            visible(mergeButton, !running);
            if (focused) (running ? cancelButton : mergeButton).requestFocusInWindow();
        }
        boolean result = !busy && app.result() != null;
        visible(openButton.getParent(), result);
        visible(note, !result);
        if (running || wasRunning) background.update(state);
        if (wasRunning && !running) background.finished(state);
        wasRunning = running;
    }

    private static void visible(Component c, boolean visible) { if (c.isVisible() != visible) { c.setVisible(visible); c.getParent().revalidate(); } }

    // ----- Actions -----

    private void chooseFolder() {
        Path folder = Choosers.folder(this, texts.get("btn_folder"), app.inputFolder());
        if (folder != null) app.openFolder(folder);
        render();
    }

    private void chooseFiles() {
        List<Entry> entries = app.entries();
        Path start = app.inputFolder() != null ? app.inputFolder() : entries.isEmpty() ? null : entries.getLast().path().getParent();
        app.add(Choosers.pdfs(this, texts.get("btn_files"), start));
        render();
    }

    private void chooseOutput() {
        Path folder = Choosers.folder(this, texts.get("btn_output"), app.outputFolder() == null ? Dirs.downloads() : app.outputFolder());
        if (folder != null) app.setOutputFolder(folder);
        render();
    }

    private void openResult(boolean inFolder) {
        Path file = app.result();
        try {
            if (!Files.isRegularFile(file)) throw new UserException("err_unreadable", file);
            if (inFolder) Shell.showInFolder(file); else Shell.open(file);
        } catch (IOException | RuntimeException ex) { app.fail("OPEN", ex); render(); }
    }

    private void confirmCancel() {
        if (Ui.ask(this, texts, texts.get("cancel_title"), texts.get("cancel_message"), JOptionPane.QUESTION_MESSAGE, 1,
                texts.get("cancel_yes"), texts.get("cancel_no")) == 0) app.cancel();
    }

    private void showSettings() { new SettingsDialog(this, app, () -> { Ui.apply(app.texts); build(); }).setVisible(true); }

    private void showLogs() { new LogsDialog(this, app).setVisible(true); }

    private void showMenu(Component anchor) {
        JPopupMenu menu = new JPopupMenu();
        menu.add(texts.get("btn_settings")).addActionListener(e -> showSettings());
        menu.add(texts.get("btn_logs")).addActionListener(e -> showLogs());
        menu.add(texts.get("menu_export_current")).addActionListener(e -> {
            Path current = app.log.current();
            if (current == null) Ui.toast(this, texts.get("log_none_current")); else LogsDialog.export(this, app, current);
        });
        menu.add(texts.get(app.log.isManual() ? "menu_log_off" : "menu_log_on")).addActionListener(e -> {
            boolean on = !app.log.isManual();
            app.log.setManual(on);
            Ui.toast(this, texts.get(on ? "log_manual_on_toast" : "log_manual_off_toast"));
        });
        menu.add(texts.get("menu_about")).addActionListener(e -> Ui.ask(this, texts, Main.NAME + " · " + Main.VERSION,
                texts.get("about_message") + "\n\nApache License 2.0", JOptionPane.INFORMATION_MESSAGE, 0, texts.get("ok")));
        menu.addSeparator();
        menu.add(texts.get("btn_exit")).addActionListener(e -> exit());
        Ui.orient(menu, texts);
        int x = getComponentOrientation().isLeftToRight() ? anchor.getWidth() - menu.getPreferredSize().width : 0;
        menu.show(anchor, x, anchor.getHeight() + Ui.px(4));
    }

    /** Closes the app. While a merge is running, the user decides what happens to it. */
    private void exit() {
        if (app.isRunning()) {
            int choice = Ui.ask(this, texts, texts.get("exit_title"), texts.get("exit_message"), JOptionPane.QUESTION_MESSAGE, 0,
                    texts.get("exit_background"), texts.get("exit_cancel"), texts.get("back"));
            if (choice == 0) {
                if (app.isRunning()) { app.log.info("UI CLOSED", "Background processing continues"); background.enter(); return; }
            } else if (choice != 1) return;
            app.cancel();
        }
        if (getExtendedState() == NORMAL) app.settings.put("window", getX() + "," + getY() + "," + getWidth() + "," + getHeight());
        setVisible(false);
        app.awaitWorker(10_000);
        app.log.info("APP EXIT", "Window closed");
        System.exit(0);
    }
}
