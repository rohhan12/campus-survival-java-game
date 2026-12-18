package campussurvival.ui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.ActionListener;
import javax.swing.AbstractButton;
import javax.swing.JButton;
import javax.swing.JToggleButton;
import javax.swing.KeyStroke;

/** Swing controls with plain rectangular faces and bitmap labels. */
final class PixelButtons {
    enum Look { PRIMARY, CREAM, CHIP, PLAY, PLATE }

    /** Implemented by controls that need to know the screen's pixel scale. */
    interface Control {
        void setPixelScale(int scale);
    }

    private PixelButtons() {
    }

    static final class Button extends JButton implements Control {
        private final Look look;
        private int pixelScale = 3;

        Button(String text, Look look, ActionListener listener) {
            super(text);
            this.look = look;
            setup(this);
            if (listener != null) {
                addActionListener(listener);
            }
        }

        @Override
        public void setPixelScale(int scale) {
            pixelScale = scale;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            paintButton(graphics, this, look, pixelScale);
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(40 * pixelScale, 14 * pixelScale);
        }
    }

    static final class Toggle extends JToggleButton implements Control {
        private int pixelScale = 3;

        Toggle(String text) {
            super(text);
            setup(this);
        }

        @Override
        public void setPixelScale(int scale) {
            pixelScale = scale;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            paintButton(graphics, this, Look.CHIP, pixelScale);
        }
    }

    private static void setup(AbstractButton button) {
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setRolloverEnabled(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.getInputMap().put(KeyStroke.getKeyStroke("pressed ENTER"), "pressed");
        button.getInputMap().put(KeyStroke.getKeyStroke("released ENTER"), "released");
        button.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent event) {
                button.repaint();
            }

            @Override
            public void focusLost(java.awt.event.FocusEvent event) {
                button.repaint();
            }
        });
    }

    private static void paintButton(Graphics graphics, AbstractButton button, Look look, int scale) {
        int width = button.getWidth();
        int height = button.getHeight();
        if (width <= 2 * scale || height <= 2 * scale) {
            return;
        }
        Color fill = switch (look) {
            case PLAY, PRIMARY -> Art.RED;
            case CREAM -> Art.CREAM;
            case CHIP -> button.isSelected() ? Art.GOLD : Art.NAVY;
            case PLATE -> Art.NAVY;
        };
        Color label = look == Look.CREAM || (look == Look.CHIP && button.isSelected()) ? Art.INK : Art.CREAM;
        if (!button.isEnabled() || (button.getModel().isArmed() && button.getModel().isPressed())) {
            fill = Pix.shade(fill, -0.18);
        } else if (button.hasFocus()) {
            if (look == Look.PLAY || look == Look.PRIMARY) {
                label = Color.WHITE;
            } else {
                fill = Pix.shade(fill, fill.equals(Art.CREAM) ? -0.11 : 0.16);
            }
        }

        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setColor(Art.INK);
            g.fillRect(0, 0, width, height);
            g.setColor(fill);
            g.fillRect(scale, scale, width - 2 * scale, height - 2 * scale);
            if (look == Look.PLAY || look == Look.PLATE || look == Look.CHIP) {
                drawMenuLabel(g, button.getText(), width, height, look, scale, label, fill);
            } else {
                boolean large = height / scale >= 23;
                int inset = (large ? 4 : 2) * scale;
                Rectangle area = new Rectangle(3 * scale, inset, width - 6 * scale, height - 2 * inset);
                PixelFont.drawButtonLabel(g, button.getText(), area, large ? scale * 2 : scale, label, fill);
            }
        } finally {
            g.dispose();
        }
    }

    private static void drawMenuLabel(Graphics2D g, String text, int width, int height, Look look, int scale,
            Color label, Color fill) {
        if (text == null || text.isEmpty()) {
            return;
        }
        int step = look == Look.PLAY ? 2 * scale : scale;
        int shadowOffset = look == Look.CHIP ? 0 : scale;
        int available = width - 4 * scale - shadowOffset;
        while (step > 1 && PixelFont.labelWidth(text, step, true, 0) > available) {
            step--;
        }
        int x = (width - PixelFont.labelWidth(text, step, true, 0)) / 2;
        int y = (height - PixelFont.height(step)) / 2;
        if (shadowOffset > 0) {
            Color shadow = PixelFont.mix(fill, Art.INK, 0.55);
            PixelFont.drawLabel(g, text, x + shadowOffset, y + shadowOffset, step, true, 0, shadow);
        }
        PixelFont.drawLabel(g, text, x, y, step, true, 0, label);
    }
}
