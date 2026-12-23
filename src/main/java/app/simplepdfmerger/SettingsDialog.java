package app.simplepdfmerger;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.Timer;

/** Settings: interface language and debug-log control. */
final class SettingsDialog extends JDialog {
    /** Presets in minutes; "permanently" and a custom value are offered in addition. */
    private static final int[] PRESETS = {1, 2, 3, 5, 10, 15, 30, 60, 120, 240, 480, 720, 1440};
    private static final int CUSTOM = 0;

    private final App app;
    private final Texts texts;
    private final Ui.Text status = Ui.text("", 0, Ui.TEAL, true);
    private final JCheckBox manual;
    private final JComboBox<Integer> duration = new JComboBox<>();
    private boolean filling;

    SettingsDialog(JFrame owner, App app, Runnable languageChanged) {
        super(owner, app.texts.get("btn_settings"), true);
        this.app = app;
        texts = app.texts;

        JComboBox<Texts.Language> language = new JComboBox<>(Texts.LANGUAGES.toArray(Texts.Language[]::new));
        language.setMaximumRowCount(Texts.LANGUAGES.size());
        language.setSelectedItem(texts.language);
        language.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                setFont(Ui.fontFor(value.toString(), list.getFont()));
                return this;
            }
        });
        language.addActionListener(e -> {
            String code = ((Texts.Language) language.getSelectedItem()).code();
            if (code.equals(texts.language.code())) return;
            dispose();
            app.setLanguage(code);
            languageChanged.run();
        });
        JPanel languageCard = Ui.card(Ui.label(texts.get("settings_language"), 3, Ui.INK, true), Ui.above(language, 4));

        manual = new JCheckBox(texts.get("settings_log_manual"), app.log.isManual());
        manual.setOpaque(false);
        manual.addActionListener(e -> { app.log.setManual(manual.isSelected()); update(); });
        duration.setMaximumRowCount(PRESETS.length + 2);
        duration.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focus) {
                return super.getListCellRendererComponent(list, minutes((Integer) value), index, selected, focus);
            }
        });
        fillDuration();
        duration.addActionListener(e -> { if (!filling) chooseDuration(); });
        JPanel logCard = Ui.card(Ui.label(texts.get("settings_log_section"), 3, Ui.INK, true),
                Ui.text(texts.get("settings_log_explain"), -1, Ui.MUTED, false), Ui.above(status, 4), Ui.above(manual, 2),
                Ui.above(Ui.text(texts.get("settings_log_duration"), 0, Ui.INK, false), 4), duration,
                Ui.above(Ui.text(texts.get("settings_log_retention"), -1, Ui.MUTED, false), 4),
                Ui.above(Ui.button(texts.get("settings_log_delete"), false, e -> deleteLogs()), 6));

        JPanel body = Ui.column(12, languageCard, logCard);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.TRAILING, 0, 0));
        buttons.add(Ui.button(texts.get("close"), false, e -> dispose()));
        JPanel content = new JPanel(new BorderLayout(0, Ui.px(12)));
        content.setBorder(BorderFactory.createEmptyBorder(Ui.px(16), Ui.px(16), Ui.px(16), Ui.px(16)));
        content.add(body);
        content.add(buttons, BorderLayout.SOUTH);
        setContentPane(content);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        update();
        Ui.orient(this, texts);
        body.setSize(Ui.px(500), 1);
        pack();
        setResizable(false);
        setLocationRelativeTo(owner);
        Timer timer = new Timer(2000, e -> update());
        timer.start();
        addWindowListener(new java.awt.event.WindowAdapter() { @Override public void windowClosed(java.awt.event.WindowEvent e) { timer.stop(); } });
    }

    private String minutes(int value) {
        return switch (value) {
            case RunLog.PERMANENT -> texts.get("log_permanent");
            case CUSTOM -> texts.get("log_custom");
            default -> texts.get("minutes_value", value);
        };
    }

    private void fillDuration() {
        filling = true;
        List<Integer> values = new ArrayList<>();
        for (int preset : PRESETS) values.add(preset);
        int current = app.log.minutes();
        if (current != RunLog.PERMANENT && !values.contains(current)) values.add(current);
        values.sort(null);
        values.add(RunLog.PERMANENT);
        values.add(CUSTOM);
        duration.removeAllItems();
        values.forEach(duration::addItem);
        duration.setSelectedItem(current);
        filling = false;
    }

    private void chooseDuration() {
        int value = (Integer) duration.getSelectedItem();
        if (value == CUSTOM) {
            Object input = JOptionPane.showInputDialog(this, texts.get("log_custom_title"), texts.get("settings_log_duration"), JOptionPane.QUESTION_MESSAGE,
                    null, null, Math.max(1, app.log.minutes()));
            if (input != null) {
                try { value = Integer.parseInt(input.toString().trim()); } catch (NumberFormatException ex) { value = 0; }
                if (value < 1 || value > 100000) Ui.toast(this, texts.get("log_custom_invalid")); else app.log.setMinutes(value);
            }
        } else if (value != app.log.minutes()) app.log.setMinutes(value);
        fillDuration();
        update();
    }

    private void deleteLogs() {
        if (Ui.ask(this, texts, texts.get("settings_log_delete"), texts.get("settings_log_delete_confirm"), JOptionPane.WARNING_MESSAGE, 1,
                texts.get("delete"), texts.get("dialog_cancel")) != 0) return;
        Ui.toast(this, texts.get("settings_log_deleted", app.log.deleteAll()));
        update();
    }

    private void update() {
        status.setText(app.log.status(texts));
        manual.setSelected(app.log.isManual());
    }
}
