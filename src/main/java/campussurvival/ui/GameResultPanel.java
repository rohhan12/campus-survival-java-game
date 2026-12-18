package campussurvival.ui;

import campussurvival.model.Course;
import campussurvival.model.Game;
import campussurvival.model.GameStatus;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionListener;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/** Presents the finished semester as a notebook report or graduation diploma. */
public class GameResultPanel extends SceneScreen {
    private static final Color REPORT_MUTED = new Color(0x525570);
    private static final int DIPLOMA_COURSE_START = 98;
    private static final int DIPLOMA_COURSE_WIDTH = 34;
    private static final int DIPLOMA_COURSE_GAP = 3;
    private final PixelButtons.Button retryButton;
    private final PixelButtons.Button menuButton;

    private boolean won;
    private String reason = "";
    private int credits;
    private final int required = Game.GRADUATION_CREDITS;
    private final List<String[]> courses = new ArrayList<>();
    private int passed;
    private String time = "00:00";
    private String difficulty = "Normal";
    private String pickups = "0 / 0";

    public GameResultPanel(ActionListener retryListener, ActionListener menuListener) {
        setScene(Scene.LOSS);
        retryButton = new PixelButtons.Button("Try Again", PixelButtons.Look.PRIMARY, retryListener);
        menuButton = new PixelButtons.Button("Main Menu", PixelButtons.Look.CREAM, menuListener);
        add(retryButton);
        add(menuButton);
    }

    /** Fills the screen from the finished run. */
    public void setResult(Game game) {
        won = game.getStatus() == GameStatus.WIN;
        reason = won ? "" : game.getLoseReason() == null ? "" : game.getLoseReason();
        credits = game.getStudent().getCredits();
        courses.clear();
        for (Course course : game.getCourses()) {
            boolean ok = course.isPassed();
            boolean failed = !ok && course.getAttempts() > 0;
            courses.add(new String[] {course.getCode(), ok ? "PASSED" : failed ? "FAILED" : "NOT TAKEN"});
        }
        passed = game.getPassedCourseCount();
        time = game.getFormattedElapsedTime();
        difficulty = game.getDifficulty().getDisplayName();
        int total = game.getTotalInitialRewards();
        pickups = (total - game.getRewards().size()) + " / " + total;
        retryButton.setText(won ? "Play Again" : "Try Again");
        setScene(won ? Scene.GRADUATION : Scene.LOSS);
        revalidate();
        repaint();
    }

    void focusRetry() {
        retryButton.requestFocusInWindow();
    }

    // ------------------------------------------------------------------ layout

    private record Layout(int cx, int cardX, int cardY, int cardW, int cardH, int btnY, int btnH, int footY, int studentCx) {
    }

    private Layout layout(int vw, int vh) {
        if (won) {
            int cardW = 216;
            int cardH = 62;
            int btnH = 18;
            int btnY = vh - 8 - btnH;
            int cardY = btnY - 4 - cardH;
            int footY = cardY - 3;
            return new Layout(vw / 2, (vw - cardW) / 2, cardY, cardW, cardH, btnY, btnH, footY, vw / 2);
        }
        int cardW = 204;
        int cardH = 138;
        int btnH = 17;
        int blockH = cardH + 5 + btnH;
        int titleBottom = 52;
        int top = Math.max(titleBottom + 4, titleBottom + (vh - titleBottom - blockH - 4) / 2);
        int cardX = Math.max(6, (vw - (cardW + 6 + 96)) / 2);
        int footY = vh - 10;
        return new Layout(vw / 2, cardX, top, cardW, cardH, top + cardH + 5, btnH, footY,
                cardX + cardW + 6 + 48);
    }

    @Override
    void layoutControls(int vw, int vh) {
        Layout l = layout(vw, vh);
        if (won) {
            int w = 104;
            place(retryButton, l.cx - w - 2, l.btnY, w, l.btnH);
            place(menuButton, l.cx + 2, l.btnY, w, l.btnH);
        } else {
            int w = (l.cardW - 2) / 2;
            place(retryButton, l.cardX, l.btnY, w, l.btnH);
            place(menuButton, l.cardX + w + 2, l.btnY, l.cardW - w - 2, l.btnH);
        }
    }

    @Override
    boolean showIdleStudent() {
        return false;
    }

    @Override
    void paintDynamic(Pix p, int vw, int vh, double t) {
        Layout l = layout(vw, vh);
        if (won) {
            graduationDynamic(p, l, t);
        } else {
            drawCharacter(p, false, l.studentCx, l.footY, 48, 0);
            reportCard(p, l);
        }
        drawHeading(p, l.cx);
    }

    private void drawHeading(Pix p, int center) {
        String title = won ? "Graduated!" : "Game Over";
        int x = center - PixText.titleWidth(title, 3, 3) / 2;
        int y = 12;
        if (won) {
            PixText.titleWord(p, title, x, y, 3, 3, -1, new Color(0xFFF08C), new Color(0xFFA81C),
                    Art.INK, new Color(0xB4501C));
            Scenery.ribbon(p, center, y + 29, "Class of Campus Survival", new Color(0x2C54C0),
                    new Color(0x5C84F0), new Color(0x1C3488), Art.GOLD, Art.CREAM);
        } else {
            PixText.titleWord(p, title, x, y, 3, 3, -1, new Color(0xFF8A80), new Color(0xC21E48),
                    Art.INK, new Color(0x5E1030));
            Scenery.ribbon(p, center, y + 28, "Better luck next semester!", new Color(0x7A1A40),
                    new Color(0xA82858), new Color(0x4C0E2C), new Color(0xB89040), Art.CREAM);
        }
    }

    // ------------------------------------------------------------------ report sheet (loss)

    private void reportCard(Pix p, Layout l) {
        int x = l.cardX;
        int y = l.cardY;
        int w = l.cardW;
        int h = l.cardH;
        p.rect(x + 3, y + 3, w, h, Pix.alpha(Art.INK_DEEP, 130));
        p.rect(x, y, w, h, Art.INK);
        p.rect(x + 1, y + 1, w - 2, h - 2, new Color(0xFFF8E4));
        // Keep the notebook details and put the rules between rows.
        Color rule = new Color(0xE8DDC5);
        p.hline(x + 20, y + 34, w - 30, rule);
        for (int row : new int[] {89, 103, 117}) {
            p.hline(x + 20, y + row, 99, rule);
        }
        p.vline(x + 124, y + 79, h - 88, rule);
        p.vline(x + 14, y + 1, h - 2, new Color(0xF0A0A8));
        for (int hy = y + 14; hy < y + h - 8; hy += 34) {
            p.disc(x + 6, hy, 2, Art.INK);
            p.px(x + 5, hy - 1, new Color(0x6A6E9E));
        }
        progressBar(p, x + 20, y + 67, 112, 5, credits, required, Art.RED);
        int sx = x + w - 26;
        int sy = y + 51;
        ring(p, sx, sy, 15, 2, new Color(214, 34, 60, 230));
        PixText.centered(p, "F", sx + 1, sy - 6, 2, new Color(214, 34, 60));

    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        int scale = pixelScale();
        Layout layout = layout((getWidth() + scale - 1) / scale, (getHeight() + scale - 1) / scale);
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.scale(scale, scale);
            g.translate(layout.cardX, layout.cardY);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            if (won) {
                drawDiplomaText(g, layout.cardW);
            } else {
                drawReportText(g);
            }
        } finally {
            g.dispose();
        }
    }

    private void drawReportText(Graphics2D g) {
        int left = 20;
        reportText(g, "Semester Report", left, 17, 11, Font.BOLD, Art.INK);
        String message = reason.isEmpty() ? "The semester ended." : reason;
        reportText(g, message, left, 28, 8.5f, Font.BOLD, Art.RED_DK);
        reportText(g, "Credits earned", left, 46, 8, Font.PLAIN, REPORT_MUTED);
        String total = Integer.toString(credits);
        reportText(g, total, left, 63, 18, Font.BOLD, credits < 0 ? Art.RED_DK : Art.INK);
        float nextX = left + (float) g.getFontMetrics().getStringBounds(total, g).getWidth() + 4;
        reportText(g, "/ " + required, nextX, 63, 9, Font.PLAIN, Art.INK);

        reportText(g, "Core courses", left, 85, 8.5f, Font.BOLD, Art.INK);
        reportText(g, passed + " / " + courses.size(), 98, 85, 8, Font.BOLD, Art.INK);
        int rowY = 99;
        for (String[] course : courses) {
            reportText(g, course[0], left, rowY, 8, Font.BOLD, Art.INK);
            Color color = switch (course[1]) {
                case "PASSED" -> Art.GREEN_DK;
                case "FAILED" -> Art.RED_DK;
                default -> REPORT_MUTED;
            };
            String status = switch (course[1]) {
                case "PASSED" -> "Passed";
                case "FAILED" -> "Failed";
                default -> "Not attempted";
            };
            reportText(g, status, 69, rowY, 7.5f, Font.PLAIN, color);
            rowY += 14;
        }
        drawStat(g, 134, 84, "Time", time);
        drawStat(g, 134, 102, "Difficulty", difficulty);
        drawStat(g, 134, 120, "Pickups", pickups);
    }

    private static void drawStat(Graphics2D g, int x, int y, String label, String value) {
        reportText(g, label, x, y, 7.5f, Font.PLAIN, REPORT_MUTED);
        reportText(g, value, x, y + 9, 8.5f, Font.BOLD, Art.INK);
    }

    private static void reportText(Graphics2D g, String text, float x, int y, float size, int weight, Color color) {
        g.setFont(CampusStyle.font(weight, 12).deriveFont(size));
        g.setColor(color);
        g.drawString(text, x, y);
    }

    private static void progressBar(Pix p, int x, int y, int w, int h, int value, int max, Color fill) {
        p.rect(x, y, w, h, Art.INK);
        p.rect(x + 1, y + 1, w - 2, h - 2, new Color(0xE0D2B0));
        int cells = (w - 2) / 4;
        int filled = Math.max(0, Math.min(cells, (int) Math.round(cells * (value / (double) max))));
        for (int i = 0; i < filled; i++) {
            p.rect(x + 1 + i * 4, y + 1, 3, h - 2, fill);
            p.px(x + 1 + i * 4, y + 1, Pix.shade(fill, 0.4));
        }
    }

    private static void ring(Pix p, int cx, int cy, int r, int thick, Color c) {
        for (int dy = -r; dy <= r; dy++) {
            for (int dx = -r; dx <= r; dx++) {
                double d = Math.sqrt(dx * dx + dy * dy);
                if (d <= r + 0.3 && d >= r - thick) {
                    p.px(cx + dx, cy + dy, c);
                }
            }
        }
    }

    // ------------------------------------------------------------------ graduation

    private void graduationDynamic(Pix p, Layout l, double t) {
        BufferedImage trophy = Art.trophy(29);
        p.draw(trophy, l.cx - 92 - trophy.getWidth() / 2, l.footY - trophy.getHeight());
        p.draw(trophy, l.cx + 92 - trophy.getWidth() / 2, l.footY - trophy.getHeight());
        int hop = t < 2.4 ? (int) Math.round(Math.abs(Math.sin(t * 3)) * 4) : 0;
        drawCharacter(p, false, l.cx, l.footY, 48, hop);
        diploma(p, l, t);
    }

    private void diploma(Pix p, Layout l, double t) {
        int x = l.cardX;
        int y = l.cardY;
        int w = l.cardW;
        int h = l.cardH;
        Color parch = new Color(0xFBEBBE);
        Color parchDk = new Color(0xE6CC8A);
        p.rect(x + 3, y + 3, w, h, Pix.alpha(Art.INK_DEEP, 90));
        // rolled ends
        for (int side = 0; side < 2; side++) {
            int rx = side == 0 ? x - 7 : x + w - 1;
            p.rect(rx, y - 2, 8, h + 4, Art.INK);
            p.rect(rx + 1, y - 1, 6, h + 2, parch);
            p.rect(rx + 1, y - 1, 2, h + 2, Art.PAPER);
            p.rect(rx + 5, y - 1, 2, h + 2, parchDk);
        }
        p.rect(x, y, w, h, Art.INK);
        p.rect(x + 1, y + 1, w - 2, h - 2, parch);
        p.rect(x + 2, y + 2, w - 4, h - 4, Art.GOLD_DK);
        p.rect(x + 3, y + 3, w - 6, h - 6, parch);
        p.dither(x + 3, y + h - 5, w - 6, 2, parchDk);

        star(p, x + w / 2 - 72, y + 9, Art.GOLD_DK);
        star(p, x + w / 2 + 72, y + 9, Art.GOLD_DK);
        // course tiles
        for (int i = 0; i < courses.size() && i < 3; i++) {
            String[] course = courses.get(i);
            int tile = DIPLOMA_COURSE_WIDTH;
            int cxx = x + DIPLOMA_COURSE_START + i * (tile + DIPLOMA_COURSE_GAP);
            boolean ok = course[1].equals("PASSED");
            p.rect(cxx, y + 15, tile, 25, Art.INK);
            p.rect(cxx + 1, y + 16, tile - 2, 23, new Color(0xFFF6D8));
            p.rect(cxx + 1, y + 35, tile - 2, 4, ok ? Art.GREEN : new Color(0xB8A888));
            if (ok) {
                tick(p, cxx + tile / 2 - 2, y + 35);
            }
        }
        // wax seal
        int sx = x + w - 20;
        int sealY = y + h - 12;
        p.rect(sx - 5, sealY, 4, 12, Art.RED_DK);
        p.rect(sx + 2, sealY, 4, 12, Art.RED);
        p.disc(sx, sealY - 3, 8, Art.INK);
        p.disc(sx, sealY - 3, 7, Art.RED);
        p.disc(sx - 1, sealY - 4, 4, Art.RED_HI);
        star(p, sx, sealY - 3, Art.GOLD_HI);
        if (t % 2 < 0.4) {
            PixText.sparkle(p, sx + 4, sealY - 8, 2, Color.WHITE);
        }
    }

    private void drawDiplomaText(Graphics2D g, int width) {
        centerDiplomaText(g, "Diploma of Survival", width / 2, 12, 10.5f, Font.BOLD, Art.RED_DK);
        int creditX = 9;
        reportText(g, "Credits earned", creditX, 25, 8, Font.PLAIN, REPORT_MUTED);
        String total = Integer.toString(credits);
        reportText(g, total, creditX, 39, 17, Font.BOLD, Art.INK);
        float targetX = creditX + (float) g.getFontMetrics().getStringBounds(total, g).getWidth() + 4;
        reportText(g, "/ " + required, targetX, 39, 9, Font.PLAIN, Art.INK);

        for (int i = 0; i < courses.size() && i < 3; i++) {
            int center = DIPLOMA_COURSE_START + i * (DIPLOMA_COURSE_WIDTH + DIPLOMA_COURSE_GAP)
                    + DIPLOMA_COURSE_WIDTH / 2;
            String code = courses.get(i)[0];
            int separator = code.indexOf(' ');
            centerDiplomaText(g, code.substring(0, separator), center, 24, 7, Font.PLAIN, REPORT_MUTED);
            centerDiplomaText(g, code.substring(separator + 1), center, 33, 9.5f, Font.BOLD, Art.INK);
        }
        drawStat(g, 9, 48, "Time", time);
        drawStat(g, 61, 48, "Difficulty", difficulty);
        drawStat(g, 137, 48, "Pickups", pickups);
    }

    private static void centerDiplomaText(Graphics2D g, String text, int center, int baseline,
            float size, int weight, Color color) {
        g.setFont(CampusStyle.font(weight, 12).deriveFont(size));
        float left = center - (float) g.getFontMetrics().getStringBounds(text, g).getWidth() / 2;
        g.setColor(color);
        g.drawString(text, left, baseline);
    }

    private static void star(Pix p, int cx, int cy, Color c) {
        p.px(cx, cy - 2, c);
        p.rect(cx - 1, cy - 1, 3, 1, c);
        p.rect(cx - 2, cy, 5, 1, c);
        p.rect(cx - 1, cy + 1, 3, 1, c);
        p.px(cx - 2, cy + 2, c);
        p.px(cx + 2, cy + 2, c);
    }

    private static void tick(Pix p, int x, int y) {
        p.px(x, y + 1, Color.WHITE);
        p.px(x + 1, y + 2, Color.WHITE);
        p.px(x + 2, y + 1, Color.WHITE);
        p.px(x + 3, y, Color.WHITE);
    }
}
