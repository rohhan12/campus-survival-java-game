package campussurvival.ui;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Random;

/**
 * The hero illustration behind the landing screens: Graduation Hall on its hill, mountains behind,
 * the stone path and steps in front. It is plotted at a small "art" resolution in code, the way a
 * sprite would be drawn in Aseprite, and the caller scales it up with nearest-neighbour sampling so
 * every pixel stays crisp at any window size.
 */
final class CampusPoster {
    private static final Color STONE = new Color(238, 226, 186);
    private static final Color STONE_SHADE = new Color(212, 196, 150);
    private static final Color STONE_DARK = new Color(160, 140, 104);
    private static final Color ROOF = new Color(204, 38, 54);
    private static final Color ROOF_LIGHT = new Color(238, 78, 88);
    private static final Color ROOF_DARK = new Color(128, 20, 42);
    private static final Color GLASS = new Color(84, 148, 200);
    private static final Color GLASS_LIGHT = new Color(158, 208, 238);
    private static final Color GOLD = new Color(255, 200, 48);
    private static final Color GOLD_DARK = new Color(206, 128, 20);
    private static final Color INK = CampusBackdrop.INK;
    private static final Color SCHOOL_SIGN_RED = new Color(0xA6192E);

    private final int lw;
    private final int lh;
    private final int bottom;
    private final int groundY;
    private final int cx;
    private final CampusBackdrop.Scene scene;
    private final Random random = new Random(7);
    private Graphics2D g;

    private CampusPoster(int lw, int lh, int footer, CampusBackdrop.Scene scene) {
        this.lw = lw;
        this.lh = lh;
        this.scene = scene;
        this.bottom = lh - footer;
        this.cx = lw / 2;
        this.groundY = bottom - Math.max(36, Math.min(50, bottom * 20 / 100));
    }

    static BufferedImage render(int lw, int lh, int footer, CampusBackdrop.Scene scene) {
        return new CampusPoster(lw, lh, footer, scene).build();
    }

    // ------------------------------------------------------------------ moods

    /** Pulls every scenery colour toward the light of the moment. */
    private Color col(Color c) {
        return scene == CampusBackdrop.Scene.GRADUATION
                ? PixelFont.mix(c, new Color(255, 170, 90), 0.15) : c;
    }

    private void rect(Color c, int x, int y, int w, int h) {
        g.setColor(col(c));
        g.fillRect(x, y, w, h);
    }

    private void raw(Color c, int x, int y, int w, int h) {
        g.setColor(c);
        g.fillRect(x, y, w, h);
    }

    // ------------------------------------------------------------------ build

    private BufferedImage build() {
        BufferedImage image = new BufferedImage(lw, lh, BufferedImage.TYPE_INT_RGB);
        g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            drawSky(image);
            drawClouds();
            drawBirds();
            mountains(groundY - 6);
            int[][] flags = hall();
            grounds();
            lampsAndHedges();
            sideTrees();
            if (scene == CampusBackdrop.Scene.GRADUATION) {
                drawLampGlow();
            }
            drawFlags(flags);
            foreground();
        } finally {
            g.dispose();
        }
        return image;
    }

    private BufferedImage cloud(int w, boolean big) {
        int h = 15;
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        boolean sunset = scene == CampusBackdrop.Scene.GRADUATION;
        Color light = sunset ? new Color(255, 236, 226) : new Color(255, 255, 250);
        Color shade = sunset ? new Color(255, 190, 176) : new Color(186, 222, 252);
        int[][] puffs = big
            ? new int[][] {{w * 2 / 10, 9, 5}, {w * 4 / 10, 7, 7}, {w * 6 / 10, 8, 6}, {w * 8 / 10, 9, 5}}
            : new int[][] {{w * 3 / 10, 9, 5}, {w * 5 / 10, 7, 6}, {w * 7 / 10, 9, 5}};
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                boolean in = y >= 8 && y <= 11 && x > w / 10 && x < w * 9 / 10;
                for (int[] puff : puffs) {
                    int dx = x - puff[0];
                    int dy = y - puff[1];
                    in |= dx * dx + dy * dy <= puff[2] * puff[2];
                }
                if (in && y <= 12) {
                    image.setRGB(x, y, (y >= 10 ? shade : light).getRGB());
                }
            }
        }
        return image;
    }

    private void drawClouds() {
        g.drawImage(cloud(40, false), lw / 10, groundY * 22 / 100 + 6, null);
        g.drawImage(cloud(52, true), lw * 56 / 100, groundY * 12 / 100 + 6, null);
        g.drawImage(cloud(34, false), lw * 84 / 100, groundY * 34 / 100 + 6, null);
    }

    private void drawBirds() {
        int[][] flock = {{26, 22}, {30, 28}, {22, 30}};
        g.setColor(scene == CampusBackdrop.Scene.GRADUATION ? new Color(86, 64, 96) : INK);
        for (int i = 0; i < flock.length; i++) {
            int x = lw * flock[i][0] / 100 - 15;
            int y = flock[i][1];
            int[] wing = i == 1 ? new int[] {1, 0, 1, 0, 1} : new int[] {0, 1, 2, 1, 0};
            for (int col = 0; col < wing.length; col++) {
                g.fillRect(x + col, y + wing[col], 1, 1);
            }
        }
    }

    private void drawFlags(int[][] flags) {
        Color[] colours = {CampusBackdrop.RED, GOLD, CampusBackdrop.RED};
        for (int i = 0; i < flags.length; i++) {
            int x = flags[i][0];
            int y = flags[i][1];
            if (i > 0) {
                raw(new Color(60, 56, 80), x, y, 1, 12);
            }
            Color base = colours[i];
            for (int col = 0; col < 11; col++) {
                int wave = (int) Math.round(Math.sin(col * 0.8 + i) * (col / 5.0 + 0.4));
                Color stripe = col % 4 < 2 ? base : PixelFont.mix(base, Color.BLACK, 0.18);
                raw(stripe, x + 1 + col, y + wave + 1, 1, 6 - col / 3);
            }
        }
    }

    // ------------------------------------------------------------------ sky

    private void drawSky(BufferedImage image) {
        Color top;
        Color mid;
        Color low;
        switch (scene) {
            case GRADUATION -> {
                top = new Color(96, 122, 226);
                mid = new Color(255, 160, 140);
                low = new Color(255, 226, 150);
            }
            default -> {
                top = new Color(58, 146, 242);
                mid = new Color(122, 196, 250);
                low = new Color(206, 240, 255);
            }
        }
        int[][] bayer = {{0, 8, 2, 10}, {12, 4, 14, 6}, {3, 11, 1, 9}, {15, 7, 13, 5}};
        int steps = 9;
        int horizon = Math.max(1, groundY);
        for (int y = 0; y < lh; y++) {
            double t = Math.min(1.0, y / (double) horizon);
            Color a = t < 0.55 ? top : mid;
            Color b = t < 0.55 ? mid : low;
            double local = t < 0.55 ? t / 0.55 : (t - 0.55) / 0.45;
            double v = local * steps;
            int base = (int) v;
            double frac = v - base;
            for (int x = 0; x < lw; x++) {
                int level = frac > (bayer[y & 3][x & 3] + 0.5) / 16.0 ? base + 1 : base;
                image.setRGB(x, y, PixelFont.mix(a, b, Math.min(1.0, level / (double) steps)).getRGB());
            }
        }
        sunAndRays();
    }

    private void sunAndRays() {
        boolean golden = scene == CampusBackdrop.Scene.GRADUATION;
        int sx = golden ? cx : lw * 78 / 100;
        int sy = golden ? groundY - 44 : 34;
        int radius = golden ? 20 : 11;
        // Wide soft rays behind everything.
        for (int i = 0; i < 9; i++) {
            double angle = -Math.PI + i * Math.PI / 8 + 0.07;
            double span = 0.085;
            int far = lw;
            int[] px = {sx, sx + (int) (Math.cos(angle - span) * far), sx + (int) (Math.cos(angle + span) * far)};
            int[] py = {sy, sy + (int) (Math.sin(angle - span) * far), sy + (int) (Math.sin(angle + span) * far)};
            g.setColor(new Color(255, 250, 214, golden ? 34 : 26));
            g.fillPolygon(px, py, 3);
        }
        for (int ring = 3; ring >= 1; ring--) {
            g.setColor(new Color(255, 240, 180, 34));
            disc(sx, sy, radius + ring * 5);
        }
        raw(new Color(255, 226, 120), sx - radius, sy - radius, 0, 0);
        g.setColor(new Color(255, 208, 70));
        disc(sx, sy, radius);
        g.setColor(new Color(255, 240, 160));
        disc(sx - 2, sy - 2, radius - 4);
    }

    private void disc(int x, int y, int r) {
        for (int row = -r; row <= r; row++) {
            int half = (int) Math.round(Math.sqrt(r * r - row * row));
            g.fillRect(x - half, y + row, half * 2 + 1, 1);
        }
    }

    // ------------------------------------------------------------------ mountains

    private void mountains(int base) {
        ridge(base, 86, 0.7, new Color(132, 160, 204), new Color(236, 244, 255), true);
        ridge(base, 56, 2.4, new Color(92, 138, 156), new Color(0, 0, 0), false);
        pines(base - 2, new Color(44, 112, 96), new Color(72, 152, 112), 5, 5);
        ridge(base + 4, 14, 4.1, new Color(76, 164, 100), new Color(0, 0, 0), false);
    }

    private void ridge(int base, int amp, double phase, Color body, Color snow, boolean caps) {
        for (int x = 0; x < lw; x++) {
            double v = 0.55 * Math.sin(x * 0.021 + phase) + 0.30 * Math.sin(x * 0.053 + phase * 2.3)
                    + 0.15 * Math.sin(x * 0.11 + phase * 0.4);
            double frac = v * 0.5 + 0.5;
            int top = base - 4 - (int) (frac * amp);
            rect(body, x, top, 1, base - top + 2);
            rect(PixelFont.mix(body, Color.WHITE, 0.25), x, top, 1, 1);
            // Slopes facing away from the light are shaded.
            double next = 0.55 * Math.sin((x + 3) * 0.021 + phase) + 0.30 * Math.sin((x + 3) * 0.053 + phase * 2.3)
                    + 0.15 * Math.sin((x + 3) * 0.11 + phase * 0.4);
            if (next > v) {
                rect(PixelFont.mix(body, Color.BLACK, 0.16), x, top + 2, 1, base - top);
            }
            if (caps && frac > 0.74) {
                int depth = 2 + (int) ((frac - 0.74) * 36);
                rect(snow, x, top, 1, depth);
                if (next > v) {
                    rect(PixelFont.mix(snow, new Color(170, 190, 224), 0.5), x, top + depth - 1, 1, 1);
                }
            }
        }
    }

    private void pines(int base, Color dark, Color light, int step, int size) {
        for (int x = -2; x < lw; x += step) {
            int h = size + random.nextInt(4);
            int y = base - h + 2;
            for (int row = 0; row < h; row++) {
                int half = 1 + row * 2 / 3;
                rect(row % 2 == 0 ? dark : light, x - half / 2, y + row, half + 1, 1);
            }
            rect(dark, x, y + h, 1, 2);
        }
    }

    // ------------------------------------------------------------------ the hall

    /** Draws the building and returns the flag positions. */
    private int[][] hall() {
        int total = Math.min(lw - 6, 340);
        int cw = Math.min(118, total * 36 / 100);
        int ww = (total - cw) / 2;
        double f = Math.min(1.0, (groundY - 58) / 118.0);
        int wingH = (int) (40 * f);
        int blockH = (int) (58 * f);
        int pedH = (int) (22 * f);
        int left = cx - total / 2;
        int right = cx + total / 2;
        int blockLeft = cx - cw / 2;
        int blockRight = cx + cw / 2;

        wing(left, groundY - wingH, ww, wingH, true);
        wing(blockRight, groundY - wingH, ww, wingH, false);
        center(blockLeft, groundY - blockH, cw, blockH);
        schoolSign(left + ww / 2, groundY - wingH + 3);

        int roofY = groundY - blockH;
        // Pediment: red roof around a cream tympanum.
        fillTriangle(ROOF_DARK, blockLeft - 6, roofY + 1, blockRight + 6, roofY + 1, cx, roofY - pedH - 2);
        fillTriangle(ROOF, blockLeft - 5, roofY, blockRight + 5, roofY, cx, roofY - pedH - 1);
        fillTriangle(ROOF_LIGHT, blockLeft - 5, roofY, cx, roofY - pedH - 1, cx - 3, roofY - 1);
        fillTriangle(STONE_SHADE, blockLeft + 7, roofY - 2, blockRight - 7, roofY - 2, cx, roofY - pedH + 5);
        fillTriangle(STONE, blockLeft + 9, roofY - 3, cx, roofY - 3, cx, roofY - pedH + 8);
        int emblemY = roofY - pedH / 2 - 1;
        rect(GOLD_DARK, cx - 6, emblemY - 6, 13, 13);
        g.setColor(col(GOLD_DARK));
        disc(cx, emblemY, 6);
        g.setColor(col(GOLD));
        disc(cx, emblemY, 5);
        g.setColor(col(STONE));
        disc(cx, emblemY, 3);
        rect(INK, cx, emblemY - 2, 1, 3);
        rect(INK, cx, emblemY, 2, 1);

        int towerTop = roofY - pedH - 14;
        // Drum and dome on the apex.
        rect(STONE_DARK, cx - 12, towerTop, 24, 14);
        rect(STONE, cx - 11, towerTop, 22, 13);
        rect(STONE_SHADE, cx + 5, towerTop, 6, 13);
        window(cx - 8, towerTop + 3, 4, 8);
        window(cx + 3, towerTop + 3, 4, 8);
        rect(ROOF_DARK, cx - 13, towerTop - 2, 26, 3);
        rect(ROOF, cx - 13, towerTop - 3, 26, 2);
        int domeH = 15;
        for (int row = 0; row < domeH; row++) {
            int half = (int) Math.round(12 * Math.sqrt(1 - Math.pow((domeH - row - 1) / (double) domeH, 2)));
            int y = towerTop - 3 - domeH + row + 1;
            rect(new Color(52, 160, 132), cx - half, y, half * 2 + 1, 1);
            rect(new Color(120, 214, 176), cx - half, y, Math.max(1, half / 3), 1);
            rect(new Color(28, 108, 96), cx + half * 2 / 3, y, Math.max(1, half / 3 + 1), 1);
        }
        rect(GOLD, cx, towerTop - 3 - domeH - 9, 1, 10);
        rect(GOLD, cx - 1, towerTop - 3 - domeH - 11, 3, 3);
        stairsAndDoor(blockLeft, cw);

        return new int[][] {
            {cx + 1, towerTop - 3 - domeH - 9},
            {left + 10, groundY - wingH - 8},
            {right - 10, groundY - wingH - 8}
        };
    }

    private void schoolSign(int centerX, int y) {
        int width = 35;
        int left = centerX - width / 2;
        rect(STONE_DARK, left, y + 1, width, 12);
        rect(SCHOOL_SIGN_RED, left + 1, y, width - 2, 11);
        PixelFont.drawCentered(g, "SFU", centerX, y + 2, 1, col(Color.WHITE));
    }

    private void fillTriangle(Color c, int x1, int y1, int x2, int y2, int x3, int y3) {
        g.setColor(col(c));
        g.fillPolygon(new int[] {x1, x2, x3}, new int[] {y1, y2, y3}, 3);
    }

    private void wing(int x, int y, int w, int h, boolean leftSide) {
        rect(STONE_DARK, x, y, w, h);
        rect(STONE, x, y, w, h - 1);
        rect(STONE_SHADE, x, y + h - 6, w, 5);
        // Roof trim, a red band and a cornice.
        rect(ROOF_DARK, x - 1, y - 4, w + 2, 5);
        rect(ROOF, x - 1, y - 5, w + 2, 4);
        rect(ROOF_LIGHT, x - 1, y - 5, w + 2, 1);
        rect(STONE_SHADE, x, y + 1, w, 2);
        rect(ROOF, x, y + h * 38 / 100, w, 3);
        rect(ROOF_LIGHT, x, y + h * 38 / 100, w, 1);
        int count = Math.max(2, (w - 10) / 14);
        int span = w - 10;
        for (int i = 0; i < count; i++) {
            int wx = x + 5 + i * span / count + (span / count - 8) / 2;
            window(wx, y + h * 38 / 100 + 6, 8, Math.max(10, h - h * 38 / 100 - 12));
        }
        // Pilaster at the outer end.
        int px = leftSide ? x : x + w - 4;
        rect(STONE_SHADE, px, y + 1, 4, h - 2);
        rect(STONE, px + (leftSide ? 0 : 1), y + 1, 2, h - 2);
    }

    private void window(int x, int y, int w, int h) {
        rect(STONE_DARK, x - 1, y - 1, w + 2, h + 2);
        boolean lit = scene == CampusBackdrop.Scene.GRADUATION;
        Color glass = lit ? new Color(255, 226, 130) : GLASS;
        Color shine = lit ? new Color(255, 250, 206) : GLASS_LIGHT;
        raw(lit ? PixelFont.mix(glass, new Color(255, 170, 90), 0.1) : glass, x, y, w, h);
        raw(shine, x + 1, y + 1, Math.max(1, w / 3), 2);
        if (h > 12) {
            rect(STONE, x, y + h / 2, w, 1);
        }
        if (w > 4) {
            rect(STONE, x + w / 2, y, 1, h);
        }
        // Rounded top corners.
        rect(STONE_DARK, x - 1, y - 1, 1, 1);
        rect(STONE_DARK, x + w, y - 1, 1, 1);
    }

    private void center(int x, int y, int w, int h) {
        rect(STONE_DARK, x - 1, y, w + 2, h);
        rect(STONE_SHADE, x, y, w, h);
        // Cornice and the red frieze.
        rect(STONE, x - 3, y, w + 6, 3);
        rect(STONE_SHADE, x - 3, y + 3, w + 6, 1);
        rect(ROOF, x, y + 4, w, 5);
        rect(ROOF_LIGHT, x, y + 4, w, 1);
        for (int sx = x + 5; sx < x + w - 5; sx += 8) {
            rect(GOLD, sx, y + 6, 2, 2);
        }
        int cols = 6;
        int colW = 6;
        int gap = (w - cols * colW) / (cols - 1);
        for (int i = 0; i < cols; i++) {
            int colX = x + i * (colW + gap);
            if (i == cols - 1) {
                colX = x + w - colW;
            }
            rect(STONE_DARK, colX - 1, y + 9, colW + 2, h - 9);
            rect(STONE, colX, y + 9, colW - 1, h - 9);
            rect(STONE_SHADE, colX + colW - 2, y + 9, 2, h - 9);
            rect(STONE, colX - 2, y + 9, colW + 4, 2);
            rect(STONE, colX - 2, y + h - 3, colW + 4, 3);
            // Fluting.
            rect(STONE_SHADE, colX + 2, y + 12, 1, h - 18);
        }
        for (int i = 0; i < cols - 1; i++) {
            int gx = x + i * (colW + gap) + colW + (i == cols - 2 ? 0 : 0);
            if (i == 2) {
                continue;
            }
            int wx = gx + (gap - 6) / 2 + 1;
            window(wx, y + 15, 6, Math.max(14, h - 30));
        }
    }

    private void stairsAndDoor(int blockLeft, int cw) {
        int doorW = 16;
        int doorH = 28;
        int dx = cx - doorW / 2;
        int dy = groundY - doorH;
        rect(STONE_DARK, dx - 3, dy - 3, doorW + 6, doorH + 3);
        rect(STONE, dx - 2, dy - 2, doorW + 4, doorH + 2);
        rect(new Color(46, 32, 44), dx, dy, doorW, doorH);
        rect(new Color(46, 32, 44), dx + 2, dy - 2, doorW - 4, 2);
        if (scene == CampusBackdrop.Scene.LOSS) {
            // Locked up: a chain across the doors and a red padlock.
            raw(new Color(18, 20, 40), dx, dy, doorW, doorH);
            raw(new Color(150, 156, 184), dx, dy + 8, doorW, 2);
            raw(new Color(150, 156, 184), dx, dy + 18, doorW, 2);
            raw(new Color(98, 104, 140), dx, dy + 10, doorW, 1);
            raw(ROOF_DARK, cx - 4, dy + 11, 9, 8);
            raw(ROOF, cx - 3, dy + 12, 7, 6);
            raw(new Color(150, 156, 184), cx - 2, dy + 8, 1, 4);
            raw(new Color(150, 156, 184), cx + 2, dy + 8, 1, 4);
            raw(new Color(20, 20, 30), cx, dy + 14, 1, 2);
        } else {
            for (int row = 0; row < doorH; row++) {
                Color glow = PixelFont.mix(new Color(255, 190, 90), new Color(255, 244, 190), row / (double) doorH);
                raw(glow, dx, dy + row, doorW, 1);
            }
            raw(new Color(255, 250, 216), dx + 4, dy + 4, doorW - 8, doorH - 4);
            rect(STONE_DARK, cx, dy, 1, doorH);
            rect(STONE_DARK, dx, dy + 12, doorW, 1);
        }
        // Steps widen towards the viewer.
        for (int i = 0; i < 6; i++) {
            int w = doorW + 14 + i * 8;
            int y = groundY + i * 2;
            Color top = scene == CampusBackdrop.Scene.GRADUATION ? ROOF : STONE;
            rect(STONE_DARK, cx - w / 2 - 1, y, w + 2, 3);
            rect(i % 2 == 0 ? top : PixelFont.mix(top, Color.WHITE, 0.18), cx - w / 2, y, w, 1);
            rect(scene == CampusBackdrop.Scene.GRADUATION ? ROOF_DARK : STONE_SHADE, cx - w / 2, y + 1, w, 1);
        }
    }

    // ------------------------------------------------------------------ ground

    private void grounds() {
        Color lawn = new Color(96, 190, 84);
        Color stripe = new Color(80, 172, 72);
        for (int y = groundY; y < lh; y++) {
            int band = (y - groundY) / 7;
            rect(band % 2 == 0 ? lawn : stripe, 0, y, lw, 1);
        }
        // Dappled lawn texture.
        for (int i = 0; i < lw * 3; i++) {
            int x = random.nextInt(lw);
            int y = groundY + 6 + random.nextInt(Math.max(1, lh - groundY - 6));
            rect(random.nextBoolean() ? new Color(124, 214, 104) : new Color(64, 150, 64), x, y, 2, 1);
        }
        // The path widens from the steps to the bottom of the picture.
        int top = groundY + 12;
        for (int y = top; y < lh; y++) {
            double t = (y - top) / (double) Math.max(1, lh - top);
            int half = 22 + (int) (t * 70);
            Color path = scene == CampusBackdrop.Scene.GRADUATION ? new Color(206, 38, 58) : new Color(226, 214, 190);
            Color edge = scene == CampusBackdrop.Scene.GRADUATION ? CampusStyle.GOLD : new Color(176, 160, 128);
            rect(edge, cx - half - 2, y, half * 2 + 5, 1);
            rect(path, cx - half, y, half * 2 + 1, 1);
            int row = (y - top) / 5;
            if ((y - top) % 5 == 0) {
                rect(PixelFont.mix(path, Color.BLACK, 0.14), cx - half, y, half * 2 + 1, 1);
            } else if (scene != CampusBackdrop.Scene.GRADUATION) {
                for (int x = cx - half + (row % 2) * 6; x < cx + half; x += 12) {
                    rect(PixelFont.mix(path, Color.BLACK, 0.12), x, y, 1, 1);
                }
            }
        }
        // A pale plaza apron in front of the steps.
        rect(new Color(214, 204, 182), cx - 54, groundY + 11, 109, 1);
    }

    private void lampsAndHedges() {
        // Low hedges with flowers in front of both wings.
        int total = Math.min(lw - 6, 340);
        int hedgeW = (total - 118) / 2 - 4;
        for (int side = 0; side < 2; side++) {
            int x = side == 0 ? cx - total / 2 + 2 : cx + 59 + 3;
            rect(new Color(30, 112, 60), x, groundY - 1, hedgeW, 11);
            rect(new Color(52, 156, 80), x, groundY - 1, hedgeW, 8);
            rect(new Color(110, 206, 112), x, groundY - 1, hedgeW, 1);
            for (int i = 0; i < hedgeW / 4; i++) {
                int px = x + 2 + random.nextInt(Math.max(1, hedgeW - 3));
                int py = groundY + random.nextInt(8);
                rect(i % 3 == 0 ? new Color(255, 120, 150) : i % 3 == 1 ? new Color(255, 214, 80)
                        : new Color(86, 180, 100), px, py, 2, 2);
            }
        }
        for (int[] lamp : new int[][] {{cx - 66, groundY + 20}, {cx + 66, groundY + 20}}) {
            lamp(lamp[0], lamp[1]);
        }
    }

    private void lamp(int x, int base) {
        rect(new Color(40, 44, 72), x - 3, base - 2, 7, 3);
        rect(new Color(40, 44, 72), x, base - 26, 2, 26);
        rect(new Color(40, 44, 72), x - 3, base - 31, 8, 6);
        boolean lit = scene == CampusBackdrop.Scene.GRADUATION;
        rect(lit ? new Color(255, 230, 140) : new Color(226, 238, 246), x - 2, base - 30, 6, 4);
        rect(new Color(40, 44, 72), x - 4, base - 33, 10, 2);
    }

    private void sideTrees() {
        int inset = Math.max(40, lw * 18 / 100);
        int treeHeight = 34;
        // Keep the canopies on the lawn, below the sign on the building.
        int baseY = groundY + treeHeight;
        tree("tree_round", inset, baseY, treeHeight);
        tree("tree_round2", lw - inset, baseY, treeHeight);
    }

    private void tree(String name, int centerX, int baseY, int height) {
        BufferedImage sprite = CampusAtlas.shared().get(name);
        if (scene == CampusBackdrop.Scene.GRADUATION) {
            BufferedImage tinted = new BufferedImage(sprite.getWidth(), sprite.getHeight(), BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < sprite.getHeight(); y++) {
                for (int x = 0; x < sprite.getWidth(); x++) {
                    int pixel = sprite.getRGB(x, y);
                    int alpha = pixel & 0xff000000;
                    if (alpha != 0) {
                        int colour = col(new Color(pixel)).getRGB() & 0x00ffffff;
                        tinted.setRGB(x, y, alpha | colour);
                    }
                }
            }
            sprite = tinted;
        }
        int width = height * sprite.getWidth() / sprite.getHeight();
        g.drawImage(sprite, centerX - width / 2, baseY - height, width, height, null);
    }

    private void drawLampGlow() {
        for (int[] lamp : new int[][] {{cx - 66, groundY + 20}, {cx + 66, groundY + 20}}) {
            for (int ring = 3; ring >= 1; ring--) {
                g.setColor(new Color(255, 226, 150, 24));
                disc(lamp[0] + 1, lamp[1] - 28, ring * 7);
            }
        }
    }

    // ------------------------------------------------------------------ foreground

    private void foreground() {
        int height = Math.max(49, Math.min(68, lw / 5));
        tree("tree_round2", 8, bottom + 2, height);
        tree("tree_round", lw - 8, bottom + 2, height);
    }
}
