package campussurvival.ui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.AbstractAction;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicGraphicsUtils;

/** Shared labels and controls for the campus screens. */
final class CampusStyle {
    static final Color PAPER = CampusBackdrop.PAPER;
    static final Color INK = CampusBackdrop.INK;
    static final Color RED = CampusBackdrop.RED;
    static final Color MUTED = new Color(98, 96, 132);
    static final Color RULE = new Color(234, 214, 164);
    static final Color GREEN = new Color(22, 146, 90);
    static final Color GOLD = new Color(255, 200, 48);
    static final Color POSITIVE_TEXT = new Color(0x2B6548);
    static final Color NEGATIVE_TEXT = new Color(0x973E3B);
    static final int GAME_LABEL_SIZE = 13;
    static final int GAME_BAR_CONTENT_HEIGHT = 51;
    static final int GAME_BUTTON_HEIGHT = 38;
    private static final Color CREAM_BUTTON = new Color(255, 238, 196);

    private CampusStyle() {
    }

    static Border gameBarBorder(boolean aboveBoard) {
        Border rule = BorderFactory.createMatteBorder(aboveBoard ? 0 : 1, 0, aboveBoard ? 1 : 0, 0, RULE);
        return BorderFactory.createCompoundBorder(rule, BorderFactory.createEmptyBorder(8, 16, 8, 16));
    }

    static JLabel label(String text, int size, int weight, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(font(weight, size));
        label.setForeground(color);
        return label;
    }

    static Font font(int weight, int size) {
        return new Font(Font.SANS_SERIF, weight, Math.max(12, size));
    }

    static JPanel row(int gap, Component... components) {
        JPanel row = new JPanel(new GridLayout(1, 0, gap, 0));
        row.setOpaque(false);
        for (Component component : components) {
            row.add(component);
        }
        return row;
    }

    static JButton button(String text, boolean primary, ActionListener listener) {
        JButton button = new JButton(text);
        styleButton(button, primary, 44);
        if (listener != null) {
            button.addActionListener(listener);
        }
        return button;
    }

    static void styleButton(JButton button, boolean primary, int height) {
        useReadableButtonLabel(button);
        button.setOpaque(true);
        button.setRolloverEnabled(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setFocusPainted(false);

        button.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(INK, 2),
                BorderFactory.createEmptyBorder(3, 4, 3, 4)));
        button.setPreferredSize(new Dimension(Math.max(105, buttonWidth(button, button.getText())), height));
        button.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent event) {
                applyButtonColors(button, primary);
            }

            @Override
            public void focusLost(java.awt.event.FocusEvent event) {
                applyButtonColors(button, primary);
            }
        });
        button.addChangeListener(event -> applyButtonColors(button, primary));
        applyButtonColors(button, primary);
        button.getInputMap().put(KeyStroke.getKeyStroke("pressed ENTER"), "pressed");
        button.getInputMap().put(KeyStroke.getKeyStroke("released ENTER"), "released");
    }

    static int buttonWidth(JButton button, String text) {
        Insets insets = button.getInsets();
        return button.getFontMetrics(button.getFont()).stringWidth(text) + insets.left + insets.right + 20;
    }

    static void useReadableButtonLabel(JButton button) {
        button.setFont(font(Font.BOLD, 15));
        button.setUI(new BasicButtonUI() {
            @Override
            protected void paintText(Graphics graphics, JComponent component, Rectangle textBounds, String text) {
                Graphics2D g = (Graphics2D) graphics.create();
                try {
                    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    g.setColor(button.isEnabled() ? button.getForeground() : MUTED);
                    int offset = getTextShiftOffset();
                    BasicGraphicsUtils.drawStringUnderlineCharAt(g, text, button.getDisplayedMnemonicIndex(),
                            textBounds.x + offset, textBounds.y + offset + g.getFontMetrics().getAscent());
                } finally {
                    g.dispose();
                }
            }
        });
    }

    private static void applyButtonColors(AbstractButton button, boolean primary) {
        boolean chosen = !primary && button.isSelected();
        Color background = !button.isEnabled() ? PAPER.darker() : primary ? RED : chosen ? GOLD : CREAM_BUTTON;
        if (button.isEnabled() && button.getModel().isArmed() && button.getModel().isPressed()) {
            background = primary ? new Color(160, 22, 54) : chosen ? new Color(226, 166, 20) : new Color(236, 212, 160);
        } else if (button.isEnabled() && (button.getModel().isRollover() || button.hasFocus())) {
            background = primary ? new Color(255, 78, 90) : chosen ? new Color(255, 218, 96) : new Color(255, 250, 228);
        }
        button.setBackground(background);
        button.setForeground(primary ? Color.WHITE : INK);
    }

    static void bind(JComponent component, int condition, String key, String name, Runnable action) {
        component.getInputMap(condition).put(KeyStroke.getKeyStroke(key), name);
        component.getActionMap().put(name, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                action.run();
            }
        });
    }
}
