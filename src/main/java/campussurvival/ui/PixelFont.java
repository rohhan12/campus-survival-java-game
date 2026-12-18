package campussurvival.ui;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * A small bitmap font drawn one square "pixel" at a time.
 *
 * The screen titles use uppercase glyphs to match the campus sprites.
 */
final class PixelFont {

    private static final int HEIGHT = 7;

    private static final int SPACING = 1;
    private static final int SPACE_WIDTH = 3;
    private static final Map<Character, String[]> GLYPHS = new HashMap<>();

    static {
        put('A', ".###.", "#...#", "#...#", "#####", "#...#", "#...#", "#...#");
        put('B', "####.", "#...#", "#...#", "####.", "#...#", "#...#", "####.");
        put('C', ".####", "#....", "#....", "#....", "#....", "#....", ".####");
        put('D', "####.", "#...#", "#...#", "#...#", "#...#", "#...#", "####.");
        put('E', "#####", "#....", "#....", "####.", "#....", "#....", "#####");
        put('F', "#####", "#....", "#....", "####.", "#....", "#....", "#....");
        put('G', ".####", "#....", "#....", "#..##", "#...#", "#...#", ".####");
        put('H', "#...#", "#...#", "#...#", "#####", "#...#", "#...#", "#...#");
        put('I', "#####", "..#..", "..#..", "..#..", "..#..", "..#..", "#####");
        put('J', "....#", "....#", "....#", "....#", "....#", "#...#", ".###.");
        put('K', "#...#", "#..#.", "#.#..", "##...", "#.#..", "#..#.", "#...#");
        put('L', "#....", "#....", "#....", "#....", "#....", "#....", "#####");
        put('M', "#...#", "##.##", "#.#.#", "#.#.#", "#...#", "#...#", "#...#");
        put('N', "#...#", "##..#", "#.#.#", "#..##", "#...#", "#...#", "#...#");
        put('O', ".###.", "#...#", "#...#", "#...#", "#...#", "#...#", ".###.");
        put('P', "####.", "#...#", "#...#", "####.", "#....", "#....", "#....");
        put('Q', ".###.", "#...#", "#...#", "#...#", "#.#.#", "#..#.", ".##.#");
        put('R', "####.", "#...#", "#...#", "####.", "#.#..", "#..#.", "#...#");
        put('S', ".####", "#....", "#....", ".###.", "....#", "....#", "####.");
        put('T', "#####", "..#..", "..#..", "..#..", "..#..", "..#..", "..#..");
        put('U', "#...#", "#...#", "#...#", "#...#", "#...#", "#...#", ".###.");
        put('V', "#...#", "#...#", "#...#", "#...#", "#...#", ".#.#.", "..#..");
        put('W', "#...#", "#...#", "#...#", "#.#.#", "#.#.#", "##.##", "#...#");
        put('X', "#...#", "#...#", ".#.#.", "..#..", ".#.#.", "#...#", "#...#");
        put('Y', "#...#", "#...#", ".#.#.", "..#..", "..#..", "..#..", "..#..");
        put('Z', "#####", "....#", "...#.", "..#..", ".#...", "#....", "#####");
        put('0', ".###.", "#...#", "#..##", "#.#.#", "##..#", "#...#", ".###.");
        put('1', "..#..", ".##..", "..#..", "..#..", "..#..", "..#..", ".###.");
        put('2', ".###.", "#...#", "....#", "...#.", "..#..", ".#...", "#####");
        put('3', "####.", "....#", "....#", ".###.", "....#", "....#", "####.");
        put('4', "...#.", "..##.", ".#.#.", "#..#.", "#####", "...#.", "...#.");
        put('5', "#####", "#....", "####.", "....#", "....#", "#...#", ".###.");
        put('6', "..##.", ".#...", "#....", "####.", "#...#", "#...#", ".###.");
        put('7', "#####", "....#", "...#.", "..#..", ".#...", ".#...", ".#...");
        put('8', ".###.", "#...#", "#...#", ".###.", "#...#", "#...#", ".###.");
        put('9', ".###.", "#...#", "#...#", ".####", "....#", "...#.", ".##..");
        put('!', "#", "#", "#", "#", "#", ".", "#");
        put('.', ".", ".", ".", ".", ".", ".", "#");
        put(',', ".", ".", ".", ".", ".", "#", "#");
        put(':', ".", "#", ".", ".", ".", "#", ".");
        put('\'', "#", "#", ".", ".", ".", ".", ".");
        put('-', "....", "....", "....", "####", "....", "....", "....");
        put('+', ".....", "..#..", "..#..", "#####", "..#..", "..#..", ".....");
        put('/', "....#", "....#", "...#.", "..#..", ".#...", "#....", "#....");
        put('?', ".###.", "#...#", "....#", "...#.", "..#..", ".....", "..#..");
        put('(', "..#", ".#.", "#..", "#..", "#..", ".#.", "..#");
        put(')', "#..", ".#.", "..#", "..#", "..#", ".#.", "#..");
    }

    private PixelFont() {
    }

    private static void put(char symbol, String... rows) {
        GLYPHS.put(symbol, rows);
    }

    /**
     * Returns the drawn width of a piece of text.
     *
     * @param text text to measure
     * @param scale screen pixels per font pixel
     * @return width in screen pixels
     */
    static int labelWidth(String text, int scale, boolean heavy, int tracking) {
        String upper = text.toUpperCase(Locale.ROOT);
        int columns = 0;
        for (int index = 0; index < upper.length(); index++) {
            columns += labelAdvance(upper.charAt(index), heavy);
        }
        return Math.max(0, columns - SPACING) * scale + Math.max(0, upper.length() - 1) * tracking;
    }

    /**
     * Returns the drawn height of the font.
     *
     * @param scale screen pixels per font pixel
     * @return height in screen pixels
     */
    static int height(int scale) {
        return HEIGHT * scale;
    }

    static String[] glyph(char symbol) {
        return GLYPHS.get(symbol);
    }

    static int advance(char symbol) {
        if (symbol == ' ') {
            return SPACE_WIDTH;
        }
        String[] rows = GLYPHS.get(symbol);
        return rows == null ? SPACE_WIDTH : rows[0].length();
    }

    private static int labelAdvance(char symbol, boolean heavy) {
        return advance(symbol) + SPACING + (heavy && symbol != ' ' ? 1 : 0);
    }

    static void drawCentered(Graphics2D g, String text, int centerX, int y, int scale, Color color) {
        int x = centerX - labelWidth(text, scale, false, 0) / 2;
        drawLabel(g, text, x, y, scale, false, 0, color);
    }

    static void drawLabel(Graphics2D g, String text, int x, int y, int scale, boolean heavy, int tracking, Color color) {
        String upper = text.toUpperCase(Locale.ROOT);
        int stroke = heavy ? 2 * scale : scale;
        g.setColor(color);
        for (int index = 0; index < upper.length(); index++) {
            char symbol = upper.charAt(index);
            String[] rows = glyph(symbol);
            if (rows != null) {
                for (int row = 0; row < rows.length; row++) {
                    for (int col = 0; col < rows[row].length(); col++) {
                        if (rows[row].charAt(col) == '#') {
                            g.fillRect(x + col * scale, y + row * scale, stroke, scale);
                        }
                    }
                }
            }
            x += labelAdvance(symbol, heavy) * scale + tracking;
        }
    }

    /** Fits solid lettering inside a button. Light text gets a short drop shadow. */
    static void drawButtonLabel(Graphics2D g, String text, Rectangle area, int preferredScale,
            Color fill, Color background) {
        if (text == null || text.isEmpty() || area.isEmpty()) {
            return;
        }
        int scale = preferredScale;
        boolean lightText = luminance(fill) > 150;
        int shadow = lightText ? Math.max(1, scale / 2) : 0;
        while (scale > 1 && (labelWidth(text, scale, scale <= 4, 0) + shadow > area.width
                || height(scale) + shadow > area.height)) {
            scale--;
            shadow = lightText ? Math.max(1, scale / 2) : 0;
        }
        boolean heavy = scale <= 4;
        int width = labelWidth(text, scale, heavy, 0);
        int x = area.x + (area.width - width - shadow) / 2;
        int y = area.y + (area.height - height(scale) - shadow) / 2;
        if (lightText) {
            drawLabel(g, text, x + shadow, y + shadow, scale, heavy, 0, mix(background, Art.INK, 0.6));
        }
        drawLabel(g, text, x, y, scale, heavy, 0, fill);
    }

    private static double luminance(Color color) {
        return 0.299 * color.getRed() + 0.587 * color.getGreen() + 0.114 * color.getBlue();
    }

    /** Blends two colours; {@code amount} 0 gives {@code from} and 1 gives {@code to}. */
    static Color mix(Color from, Color to, double amount) {
        double t = Math.max(0, Math.min(1, amount));
        return new Color(
                (int) Math.round(from.getRed() + (to.getRed() - from.getRed()) * t),
                (int) Math.round(from.getGreen() + (to.getGreen() - from.getGreen()) * t),
                (int) Math.round(from.getBlue() + (to.getBlue() - from.getBlue()) * t));
    }
}
