package campussurvival.ui;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/**
 * A drawing surface in "virtual pixels". Every screen is painted at a small resolution with
 * antialiasing off and then enlarged by a whole number with nearest-neighbour scaling, so
 * characters, buildings, panels and lettering all share one pixel size.
 */
final class Pix {
    final BufferedImage image;
    final Graphics2D g;

    Pix(int w, int h) {
        this(new BufferedImage(Math.max(1, w), Math.max(1, h), BufferedImage.TYPE_INT_ARGB));
    }

    Pix(BufferedImage image) {
        this.image = image;
        this.g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }

    void dispose() {
        g.dispose();
    }

    void rect(int x, int y, int width, int height, Color c) {
        if (width <= 0 || height <= 0) {
            return;
        }
        g.setColor(c);
        g.fillRect(x, y, width, height);
    }

    void px(int x, int y, Color c) {
        g.setColor(c);
        g.fillRect(x, y, 1, 1);
    }

    void hline(int x, int y, int length, Color c) {
        rect(x, y, length, 1, c);
    }

    void vline(int x, int y, int length, Color c) {
        rect(x, y, 1, length, c);
    }

    /** Filled ellipse drawn scanline by scanline so its edge is made of whole pixels. */
    void ellipse(int cx, int cy, int rx, int ry, Color c) {
        g.setColor(c);
        for (int dy = -ry; dy <= ry; dy++) {
            double t = ry == 0 ? 0 : dy / (ry + 0.5);
            int half = (int) Math.round((rx + 0.5) * Math.sqrt(Math.max(0, 1 - t * t)) - 0.25);
            g.fillRect(cx - half, cy + dy, half * 2 + 1, 1);
        }
    }

    void disc(int cx, int cy, int r, Color c) {
        ellipse(cx, cy, r, r, c);
    }

    void poly(int[] xs, int[] ys, Color c) {
        g.setColor(c);
        g.fillPolygon(xs, ys, xs.length);
    }

    /** Checkerboard of pixels, used to blend two flat colours the way classic pixel art does. */
    void dither(int x, int y, int width, int height, Color c) {
        g.setColor(c);
        for (int yy = 0; yy < height; yy++) {
            for (int xx = (yy + x + y) & 1; xx < width; xx += 2) {
                g.fillRect(x + xx, y + yy, 1, 1);
            }
        }
    }

    /** Cuts a transparent hole, used for the handles of cups and similar shapes. */
    void erase(int x, int y, int width, int height) {
        java.awt.Composite old = g.getComposite();
        g.setComposite(java.awt.AlphaComposite.Clear);
        g.fillRect(x, y, width, height);
        g.setComposite(old);
    }

    void draw(BufferedImage sprite, int x, int y) {
        g.drawImage(sprite, x, y, null);
    }

    static Color alpha(Color c, int a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
    }

    static Color mix(Color a, Color b, double t) {
        t = Math.max(0, Math.min(1, t));
        return new Color(
                (int) Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
                (int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    static Color shade(Color c, double amount) {
        return amount >= 0 ? mix(c, Color.WHITE, amount) : mix(c, new Color(22, 20, 52), -amount);
    }

    /**
     * Returns a copy of the sprite wrapped in a one pixel outline. The outline is what makes
     * shapes drawn from flat colour blocks read as one piece of pixel art.
     */
    static BufferedImage outlined(BufferedImage src, Color outline, int thickness) {
        int pad = thickness;
        int ow = src.getWidth() + pad * 2;
        int oh = src.getHeight() + pad * 2;
        BufferedImage out = new BufferedImage(ow, oh, BufferedImage.TYPE_INT_ARGB);
        int line = outline.getRGB();
        for (int y = 0; y < oh; y++) {
            for (int x = 0; x < ow; x++) {
                int sx = x - pad;
                int sy = y - pad;
                if (alphaAt(src, sx, sy) > 0) {
                    continue;
                }
                boolean near = false;
                for (int dy = -thickness; dy <= thickness && !near; dy++) {
                    for (int dx = -thickness; dx <= thickness && !near; dx++) {
                        if (Math.abs(dx) + Math.abs(dy) <= thickness && alphaAt(src, sx + dx, sy + dy) > 0) {
                            near = true;
                        }
                    }
                }
                if (near) {
                    out.setRGB(x, y, line);
                }
            }
        }
        Pix p = new Pix(out);
        p.g.drawImage(src, pad, pad, null);
        p.dispose();
        return out;
    }

    private static int alphaAt(BufferedImage image, int x, int y) {
        if (x < 0 || y < 0 || x >= image.getWidth() || y >= image.getHeight()) {
            return 0;
        }
        return image.getRGB(x, y) >>> 24;
    }

}
