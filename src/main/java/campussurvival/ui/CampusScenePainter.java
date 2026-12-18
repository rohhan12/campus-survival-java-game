package campussurvival.ui;

import campussurvival.model.CampusBuilding;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/** Paints a decorated campus once into an image; the board then only draws that image and the live objects. */
final class CampusScenePainter {
    static final int CELL = 32;
    /** Extra pixels on the left and right for trees that lean outside the grid. */
    static final int SIDE = 4;
    /** Pixels above the grid for the tops of the trees on the first row. */
    static final int OVERHANG = 40;
    /** Lets the last row of trees stand outside the walking area at full sprite height. */
    static final int BOTTOM_BLEED = CampusDecorator.TREE_OVERHANG;
    static final int SCIENCE_DOOR_SHIFT = -6;

    private static final Color SIGN_INK = new Color(0x404850);

    private CampusScenePainter() {
    }

    static BufferedImage paint(CampusDecorator.Scene scene, CampusAtlas atlas, Color background) {
        BufferedImage image = new BufferedImage(scene.cols() * CELL + SIDE * 2,
                OVERHANG + scene.rows() * CELL + BOTTOM_BLEED,
                BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setColor(background);
            g.fillRect(0, 0, image.getWidth(), image.getHeight());
            for (int row = 0; row < scene.rows(); row++) {
                for (int col = 0; col < scene.cols(); col++) {
                    draw(g, atlas, scene.ground(row, col), row, col, 0, 0);
                    int rim = scene.rim(row, col);
                    if (rim != 0) {
                        draw(g, atlas, "rim" + rim, row, col, 0, 0);
                    }
                }
            }
            for (int col = 0; col < scene.cols(); col++) {
                draw(g, atlas, scene.ground(scene.rows() - 1, col), scene.rows(), col, 0, 0);
            }
            for (CampusDecorator.Placement barrier : scene.barriers()) {
                draw(g, atlas, barrier.sprite(), barrier.row(), barrier.col(), 0, 0);
            }
            if (scene.plan().getPool() != null) {
                draw(g, CampusAtlas.landmarks(), "courtyard_pool", scene.plan().getPool().row(),
                        scene.plan().getPool().col(), 0, 0);
            }
            for (CampusDecorator.Landmark landmark : scene.landmarks()) {
                g.drawImage(buildingImage(landmark.type()), SIDE + landmark.col() * CELL,
                        OVERHANG + landmark.row() * CELL, null);
            }
            for (CampusDecorator.Placement p : scene.props()) {
                draw(g, atlas, p.sprite(), p.row(), p.col(), p.dx(), p.dy());
            }
            labelBuildings(g, scene);
        } finally {
            g.dispose();
        }
        return image;
    }

    static BufferedImage buildingImage(CampusBuilding building) {
        CampusAtlas atlas = CampusAtlas.landmarks();
        BufferedImage sprite = atlas.get(building.getSprite());
        if (building != CampusBuilding.COMPUTING_SCIENCE && building != CampusBuilding.COMPUTING_LAB) {
            return sprite;
        }
        int width = building.getWidth() * CELL;
        BufferedImage image = new BufferedImage(width, sprite.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            int doorLeft = building.getDoorCol() * CELL;
            if (building == CampusBuilding.COMPUTING_LAB) {
                drawLab(g, sprite, atlas.get("lab_entrance_glass"), width, doorLeft);
            } else {
                // Relocate the door into its own bay in the glass frontage.
                g.drawImage(sprite, 0, 0, null);
                int left = doorLeft + SCIENCE_DOOR_SHIFT;
                int right = left + CELL;
                g.drawImage(sprite, right, 101, 124, 126, 85, 101, 87, 126, null);
                g.drawImage(sprite, left, 97, right, 126, 102, 101, 124, 126, null);
            }
        } finally {
            g.dispose();
        }
        return image;
    }

    private static void drawLab(Graphics2D g, BufferedImage sprite, BufferedImage glass, int width, int doorLeft) {
        int upper = 2 * CELL;
        int height = sprite.getHeight();
        int sourceWidth = sprite.getWidth();
        int doorRight = doorLeft + CELL;
        int rightWing = width - doorRight;
        // Keep both original window banks and replace the wide recess with one central bay.
        g.drawImage(sprite, 0, 0, width, upper, 0, 0, sourceWidth, upper, null);
        g.drawImage(sprite, 0, upper, doorLeft, height, 0, upper, doorLeft, height, null);
        g.drawImage(sprite, doorRight, upper, width, height,
                sourceWidth - rightWing, upper, sourceWidth, height, null);
        g.drawImage(sprite, doorLeft, upper, doorRight, height, 4, upper, 5, height, null);
        g.drawImage(sprite, doorLeft, 94, doorRight, 96, 64, 64, 96, 66, null);
        g.drawImage(glass, doorLeft, 3 * CELL, CELL, 30, null);
    }

    /** Pixel offset from a building's top edge to the middle of its sign band. */
    private static int signBandTop(CampusBuilding type) {
        // Name plates sit on the roof edge so the course marker above each door never hides them.
        return type == CampusBuilding.BOOKSTORE ? 12 : 42;
    }

    private static int signBandHeight(CampusBuilding type) {
        return type == CampusBuilding.BOOKSTORE ? 13 : 15;
    }

    /** Prints each building's name on its fascia so the places can be recognised and remembered. */
    private static void labelBuildings(Graphics2D g, CampusDecorator.Scene scene) {
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        for (CampusDecorator.Landmark landmark : scene.landmarks()) {
            String text = landmark.type().getSignText();
            int span = landmark.cols() * CELL;
            int size = 10;
            FontMetrics metrics;
            do {
                g.setFont(new Font("SansSerif", Font.BOLD, size));
                metrics = g.getFontMetrics();
                size--;
            } while (metrics.stringWidth(text) > span - 12 && size > 6);
            int bandTop = OVERHANG + landmark.row() * CELL + signBandTop(landmark.type());
            int x = SIDE + landmark.col() * CELL + (span - metrics.stringWidth(text)) / 2;
            int y = bandTop + (signBandHeight(landmark.type()) + metrics.getAscent() - metrics.getDescent()) / 2;
            if (landmark.type() != CampusBuilding.BOOKSTORE) {
                int plateX = x - 6;
                int plateTop = bandTop;
                g.setColor(new Color(0xE1D5BF));
                g.fillRect(plateX, plateTop, metrics.stringWidth(text) + 12, signBandHeight(landmark.type()));
                g.setColor(SIGN_INK);
                g.drawRect(plateX, plateTop, metrics.stringWidth(text) + 11, signBandHeight(landmark.type()) - 1);
            }
            g.setColor(SIGN_INK);
            g.drawString(text, x, y);
        }
    }

    private static void draw(Graphics2D g, CampusAtlas atlas, String sprite, int row, int col, int dx, int dy) {
        g.drawImage(atlas.get(sprite), SIDE + col * CELL + dx, OVERHANG + row * CELL + dy, null);
    }
}
