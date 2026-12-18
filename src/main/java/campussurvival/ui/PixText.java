package campussurvival.ui;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Lettering for the campus screens, built from the game's bitmap font at whole-pixel sizes. */
final class PixText {
    private static final Map<String, BufferedImage> LETTERS = new HashMap<>();

    private PixText() {
    }

    /** Width of a run of text, where {@code size} is virtual pixels per font pixel. */
    static int width(String text, int size) {
        return width(text, size, 0);
    }

    static int width(String text, int size, int extra) {
        return PixelFont.labelWidth(text, size, size == 1, extra);
    }

    static int height(int size) {
        return 7 * size;
    }

    static void draw(Pix p, String text, int x, int y, int size, Color color) {
        draw(p, text, x, y, size, color, 0);
    }

    static void draw(Pix p, String text, int x, int y, int size, Color color, int extra) {
        PixelFont.drawLabel(p.g, text, x, y, size, size == 1, extra, color);
    }

    static void centered(Pix p, String text, int centerX, int y, int size, Color color) {
        draw(p, text, centerX - width(text, size) / 2, y, size, color);
    }

    static void right(Pix p, String text, int rightX, int y, int size, Color color) {
        draw(p, text, rightX - width(text, size), y, size, color);
    }

    /** Breaks text into lines no wider than {@code maxWidth}. */
    static List<String> wrap(String text, int size, int maxWidth) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.trim().split("\\s+")) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (line.length() > 0 && width(candidate, size) > maxWidth) {
                lines.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(candidate);
            }
        }
        if (line.length() > 0) {
            lines.add(line.toString());
        }
        return lines;
    }

    // ------------------------------------------------------------------ title lettering

    /** One chunky title letter with bevel, extruded side and a thick outline, cached. */
    static BufferedImage titleLetter(char ch, int size, Color top, Color bottom, Color outline, Color side) {
        String key = ch + "|" + size + "|" + top.getRGB() + "|" + bottom.getRGB() + "|" + outline.getRGB();
        BufferedImage cached = LETTERS.get(key);
        if (cached != null) {
            return cached;
        }
        String[] rows = PixelFont.glyph(ch);
        int cols = rows == null ? 3 : rows[0].length();
        int w = cols * size;
        int h = 7 * size;
        int depth = Math.max(2, size);
        BufferedImage body = new BufferedImage(w, h + depth, BufferedImage.TYPE_INT_ARGB);
        Pix p = new Pix(body);
        if (rows != null) {
            for (int k = depth; k >= 1; k--) {
                mask(p, rows, 0, k, size, k == depth ? Pix.shade(side, -0.25) : side);
            }
            for (int r = 0; r < 7 * size; r++) {
                double along = r / (double) (7 * size - 1);
                Color row = Pix.mix(top, bottom, along);
                for (int c = 0; c < w; c++) {
                    if (filled(rows, r / size, c / size)) {
                        p.px(c, r, row);
                    }
                }
            }
            Color light = Pix.shade(top, 0.55);
            Color deep = Pix.shade(bottom, -0.3);
            for (int r = 0; r < 7 * size; r++) {
                for (int c = 0; c < w; c++) {
                    if (!filled(rows, r / size, c / size)) {
                        continue;
                    }
                    boolean above = r == 0 || !filled(rows, (r - 1) / size, c / size);
                    boolean left = c == 0 || !filled(rows, r / size, (c - 1) / size);
                    boolean below = r == 7 * size - 1 || !filled(rows, (r + 1) / size, c / size);
                    if (above && r % size == 0 || left && c % size == 0 && !above) {
                        p.px(c, r, light);
                    } else if (below && r % size == size - 1) {
                        p.px(c, r, deep);
                    }
                }
            }
        }
        p.dispose();
        BufferedImage result = Pix.outlined(body, outline, Math.max(1, size >= 3 ? 2 : 1));
        LETTERS.put(key, result);
        return result;
    }

    private static void mask(Pix p, String[] rows, int x, int y, int size, Color c) {
        p.g.setColor(c);
        for (int r = 0; r < rows.length; r++) {
            for (int col = 0; col < rows[r].length(); col++) {
                if (rows[r].charAt(col) == '#') {
                    p.g.fillRect(x + col * size, y + r * size, size, size);
                }
            }
        }
    }

    private static boolean filled(String[] rows, int r, int c) {
        return r >= 0 && r < rows.length && c >= 0 && c < rows[r].length() && rows[r].charAt(c) == '#';
    }

    /** Width of a title word set with titleWord. */
    static int titleWidth(String text, int size, int gap) {
        int total = 0;
        String upper = text.toUpperCase(Locale.ROOT);
        for (int i = 0; i < upper.length(); i++) {
            char c = upper.charAt(i);
            total += (c == ' ' ? 3 * size : PixelFont.advance(c) * size) + (i + 1 < upper.length() ? gap : 0);
        }
        return total;
    }

    /**
     * Draws a title word letter by letter. {@code time} gives each letter a small staggered
     * bob; pass a negative value for a still title.
     */
    static void titleWord(Pix p, String text, int x, int y, int size, int gap, double time,
            Color top, Color bottom, Color outline, Color side) {
        String upper = text.toUpperCase(Locale.ROOT);
        int ring = Math.max(1, size >= 3 ? 2 : 1);
        int cursor = x;
        for (int i = 0; i < upper.length(); i++) {
            char c = upper.charAt(i);
            if (c != ' ') {
                BufferedImage letter = titleLetter(c, size, top, bottom, outline, side);
                int bob = time < 0 ? 0 : (int) Math.round(Math.sin(time * 2.4 - i * 0.7) * 1.2);
                p.draw(letter, cursor - ring, y - ring + bob);
            }
            cursor += (c == ' ' ? 3 * size : PixelFont.advance(c) * size) + gap;
        }
    }

    /** A four point glint used to sparkle titles, trophies and medals. */
    static void sparkle(Pix p, int cx, int cy, int radius, Color c) {
        p.px(cx, cy, c);
        for (int i = 1; i <= radius; i++) {
            p.px(cx - i, cy, i == radius ? Pix.alpha(c, 140) : c);
            p.px(cx + i, cy, i == radius ? Pix.alpha(c, 140) : c);
            p.px(cx, cy - i, i == radius ? Pix.alpha(c, 140) : c);
            p.px(cx, cy + i, i == radius ? Pix.alpha(c, 140) : c);
        }
    }
}
