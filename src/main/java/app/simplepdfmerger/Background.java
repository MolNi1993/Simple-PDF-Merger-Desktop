package app.simplepdfmerger;

import java.awt.AWTException;
import java.awt.EventQueue;
import java.awt.Image;
import java.awt.MenuItem;
import java.awt.PopupMenu;
import java.awt.SystemTray;
import java.awt.Taskbar;
import java.awt.TrayIcon;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.swing.JFrame;
import javax.swing.Timer;

/** Everything that is visible while the window is not: notification area, taskbar progress and the final notification. */
final class Background {
    private final App app;
    private final JFrame window;
    private TrayIcon tray;
    private boolean hidden;
    private int shownPercent = -1;

    Background(App app, JFrame window) { this.app = app; this.window = window; }

    /** Hides the window; without a notification area (for example plain GNOME) it is minimised instead. */
    void enter() {
        if (addTray()) { hidden = true; window.setVisible(false); }
        else window.setExtendedState(window.getExtendedState() | JFrame.ICONIFIED);
    }

    /** Brings the window back to the front. */
    void restore() {
        hidden = false;
        window.setVisible(true);
        window.setExtendedState(window.getExtendedState() & ~JFrame.ICONIFIED);
        window.toFront();
        window.requestFocus();
        if (!app.isRunning()) removeTray();
    }

    void update(Progress.Snapshot state) {
        if (state.percent() == shownPercent && state.running()) return;
        shownPercent = state.percent();
        if (tray != null) tray.setToolTip(Main.NAME + " · " + app.texts.get("percent", state.percent()));
        if (Taskbar.isTaskbarSupported()) {
            Taskbar bar = Taskbar.getTaskbar();
            if (bar.isSupported(Taskbar.Feature.PROGRESS_STATE_WINDOW))
                bar.setWindowProgressState(window, state.running() ? Taskbar.State.NORMAL : Taskbar.State.OFF);
            if (state.running() && bar.isSupported(Taskbar.Feature.PROGRESS_VALUE_WINDOW)) bar.setWindowProgressValue(window, state.percent());
        }
    }

    /** Announces the end of a run if the user is looking at something else. */
    void finished(Progress.Snapshot state) {
        if (window.isActive()) { removeTray(); return; }
        String title = app.texts.get(state.success() ? "notif_done_ok" : "notif_done_other"), text = app.message.render(app.texts);
        if (hidden) { // the window returns to the taskbar, without stealing the focus
            hidden = false;
            window.setExtendedState(window.getExtendedState() | JFrame.ICONIFIED);
            window.setVisible(true);
        }
        if (Dirs.WINDOWS) {
            if (addTray()) tray.displayMessage(title, text, TrayIcon.MessageType.NONE);
        } else Shell.start("notify-send", "--app-name=" + Main.NAME, "--icon=" + iconFile(), title, text);
        Timer timer = new Timer(12_000, e -> { if (!app.isRunning()) removeTray(); });
        timer.setRepeats(false);
        timer.start();
    }

    private boolean addTray() {
        if (tray != null) return true;
        if (!SystemTray.isSupported()) return false;
        int size = SystemTray.getSystemTray().getTrayIconSize().width;
        Image image = Ui.icons().stream().filter(i -> i.getWidth(null) >= size).findFirst().orElse(Ui.icons().getLast());
        PopupMenu menu = new PopupMenu();
        MenuItem open = new MenuItem(Main.NAME), cancel = new MenuItem(app.texts.get("btn_cancel_run"));
        open.addActionListener(e -> restore());
        cancel.addActionListener(e -> app.cancel());
        menu.add(open);
        menu.add(cancel);
        TrayIcon icon = new TrayIcon(image, Main.NAME, menu);
        icon.setImageAutoSize(true);
        icon.addActionListener(e -> EventQueue.invokeLater(this::restore));
        try { SystemTray.getSystemTray().add(icon); }
        catch (AWTException ex) { app.log.error("TRAY", ex); return false; }
        tray = icon;
        return true;
    }

    private void removeTray() {
        if (tray == null) return;
        SystemTray.getSystemTray().remove(tray);
        tray = null;
    }

    /** The notification service needs the icon as a file. */
    private String iconFile() {
        Path file = app.dirs.data.resolve("icon.png");
        if (!Files.exists(file)) try (var in = Background.class.getResourceAsStream("icons/128.png")) { Files.copy(in, file); }
        catch (IOException ex) { return "application-pdf"; }
        return file.toString();
    }
}
