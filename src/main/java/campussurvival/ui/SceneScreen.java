package campussurvival.ui;

import campussurvival.model.Direction;
import java.awt.AlphaComposite;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.HierarchyEvent;
import java.awt.image.BufferedImage;
import javax.swing.JComponent;
import javax.swing.Timer;

/** Draws the illustrated controls over the existing campus backdrop. */
abstract class SceneScreen extends CampusBackdrop {
    private final CampusSprites sprites = new CampusSprites();
    private final Timer timer = new Timer(33, event -> repaint());
    private long shownAt;
    private BufferedImage foreground;
    private int pixelScale = 3;

    SceneScreen() {
        setLayout(null);
        addHierarchyListener(event -> {
            if ((event.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) == 0) {
                return;
            }
            if (isShowing()) {
                shownAt = System.nanoTime();
                timer.restart();
            } else {
                timer.stop();
            }
        });
    }

    abstract void layoutControls(int width, int height);

    abstract void paintDynamic(Pix pixels, int width, int height, double seconds);

    final int pixelScale() {
        return pixelScale;
    }

    final void place(JComponent component, int x, int y, int width, int height) {
        component.setBounds(x * pixelScale, y * pixelScale, width * pixelScale, height * pixelScale);
        if (component instanceof PixelButtons.Control control) {
            control.setPixelScale(pixelScale);
        }
    }

    final void drawCharacter(Pix p, boolean professor, int centerX, int footY, int size, int hop) {
        BufferedImage frame = sprites.person(professor, Direction.DOWN, 0);
        p.ellipse(centerX, footY, 15, 2, Pix.alpha(Art.INK_DEEP, 90));
        p.g.drawImage(frame, centerX - size / 2, footY - size * 11 / 12 - hop, size, size, null);
    }

    @Override
    public void doLayout() {
        pixelScale = Math.max(2, Math.min(getWidth() / 300, getHeight() / 222));
        if (getWidth() > 0 && getHeight() > 0) {
            layoutControls(virtualWidth(), virtualHeight());
        }
    }

    private int virtualWidth() {
        return (getWidth() + pixelScale - 1) / pixelScale;
    }

    private int virtualHeight() {
        return (getHeight() + pixelScale - 1) / pixelScale;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        int width = virtualWidth();
        int height = virtualHeight();
        if (width <= 0 || height <= 0) {
            return;
        }
        if (foreground == null || foreground.getWidth() != width || foreground.getHeight() != height) {
            foreground = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        }
        Pix pixels = new Pix(foreground);
        try {
            pixels.g.setComposite(AlphaComposite.Clear);
            pixels.g.fillRect(0, 0, width, height);
            pixels.g.setComposite(AlphaComposite.SrcOver);
            double seconds = shownAt == 0 ? 0.5 : (System.nanoTime() - shownAt) / 1_000_000_000.0;
            paintDynamic(pixels, width, height, seconds);
        } finally {
            pixels.dispose();
        }

        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(foreground, 0, 0, width * pixelScale, height * pixelScale, null);
        } finally {
            g.dispose();
        }
    }

    @Override
    public void removeNotify() {
        timer.stop();
        super.removeNotify();
    }
}
