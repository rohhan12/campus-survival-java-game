package campussurvival.ui;

import java.awt.Color;

/** Reusable pieces of campus scenery and signage shared by the four screens. */
final class Scenery {
    private Scenery() {
    }

    /** A folded ribbon with stitched trim and lettering; returns its overall width. */
    static int ribbon(Pix p, int cx, int y, String text, Color body, Color bodyHi, Color dark, Color trim,
            Color textColor) {
        int pad = 9;
        int bodyW = PixText.width(text, 1) + pad * 2;
        int bodyH = 11;
        int tail = 11;
        int left = cx - bodyW / 2;
        // tails behind the body
        for (int side = 0; side < 2; side++) {
            int x0 = side == 0 ? left - tail : left + bodyW - 6;
            p.rect(x0 + (side == 0 ? 0 : 0), y + 3, tail + 6, bodyH, Art.INK);
            p.rect(x0 + 1, y + 4, tail + 4, bodyH - 2, dark);
            int notchX = side == 0 ? x0 : x0 + tail + 5;
            int dir = side == 0 ? 1 : -1;
            for (int i = 0; i < 4; i++) {
                p.rect(notchX + (dir > 0 ? 0 : -i), y + 3 + 5 - i, i + 1, 1 + i * 2 == 0 ? 1 : 1, Art.INK);
            }
            p.rect(side == 0 ? x0 : x0 + tail + 4, y + 8, 2, 1, Art.INK);
        }
        // folds
        p.poly(new int[] {left, left + 6, left + 6}, new int[] {y + bodyH, y + bodyH, y + bodyH + 3}, Art.INK);
        p.poly(new int[] {left + bodyW, left + bodyW - 6, left + bodyW - 6},
                new int[] {y + bodyH, y + bodyH, y + bodyH + 3}, Art.INK);
        // body
        p.rect(left, y, bodyW, bodyH, Art.INK);
        p.rect(left + 1, y + 1, bodyW - 2, bodyH - 2, body);
        p.rect(left + 1, y + 1, bodyW - 2, 1, bodyHi);
        p.rect(left + 1, y + bodyH - 2, bodyW - 2, 1, dark);
        for (int x = left + 4; x < left + bodyW - 4; x += 4) {
            p.px(x, y + 1, trim);
            p.px(x, y + bodyH - 2, trim);
        }
        int tx = left + pad;
        int ty = y + (bodyH - PixText.height(1)) / 2;
        PixText.draw(p, text, tx, ty, 1, textColor);
        return bodyW + tail * 2;
    }


}
