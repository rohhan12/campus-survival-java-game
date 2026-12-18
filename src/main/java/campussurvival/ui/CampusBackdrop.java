package campussurvival.ui;

import campussurvival.model.Direction;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.HierarchyEvent;
import java.awt.image.BufferedImage;
import javax.swing.JPanel;
import javax.swing.Timer;

/** Shared view of the campus entrance behind the menu, scores and transcripts. */
class CampusBackdrop extends JPanel {
    static final Color PAPER = new Color(255, 246, 220);
    static final Color INK = new Color(34, 36, 66);
    static final Color RED = new Color(222, 40, 64);

    enum Scene { DAY, LOSS, GRADUATION }

    private static final Color SKY = new Color(58, 146, 242);
    private static final Color CLOUD = new Color(255, 255, 250);
    private static final Color[] CONFETTI = {
        new Color(240, 60, 70), new Color(255, 206, 60), new Color(40, 190, 120), new Color(60, 150, 255), CLOUD
    };
    private static final double CELEBRATION_SECONDS = 1.8;

    private final CampusSprites sprites = new CampusSprites();
    private final Timer celebrationTimer;
    private long celebrationStarted;
    private Scene scene = Scene.DAY;
    private BufferedImage backdrop;
    private int backdropPath;

    CampusBackdrop() {
        setBackground(SKY);

        celebrationTimer = new Timer(30, event -> {
            if (celebrationElapsed() >= CELEBRATION_SECONDS) {
                ((Timer) event.getSource()).stop();
            }
            repaint();
        });
        addHierarchyListener(event -> {
            if ((event.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) == 0) {
                return;
            }
            updateCelebration();
        });
    }

    int footerHeight() {
        return 0;
    }

    boolean showIdleStudent() {
        return true;
    }

    final void setScene(Scene scene) {
        if (this.scene != scene) {
            this.scene = scene;
            backdrop = null;
            updateCelebration();
            repaint();
        }
    }

    private void updateCelebration() {
        if (scene == Scene.GRADUATION && isShowing()) {
            celebrationStarted = System.nanoTime();
            celebrationTimer.restart();
        } else {
            celebrationTimer.stop();
        }
    }

    private double celebrationElapsed() {
        return (System.nanoTime() - celebrationStarted) / 1_000_000_000.0;
    }

    @Override
    public void removeNotify() {
        celebrationTimer.stop();
        super.removeNotify();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) {
            return;
        }
        int path = pathTop();
        if (backdrop == null || backdrop.getWidth() != width || backdrop.getHeight() != height
                || backdropPath != path) {
            backdrop = drawCampus(width, height, path, scale());
            backdropPath = path;
        }
        graphics.drawImage(backdrop, 0, 0, null);

        if (scene != Scene.LOSS && showIdleStudent()) {
            int x = scene == Scene.GRADUATION ? width / 2 - 16 * scale() : width / 8;
            drawIdleStudent(graphics, x, path, scale());
        }
        if (celebrationTimer.isRunning()) {
            drawConfettiBurst(graphics, width, height, celebrationElapsed());
        }
    }

    @Override
    protected void paintChildren(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            super.paintChildren(g);
        } finally {
            g.dispose();
        }
    }

    private int scale() {
        return getWidth() >= 1350 && getHeight() >= 760 ? 3 : 2;
    }

    private int pathTop() {
        return getHeight() - footerHeight() - 32 * scale();
    }

    private BufferedImage drawCampus(int width, int height, int path, int scale) {
        int pixelSize = Math.max(2, Math.min(6, width / 300));
        int columns = (width + pixelSize - 1) / pixelSize;
        int rows = (height + pixelSize - 1) / pixelSize;
        int footerHeight = height - path - 32 * scale;
        int footerRows = (footerHeight + pixelSize - 1) / pixelSize;
        BufferedImage poster = CampusPoster.render(columns, rows, footerRows, scene);

        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(poster, 0, 0, columns * pixelSize, rows * pixelSize, null);
            if (scene == Scene.GRADUATION) {
                drawConfetti(g, width, path - 88 * scale);
            }
        } finally {
            g.dispose();
        }
        return image;
    }

    private void drawIdleStudent(Graphics graphics, int x, int path, int scale) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            int size = 32 * scale;
            g.drawImage(sprites.person(false, Direction.DOWN, 0), x, path - 2 * scale, size, size, null);
        } finally {
            g.dispose();
        }
    }

    private static void drawConfetti(Graphics2D g, int width, int lawn) {
        int[][] positions = {
            {6, 17}, {12, 34}, {18, 12}, {24, 23}, {29, 39}, {9, 58}, {21, 64},
            {71, 16}, {77, 28}, {82, 11}, {90, 37}, {94, 54}, {79, 56}, {88, 72}
        };
        for (int i = 0; i < positions.length; i++) {
            g.setColor(CONFETTI[i % CONFETTI.length]);
            g.fillRect(width * positions[i][0] / 100, lawn * positions[i][1] / 100,
                    i % 2 == 0 ? 5 : 3, i % 2 == 0 ? 3 : 7);
        }
    }

    private static void drawConfettiBurst(Graphics graphics, int width, int height, double elapsed) {
        for (int i = 0; i < 56; i++) {
            double time = elapsed - (i % 7) * 0.025;
            if (time < 0) {
                continue;
            }
            double sideways = (0.04 + (i * 13 % 18) / 100.0) * time;
            double rise = (0.35 + (i * 23 % 54) / 100.0) * time;
            double fall = 0.42 * time * time;
            int x = (int) (width * (i % 2 == 0 ? 0.08 + sideways : 0.92 - sideways));
            int y = (int) (height * (0.76 - rise + fall));
            graphics.setColor(CONFETTI[i % CONFETTI.length]);
            graphics.fillRect(x, y, i % 3 == 0 ? 5 : 3, i % 3 == 0 ? 3 : 6);
        }
    }
}
