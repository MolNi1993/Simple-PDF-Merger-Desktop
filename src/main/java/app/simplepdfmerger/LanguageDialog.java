package app.simplepdfmerger;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** Language selection on first start. */
final class LanguageDialog extends JDialog {
    private String choice;

    private LanguageDialog(Texts texts) {
        super((java.awt.Frame) null, Main.NAME, true);
        setIconImages(Ui.icons());
        JPanel head = new JPanel(new Ui.Column(Ui.px(4)));
        for (JLabel label : new JLabel[]{new JLabel(Ui.icon(72)), Ui.above(Ui.label(Main.NAME, 9, Ui.INK, true), 6),
                Ui.above(Ui.label(texts.get("lang_pick_title"), 4, Ui.INK, true), 8), Ui.label(texts.get("lang_pick_hint"), -1, Ui.MUTED, false)}) {
            label.setHorizontalAlignment(SwingConstants.CENTER);
            head.add(label);
        }
        JPanel grid = new JPanel(new GridLayout(0, 2, Ui.px(8), Ui.px(8)));
        for (Texts.Language language : Texts.LANGUAGES) {
            JButton button = Ui.button(language.nativeName(), language == texts.language, e -> { choice = language.code(); dispose(); });
            button.setFont(Ui.fontFor(language.nativeName(), button.getFont()));
            button.putClientProperty("JComponent.minimumHeight", 40);
            grid.add(button);
        }
        JPanel body = new JPanel(new BorderLayout(0, Ui.px(18)));
        body.setBorder(BorderFactory.createEmptyBorder(Ui.px(26), Ui.px(34), Ui.px(30), Ui.px(34)));
        body.add(head, BorderLayout.NORTH);
        body.add(grid);
        setContentPane(body);
        pack();
        setSize(Math.max(getWidth(), Ui.px(480)), getHeight());
        setResizable(false);
        setLocationRelativeTo(null);
        for (Component c : grid.getComponents()) if (c instanceof JButton button && button.getText().equals(texts.language.nativeName())) {
            getRootPane().setDefaultButton(button);
            addWindowListener(new WindowAdapter() { @Override public void windowOpened(WindowEvent e) { button.requestFocusInWindow(); } });
        }
    }

    /** Returns the chosen language code, or null if the window was closed. */
    static String choose(Texts texts) {
        LanguageDialog dialog = new LanguageDialog(texts);
        dialog.setVisible(true);
        return dialog.choice;
    }
}
