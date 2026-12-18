package campussurvival.ui;

import campussurvival.model.HighScoreManager;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ActionListener;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComponent;

/** Honours board listing the fastest graduations. */
public class HighScorePanel extends SceneScreen {
    private static final int BOARD_W = 204;
    private static final int BOARD_H = 118;
    private static final int BUTTON_H = 18;

    private final HighScoreManager highScoreManager;
    private final PixelButtons.Button backButton;
    private final List<String> times = new ArrayList<>();

    public HighScorePanel(HighScoreManager highScoreManager, ActionListener backListener) {
        this.highScoreManager = highScoreManager;
        backButton = new PixelButtons.Button("Back", PixelButtons.Look.PRIMARY, backListener);
        add(backButton);
        CampusStyle.bind(this, JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT, "ESCAPE", "back-to-menu",
                () -> backButton.doClick(0));
        refreshScores();
    }

    /** Reloads saved times in rank order. */
    public void refreshScores() {
        times.clear();
        for (int seconds : highScoreManager.loadScores()) {
            times.add(highScoreManager.formatTime(seconds));
        }
        repaint();
    }

    void focusBack() {
        backButton.requestFocusInWindow();
    }

    // ------------------------------------------------------------------ layout

    private record Layout(int cx, int boardX, int boardY, int btnY, int floorY) {
    }

    private static Layout layout(int vw, int vh) {
        int btnY = vh - 12 - BUTTON_H;
        int boardY = Math.max(56, btnY - 6 - BOARD_H);
        return new Layout(vw / 2, (vw - BOARD_W) / 2, boardY, btnY, boardY + BOARD_H + 2);
    }

    @Override
    void layoutControls(int vw, int vh) {
        Layout l = layout(vw, vh);
        place(backButton, l.cx - 40, l.btnY, 80, BUTTON_H);
    }

    // The trophies and frame belong to the leaderboard foreground.

    private static void pedestal(Pix p, int x, int y, BufferedImage trophy) {
        p.draw(trophy, x + (24 - trophy.getWidth()) / 2 + 1, y - trophy.getHeight() + 6);
        p.rect(x, y + 6, 26, 26, Art.INK);
        p.rect(x + 1, y + 7, 24, 24, Art.STONE);
        p.rect(x + 1, y + 7, 24, 3, Art.STONE_HI);
        p.rect(x + 20, y + 10, 5, 21, Art.STONE_MID);
        p.rect(x - 2, y + 4, 30, 4, Art.INK);
        p.rect(x - 1, y + 5, 28, 2, Art.STONE_HI);
        p.rect(x + 8, y + 16, 10, 6, Art.GOLD_DK);
        p.rect(x + 9, y + 17, 8, 4, Art.GOLD);
    }

    private static void board(Pix p, Layout l) {
        int x = l.boardX;
        int y = l.boardY;
        p.rect(x + 3, y + 3, BOARD_W, BOARD_H, Pix.alpha(Art.INK_DEEP, 110));
        p.rect(x, y, BOARD_W, BOARD_H, Art.INK);
        p.rect(x + 1, y + 1, BOARD_W - 2, BOARD_H - 2, new Color(0x8A4C26));
        p.rect(x + 1, y + 1, BOARD_W - 2, 2, new Color(0xC47A3C));
        p.rect(x + 3, y + 3, BOARD_W - 6, BOARD_H - 6, Art.GOLD_DK);
        p.rect(x + 4, y + 4, BOARD_W - 8, BOARD_H - 8, Art.GOLD);
        p.rect(x + 5, y + 5, BOARD_W - 10, BOARD_H - 10, new Color(0x16423A));
        p.dither(x + 5, y + 5, BOARD_W - 10, BOARD_H - 10, new Color(0x1A4A40));
        p.rect(x + 5, y + 5, BOARD_W - 10, 1, new Color(0x0E2E28));
        for (int c = 0; c < 4; c++) {
            int cx = c % 2 == 0 ? x + 3 : x + BOARD_W - 6;
            int cy = c < 2 ? y + 3 : y + BOARD_H - 6;
            p.rect(cx, cy, 3, 3, Art.GOLD_HI);
        }
    }

    // ------------------------------------------------------------------ animation

    @Override
    void paintDynamic(Pix p, int vw, int vh, double t) {
        Layout l = layout(vw, vh);
        drawHeading(p, l);
        pedestal(p, l.boardX - 27, l.floorY - 30, Art.trophy(26));
        pedestal(p, l.boardX + BOARD_W + 3, l.floorY - 30, Art.trophy(26));
        board(p, l);
        if (times.isEmpty()) {
            emptyState(p, l, t);
        } else {
            leaderboard(p, l, t);
        }
        // pedestal glints
        if (t % 2.4 < 0.4) {
            PixText.sparkle(p, l.boardX - 20, l.floorY - 52, 2, Color.WHITE);
        } else if (t % 2.4 > 1.2 && t % 2.4 < 1.6) {
            PixText.sparkle(p, l.boardX + BOARD_W + 16, l.floorY - 52, 2, Color.WHITE);
        }
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        int scale = pixelScale();
        Layout l = layout((getWidth() + scale - 1) / scale, (getHeight() + scale - 1) / scale);
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            // Draw the original score glyphs at an intermediate whole-pixel size.
            int digitScale = scale + scale / 2;
            int right = (l.boardX + BOARD_W - 16) * scale;
            int inset = (15 * scale - PixelFont.height(digitScale)) / 2;
            for (int i = 0; i < times.size() && i < 5; i++) {
                String time = times.get(i);
                int left = right - PixelFont.labelWidth(time, digitScale, false, 0);
                int top = (l.boardY + 22 + i * 17) * scale + inset;
                PixelFont.drawLabel(g, time, left, top, digitScale, false, 0, i == 0 ? Art.GOLD_HI : Art.CREAM);
            }
        } finally {
            g.dispose();
        }
    }

    private static void drawHeading(Pix p, Layout layout) {
        String title = "High Scores";
        boolean compact = layout.boardY < 75;
        int size = compact ? 2 : 3;
        BufferedImage cap = Art.gradCap(compact ? 22 : 30);
        int capY = 14;
        int y = capY + cap.getHeight() - 6;
        int x = layout.cx - PixText.titleWidth(title, size, 3) / 2;
        PixText.titleWord(p, title, x, y, size, 3, -1, new Color(0xFFF08C), new Color(0xFFA81C),
                Art.INK, new Color(0x9C4818));
        int firstLetterCenter = x + PixText.titleWidth("H", size, 3) / 2;
        p.draw(cap, firstLetterCenter - cap.getWidth() / 2, capY);
        int ribbonY = y + PixText.height(size) + size + 5;
        Scenery.ribbon(p, layout.cx, ribbonY, "Campus Hall of Fame",
                Art.RED, Art.RED_HI, Art.RED_DK, Art.GOLD, Art.CREAM);
    }

    private void leaderboard(Pix p, Layout l, double t) {
        int x = l.boardX + 10;
        int y = l.boardY + 9;
        int w = BOARD_W - 20;
        PixText.draw(p, "RANK", x + 4, y, 1, new Color(0xB8E0C8));
        PixText.right(p, "FASTEST GRADUATION", x + w - 6, y, 1, new Color(0xB8E0C8));
        p.hline(x, y + 9, w, Art.GOLD_DK);
        for (int i = 0; i < times.size() && i < 5; i++) {
            int ry = y + 13 + i * 17;
            boolean first = i == 0;
            p.rect(x, ry, w, 15, first ? new Color(0x6E5A1C) : new Color(0x1E5248));
            p.rect(x, ry, w, 1, first ? Art.GOLD : new Color(0x2E6A5C));
            p.rect(x, ry + 14, w, 1, new Color(0x0E2E28));
            medal(p, x + 8, ry + 7, i + 1, t);
            PixText.draw(p, ordinal(i + 1), x + 24, ry + 4, 1, first ? Art.GOLD_HI : Art.CREAM);
        }
    }

    private static String ordinal(int n) {
        return switch (n) {
            case 1 -> "1ST";
            case 2 -> "2ND";
            case 3 -> "3RD";
            default -> n + "TH";
        };
    }

    private static void medal(Pix p, int cx, int cy, int rank, double t) {
        Color body = rank == 1 ? Art.GOLD : rank == 2 ? new Color(0xD0D8EC) : rank == 3 ? new Color(0xD08A50)
                : new Color(0x3C5C9C);
        Color rim = rank == 1 ? Art.GOLD_DK : rank == 2 ? new Color(0x8E98C0) : rank == 3 ? new Color(0x8A4E22)
                : Art.INK;
        if (rank <= 3) {
            p.rect(cx - 4, cy - 8, 3, 5, Art.RED);
            p.rect(cx + 1, cy - 8, 3, 5, Art.BLUE);
        }
        p.disc(cx, cy, 6, Art.INK);
        p.disc(cx, cy, 5, rim);
        p.disc(cx, cy, 4, body);
        p.px(cx - 2, cy - 2, Pix.shade(body, 0.6));
        PixText.draw(p, Integer.toString(rank), cx - 2, cy - 3, 1, rank <= 3 ? Art.INK : Art.CREAM);
        if (rank == 1 && t % 3 > 1.5 && t % 3 < 1.8) {
            PixText.sparkle(p, cx + 4, cy - 4, 2, Color.WHITE);
        }
    }

    private void emptyState(Pix p, Layout l, double t) {
        int cx = l.cx;
        int y = l.boardY + 12;
        // three ghost medals for first, second and third
        Color[] fill = {new Color(0x6E5A1C), new Color(0x4A5A6E), new Color(0x5E4026)};
        Color[] rim = {Art.GOLD_DK, new Color(0x8E98C0), new Color(0x8A4E22)};
        String[] label = {"1ST", "2ND", "3RD"};
        for (int i = 0; i < 3; i++) {
            int mx = cx - 44 + i * 44;
            int bob = (int) Math.round(Math.sin(t * 2 + i) * 1);
            p.disc(mx, y + 12 + bob, 11, new Color(0x0E2E28));
            p.disc(mx, y + 12 + bob, 10, rim[i]);
            p.disc(mx, y + 12 + bob, 8, fill[i]);
            PixText.centered(p, "?", mx + 1, y + 9 + bob, 1, rim[i]);
            PixText.centered(p, label[i], mx, y + 27, 1, new Color(0xB8E0C8));
        }
        p.hline(l.boardX + 14, y + 38, BOARD_W - 28, Art.GOLD_DK);
        PixText.centered(p, "NO GRADUATIONS RECORDED YET.", cx, y + 46, 1, Art.GOLD_HI);
        int ly = y + 60;
        for (String line : PixText.wrap("COMPLETE YOUR FIRST SEMESTER TO CLAIM A PLACE ON THE BOARD!", 1,
                BOARD_W - 36)) {
            PixText.centered(p, line, cx, ly, 1, Art.CREAM);
            ly += 9;
        }
    }
}
