package campussurvival.ui;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

/** Shared palette and decorative artwork for the title screens. */
final class Art {
    // ---- ink and neutrals
    static final Color INK = new Color(0x222442);
    static final Color INK_DEEP = new Color(0x15162E);
    static final Color CREAM = new Color(0xFFF6DC);
    static final Color PAPER = new Color(0xFFF8E2);
    static final Color PAPER_SHADE = new Color(0xE8D9B4);
    // ---- accents
    static final Color GOLD = new Color(0xFFC824);
    static final Color GOLD_HI = new Color(0xFFE468);
    static final Color GOLD_DK = new Color(0xD68814);
    static final Color RED = new Color(0xDE2A42);
    static final Color RED_HI = new Color(0xFF5E62);
    static final Color RED_DK = new Color(0x96183C);
    static final Color NAVY = new Color(0x2A3170);
    private static final Color NAVY_HI = new Color(0x4A58B0);
    static final Color GREEN = new Color(0x18A05A);
    static final Color GREEN_DK = new Color(0x126E4E);
    static final Color BLUE = new Color(0x2670E8);
    // ---- stone
    static final Color STONE_HI = new Color(0xFAECC8);
    static final Color STONE = new Color(0xEBD6A4);
    static final Color STONE_MID = new Color(0xD2B684);
    // ---- roof / glass / wood
    private static final Color ROOF_DK = new Color(0x2C3474);
    static final Color WOOD_HI = new Color(0xEC9842);
    static final Color WOOD_DK = new Color(0x8A4A22);
    // ---- plants
    static final Color PATH_DK = new Color(0xD4B686);

    private static final Map<String, BufferedImage> CACHE = new HashMap<>();

    private Art() {
    }

    private interface Draw {
        void run(Pix p);
    }

    private static BufferedImage sprite(String key, int w, int h, int outline, Draw draw) {
        BufferedImage cached = CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        Pix p = new Pix(w, h);
        draw.run(p);
        p.dispose();
        BufferedImage result = outline > 0 ? Pix.outlined(p.image, INK, outline) : p.image;
        CACHE.put(key, result);
        return result;
    }

    static BufferedImage gradCap(int width) {
        return sprite("cap" + width, width, width * 2 / 5 + 8, 1, p -> {
            int center = width / 2;
            int half = width / 2 - 1;
            int height = width / 5 + 1;
            p.rect(center - width / 4, width / 5 + 2, width / 2, width / 5, NAVY);
            p.rect(center - width / 4, width / 5 + 2, width / 2, 2, ROOF_DK);
            p.poly(new int[] {center - half, center, center + half, center},
                    new int[] {height, 0, height, height * 2 - 1}, NAVY_HI);
            p.poly(new int[] {center - half + 2, center, center + half - 2, center},
                    new int[] {height, 2, height, height * 2 - 3}, NAVY);
            p.disc(center, height, 1, GOLD);
            p.hline(center, height, half - 1, GOLD);
            p.vline(center + half - 1, height, height + 3, GOLD);
            p.rect(center + half - 2, height * 2 + 1, 3, 3, GOLD_DK);
        });
    }

    static BufferedImage trophy(int size) {
        return sprite("trophy" + size, size, size + size / 3, 1, p -> {
            int cx = size / 2;
            int cupW = size * 2 / 3;
            // handles
            p.rect(cx - cupW / 2 - 4, 4, 5, size / 3, GOLD_DK);
            p.erase(cx - cupW / 2 - 2, 6, 3, size / 3 - 4);
            p.rect(cx + cupW / 2 - 1, 4, 5, size / 3, GOLD_DK);
            p.erase(cx + cupW / 2 + 1, 6, 3, size / 3 - 4);
            // cup
            p.rect(cx - cupW / 2, 0, cupW, size / 2, GOLD);
            p.ellipse(cx, size / 2, cupW / 2, size / 6, GOLD);
            p.rect(cx - cupW / 2, 0, 3, size / 2, GOLD_HI);
            p.rect(cx + cupW / 2 - 3, 2, 3, size / 2, GOLD_DK);
            // star badge
            p.rect(cx - 2, size / 5, 5, 5, CREAM);
            p.px(cx, size / 5 - 1, CREAM);
            // stem, base
            p.rect(cx - 2, size / 2 + size / 6, 5, size / 6, GOLD_DK);
            p.rect(cx - size / 4, size * 5 / 6 + 1, size / 2, 3, GOLD);
            p.rect(cx - size / 3, size * 5 / 6 + 4, size * 2 / 3, size / 6 + 2, WOOD_DK);
            p.rect(cx - size / 3, size * 5 / 6 + 4, size * 2 / 3, 1, WOOD_HI);
            p.rect(cx - 4, size * 5 / 6 + 6, 8, 3, GOLD);
        });
    }

}
