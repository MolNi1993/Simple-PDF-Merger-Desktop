package app.simplepdfmerger;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import com.formdev.flatlaf.util.UIScale;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.ComponentOrientation;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.ActionListener;
import java.awt.image.BaseMultiResolutionImage;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.RootPaneContainer;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.plaf.FontUIResource;
import javax.swing.text.View;

/** Colours, fonts and the few building blocks shared by all windows. */
final class Ui {
    static final Color INK = new Color(0x172f43), MUTED = new Color(0x617384), TEAL = new Color(0x087f83), BACKGROUND = new Color(0xf4f7fa),
            SOFT = new Color(0xe7f1f2), LINE = new Color(0xdfe7ec);
    private static Font systemFont;

    private Ui() {}

    static int px(int n) { return UIScale.scale(n); }

    // ----- Look and feel, fonts -----

    static void install(Texts texts) {
        FlatLaf.registerCustomDefaultsSource("app.simplepdfmerger");
        FlatLightLaf.setup();
        systemFont = UIManager.getFont("defaultFont");
        apply(texts);
    }

    /** Selects a font that has the letters of the interface language and sets the language of the standard dialogs. */
    static void apply(Texts texts) {
        java.util.Locale.setDefault(java.util.Locale.Category.DISPLAY, texts.locale());
        JComponent.setDefaultLocale(texts.locale());
        UIManager.put("defaultFont", new FontUIResource(fontFor(texts.get("btn_merge") + texts.get("msg_welcome"), systemFont)));
        FlatLaf.updateUI();
    }

    private static final List<String> CANDIDATES = List.of("Nirmala UI", "Microsoft YaHei UI", "Segoe UI", "Noto Sans", "Noto Sans CJK SC", "Noto Sans SC",
            "Noto Sans Devanagari", "Noto Sans Bengali", "Noto Sans Arabic", "Noto Naskh Arabic", "Droid Sans Fallback", "WenQuanYi Micro Hei",
            "Lohit Devanagari", "Lohit Bengali", "DejaVu Sans", "FreeSans", "FreeSerif");
    private static List<String> installed;
    private static final Map<String, Font> MATCHES = new HashMap<>();

    /** The given font if it can show the text, otherwise the first installed font that can. */
    static Font fontFor(String text, Font base) {
        if (base.canDisplayUpTo(text) < 0) return base;
        if (installed == null) {
            List<String> all = new ArrayList<>(List.of(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
            installed = new ArrayList<>(CANDIDATES);
            installed.retainAll(all);
            all.removeAll(installed);
            installed.addAll(all);
        }
        Font match = MATCHES.computeIfAbsent(text, t -> {
            for (String family : installed) {
                Font font = new Font(family, Font.PLAIN, 12);
                if (font.canDisplayUpTo(t) < 0) return font;
            }
            return base;
        });
        return match.deriveFont(base.getStyle(), base.getSize2D());
    }

    // ----- Texts and buttons -----

    /** A text that wraps at the width of its container. */
    static final class Text extends JTextArea implements HeightForWidth {
        Text(String value, int relativeSize, Color color, boolean bold) {
            super(value);
            setEditable(false);
            setFocusable(false);
            setOpaque(false);
            setLineWrap(true);
            setWrapStyleWord(true);
            setBorder(null);
            setMargin(new Insets(0, 0, 0, 0));
            setForeground(color);
            setTransferHandler(null);
            putClientProperty(FlatClientProperties.STYLE, "font: " + (bold ? "bold " : "") + (relativeSize < 0 ? "" : "+") + relativeSize);
        }

        /** Lets the user select and copy the text. */
        Text selectable() { setFocusable(true); return this; }

        @Override public void setText(String value) { if (!value.equals(getText())) { super.setText(value); revalidate(); } }

        @Override public int heightFor(int width) {
            Insets in = getInsets();
            View root = getUI().getRootView(this);
            root.setSize(Math.max(1, width - in.left - in.right), Integer.MAX_VALUE);
            return (int) Math.ceil(root.getPreferredSpan(View.Y_AXIS)) + in.top + in.bottom;
        }

        @Override public Dimension getMinimumSize() { return new Dimension(px(40), 0); }
    }

    static Text text(String value, int relativeSize, Color color, boolean bold) { return new Text(value, relativeSize, color, bold); }

    static JLabel label(String value, int relativeSize, Color color, boolean bold) {
        JLabel label = new JLabel(value);
        label.setForeground(color);
        label.putClientProperty(FlatClientProperties.STYLE, "font: " + (bold ? "bold " : "") + (relativeSize < 0 ? "" : "+") + relativeSize);
        return label;
    }

    static JButton button(String label, boolean primary, ActionListener action) {
        JButton button = new JButton(label);
        button.putClientProperty(FlatClientProperties.STYLE, primary
                ? "background: #087F83; foreground: #FFFFFF; hoverBackground: #0A9196; pressedBackground: #066A6E; disabledBackground: #C9D8DC; disabledText: #F4F7FA;"
                        + "borderWidth: 0; font: bold +1; margin: 12,16,12,16"
                : "background: #E7F1F2; foreground: #087F83; hoverBackground: #D8E9EA; pressedBackground: #C8DFE1; disabledBackground: #EFF3F5; disabledText: #9FB0BB;"
                        + "borderWidth: 0");
        button.addActionListener(action);
        return button;
    }

    /** Buttons of the same width next to each other, or below each other where their labels do not fit in one line. */
    static final class Row extends JPanel implements HeightForWidth {
        Row(JButton... buttons) {
            super(null);
            setOpaque(false);
            for (JButton button : buttons) add(button);
        }

        private boolean stacked(int width) {
            int widest = 0, count = getComponentCount();
            for (Component c : getComponents()) widest = Math.max(widest, c.getPreferredSize().width);
            return widest * count + px(8) * (count - 1) > width;
        }

        private int buttonHeight() {
            int height = 0;
            for (Component c : getComponents()) height = Math.max(height, c.getPreferredSize().height);
            return height;
        }

        @Override public int heightFor(int width) {
            int lines = stacked(width) ? getComponentCount() : 1;
            return lines * buttonHeight() + (lines - 1) * px(6);
        }

        @Override public Dimension getPreferredSize() {
            int width = getWidth() > 0 ? getWidth() : px(220);
            return new Dimension(width, heightFor(width));
        }

        @Override public void doLayout() {
            int count = getComponentCount(), height = buttonHeight();
            boolean stacked = stacked(getWidth()), ltr = getComponentOrientation().isLeftToRight();
            int width = stacked ? getWidth() : (getWidth() - px(8) * (count - 1)) / count;
            for (int i = 0; i < count; i++) {
                int column = stacked ? 0 : ltr ? i : count - 1 - i;
                getComponent(i).setBounds(column * (width + px(8)), stacked ? i * (height + px(6)) : 0, width, height);
            }
        }
    }

    // ----- Layout -----

    interface HeightForWidth { int heightFor(int width); }

    /** Stacks components at full width. One of them can take the remaining height. */
    static final class Column implements LayoutManager {
        private final int gap;
        private Component stretch;

        Column(int gap) { this.gap = gap; }

        void stretch(Component c) { stretch = c; }

        private static int height(Component c, int width) {
            if (c instanceof HeightForWidth h) return h.heightFor(width);
            if (c instanceof Container p && p.getLayout() instanceof Column column) return column.height(p, width);
            return c.getPreferredSize().height;
        }

        /** Extra space above a component, set with {@link #above(JComponent, int)}. */
        private static int above(Component c) { return c instanceof JComponent j && j.getClientProperty("above") instanceof Integer n ? px(n) : 0; }

        int height(Container parent, int width) {
            Insets in = parent.getInsets();
            int inner = width - in.left - in.right, sum = in.top + in.bottom, count = 0;
            for (Component c : parent.getComponents()) if (c.isVisible()) { sum += height(c, inner) + above(c) + (count++ > 0 ? gap : 0); }
            return sum;
        }

        @Override public Dimension preferredLayoutSize(Container parent) {
            int width = parent.getWidth();
            if (width <= 0) {
                for (Component c : parent.getComponents()) if (!(c instanceof Text)) width = Math.max(width, c.getPreferredSize().width);
                Insets in = parent.getInsets();
                width = Math.max(width, px(220)) + in.left + in.right;
            }
            return new Dimension(width, height(parent, width));
        }

        @Override public Dimension minimumLayoutSize(Container parent) { return new Dimension(px(200), preferredLayoutSize(parent).height); }

        @Override public void layoutContainer(Container parent) {
            Insets in = parent.getInsets();
            int width = parent.getWidth() - in.left - in.right, y = in.top, spare = Math.max(0, parent.getHeight() - height(parent, parent.getWidth()));
            for (Component c : parent.getComponents()) if (c.isVisible()) {
                int h = height(c, width) + (c == stretch ? spare : 0);
                y += above(c);
                c.setBounds(in.left, y, width, h);
                y += h + gap;
            }
        }

        @Override public void addLayoutComponent(String name, Component c) {}
        @Override public void removeLayoutComponent(Component c) {}
    }

    static <T extends JComponent> T above(T c, int space) { c.putClientProperty("above", space); return c; }

    static JPanel column(int gap, Component... items) {
        JPanel panel = new JPanel(new Column(px(gap)));
        panel.setOpaque(false);
        for (Component item : items) panel.add(item);
        return panel;
    }

    /** A white card with round corners. */
    static JPanel card(Component... items) {
        JPanel card = new JPanel(new Column(px(6))) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int arc = px(26);
                g2.setColor(LINE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(1, 1, getWidth() - 2, getHeight() - 3, arc - 2, arc - 2);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(BorderFactory.createEmptyBorder(px(16), px(18), px(17), px(18)));
        for (Component item : items) card.add(item);
        return card;
    }

    /** Mirrors the layout for Arabic and Urdu. */
    static void orient(Component c, Texts texts) { c.applyComponentOrientation(texts.orientation()); }

    static ComponentOrientation ltr() { return ComponentOrientation.LEFT_TO_RIGHT; }

    // ----- Icon -----

    private static final int[] ICON_SIZES = {16, 20, 24, 32, 40, 48, 64, 128, 256};
    private static List<Image> icons;

    static List<Image> icons() {
        if (icons == null) {
            ImageIO.setUseCache(false); // no temporary files for small pictures
            icons = new ArrayList<>();
            for (int size : ICON_SIZES) try (var in = Ui.class.getResourceAsStream("icons/" + size + ".png")) { icons.add(ImageIO.read(in)); }
            catch (IOException ex) { throw new UncheckedIOException(ex); }
        }
        return icons;
    }

    /** The app icon at a display size, sharp on every screen scale. */
    static ImageIcon icon(int dp) {
        int size = px(dp);
        BufferedImage large = (BufferedImage) icons().getLast();
        List<Image> variants = new ArrayList<>();
        for (int factor = 1; factor <= 3; factor++) variants.add(large.getScaledInstance(size * factor, size * factor, Image.SCALE_SMOOTH));
        for (Image image : variants) new ImageIcon(image); // waits until the scaled image is complete
        return new ImageIcon(new BaseMultiResolutionImage(variants.toArray(Image[]::new)));
    }

    /** Three dots; drawn, because not every font has the character. */
    static final class MenuIcon implements Icon {
        @Override public int getIconWidth() { return px(16); }
        @Override public int getIconHeight() { return px(18); }
        @Override public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(TEAL);
            int dot = px(4);
            for (int i = 0; i < 3; i++) g2.fillOval(x + (getIconWidth() - dot) / 2, y + i * (getIconHeight() - dot) / 2, dot, dot);
            g2.dispose();
        }
    }

    // ----- Dialogs -----

    /** Shows a question with the given buttons and returns the index of the chosen one, or -1. {@code preset} is the button for the Enter key. */
    static int ask(Component owner, Texts texts, String title, String message, int type, int preset, String... buttons) {
        Text body = text(message, 0, INK, false).selectable();
        int width = px(400);
        JPanel holder = new JPanel(new BorderLayout());
        holder.add(body);
        body.setSize(width, Integer.MAX_VALUE / 2);
        holder.setPreferredSize(new Dimension(width, body.heightFor(width)));
        JOptionPane pane = new JOptionPane(holder, type, JOptionPane.DEFAULT_OPTION, null, buttons, buttons[preset]);
        var dialog = pane.createDialog(owner == null ? null : SwingUtilities.getWindowAncestor(owner) instanceof Window w ? w : owner, title);
        orient(dialog, texts);
        dialog.pack();
        dialog.setVisible(true);
        dialog.dispose();
        for (int i = 0; i < buttons.length; i++) if (buttons[i].equals(pane.getValue())) return i;
        return -1;
    }

    /** A short note at the bottom of a window that disappears by itself. */
    static void toast(Component owner, String message) {
        Window window = owner instanceof Window w ? w : SwingUtilities.getWindowAncestor(owner);
        if (!(window instanceof RootPaneContainer root)) return;
        JLabel label = new JLabel(message, JLabel.CENTER) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(INK);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
        };
        label.setForeground(Color.WHITE);
        label.setBorder(BorderFactory.createEmptyBorder(px(9), px(20), px(9), px(20)));
        JLayeredPane layers = root.getLayeredPane();
        Dimension size = label.getPreferredSize();
        int width = Math.min(size.width, layers.getWidth() - px(20));
        label.setBounds((layers.getWidth() - width) / 2, layers.getHeight() - size.height - px(18), width, size.height);
        layers.add(label, JLayeredPane.POPUP_LAYER);
        layers.repaint(label.getBounds());
        Timer timer = new Timer(3500, e -> { layers.remove(label); layers.repaint(label.getBounds()); });
        timer.setRepeats(false);
        timer.start();
    }
}
