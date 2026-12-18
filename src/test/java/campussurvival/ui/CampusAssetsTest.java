package campussurvival.ui;

import campussurvival.model.CampusBuilding;
import campussurvival.model.Direction;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Packaged image checks fail directly when an asset is missing or incomplete. */
class CampusAssetsTest {
    private static final String[] SHEETS = { "student", "professor" };
    private static final String[] HALL_STATES = { "locked", "ready", "retry", "passed" };

    @Test
    void characterSheetsAreReadableSquareAtlases() throws IOException {
        for (String name : SHEETS) {
            BufferedImage image = readImage(name);
            assertEquals(image.getWidth(), image.getHeight(), name + " must use a square atlas");
            assertTrue(image.getWidth() >= 128, name + " must contain usable source detail");
        }
    }

    @Test
    void allSixteenCharacterFramesContainVisibleArtwork() throws IOException {
        for (String name : SHEETS) {
            BufferedImage image = readImage(name);
            for (int row = 0; row < 4; row++) {
                for (int col = 0; col < 4; col++) {
                    assertTrue(hasArtwork(frame(image, row, col)), name + " frame " + row + "," + col + " is empty");
                }
            }
        }
    }

    @Test
    void characterFramesPreserveTransparentBackgroundsAndOpaqueArtwork() throws IOException {
        for (String name : SHEETS) {
            BufferedImage image = readImage(name);
            assertTrue(image.getColorModel().hasAlpha(), name + " needs transparency");
            for (int row = 0; row < 4; row++) {
                for (int col = 0; col < 4; col++) {
                    BufferedImage frame = frame(image, row, col);
                    int minAlpha = 255;
                    int maxAlpha = 0;
                    for (int y = 0; y < frame.getHeight(); y++) {
                        for (int x = 0; x < frame.getWidth(); x++) {
                            int alpha = frame.getRGB(x, y) >>> 24;
                            minAlpha = Math.min(minAlpha, alpha);
                            maxAlpha = Math.max(maxAlpha, alpha);
                        }
                    }
                    String label = name + " frame " + row + "," + col;
                    assertEquals(0, minAlpha, label + " needs a transparent background");
                    assertEquals(255, maxAlpha, label + " needs opaque artwork");
                }
            }
        }
    }

    @Test
    void walkingFramesInEveryRowAreDistinct() throws IOException {
        for (String name : SHEETS) {
            BufferedImage image = readImage(name);
            for (int row = 0; row < 4; row++) {
                for (int a = 0; a < 4; a++) {
                    for (int b = a + 1; b < 4; b++) {
                        assertTrue(differingPixels(frame(image, row, a), frame(image, row, b)) > 0,
                                name + " row " + row + " frames " + a + " and " + b + " must differ");
                    }
                }
            }
        }
    }

    @Test
    void loaderHandlesIdleDirectionExplicitly() {
        CampusSprites sprites = new CampusSprites();
        for (boolean enemy : new boolean[] { false, true }) {
            for (int column = 0; column < 4; column++) {
                assertSame(sprites.person(enemy, Direction.DOWN, column),
                        sprites.person(enemy, Direction.NONE, column));
                for (Direction direction : new Direction[] {
                        Direction.UP, Direction.DOWN, Direction.LEFT, Direction.RIGHT }) {
                    assertNotNull(sprites.person(enemy, direction, column));
                }
            }
        }
    }

    @Test
    void everySpriteTheBoardAndDecoratorUseIsInTheAtlas() {
        CampusAtlas atlas = CampusAtlas.shared();
        java.util.List<String> names = new java.util.ArrayList<>(java.util.List.of(
                "recess", "plaza0", "plaza1", "tree_round", "tree_round2", "tree_pine", "tree_pine2", "shrub",
                "flowerbed", "lamp", "bench", "bike_rack", "info_board", "gate_start",
                "token_credit", "token_exam", "token_deadline",
                "bonus_internship", "bonus_scholarship", "bonus_research"));
        for (int i = 0; i < 3; i++) {
            names.add("brick" + i);
            names.add("side" + i);
            names.add("grass" + i);
        }
        for (int mask = 1; mask < 16; mask++) {
            names.add("rim" + mask);
        }
        for (int mask = 0; mask < 16; mask++) {
            names.add("hedge" + mask);
            names.add("wall" + mask);
            names.add("planter" + mask);
        }
        for (String state : HALL_STATES) {
            names.add("door_" + state);
        }
        for (String name : names) {
            assertTrue(atlas.has(name), "Missing campus sprite " + name);
        }
    }

    @Test
    void landmarkSheetContainsTheOriginalBuildingArt() {
        CampusAtlas landmarks = CampusAtlas.landmarks();
        for (CampusBuilding building : CampusBuilding.values()) {
            BufferedImage sprite = landmarks.get(building.getSprite());
            int sourceWidth = building == CampusBuilding.COMPUTING_LAB ? 192 : building.getWidth() * 32;
            assertEquals(sourceWidth, sprite.getWidth(), building + " width");
            assertEquals(building.getHeight() * 32, sprite.getHeight(), building + " height");
        }
        assertEquals(128, landmarks.get("courtyard_pool").getWidth());
        assertEquals(64, landmarks.get("courtyard_pool").getHeight());
        assertEquals(32, landmarks.get("hall_door_locked").getWidth());
        assertEquals(32, landmarks.get("hall_door_open").getHeight());
    }

    @Test
    void atlasSpritesAreVisibleAndTilesAreOneCellWide() {
        CampusAtlas atlas = CampusAtlas.shared();
        assertFalse(atlas.names().isEmpty());
        for (String name : atlas.names()) {
            BufferedImage sprite = atlas.get(name);
            assertTrue(hasArtwork(sprite), name + " is empty");
            assertEquals(32, sprite.getWidth(), name + " must be exactly one cell wide");
        }
        assertThrows(IllegalArgumentException.class, () -> atlas.get("no_such_sprite"));
    }

    @Test
    void courseDoorStatesAndTheHallDoorLookDifferent() {
        CampusAtlas atlas = CampusAtlas.shared();
        for (int a = 0; a < HALL_STATES.length; a++) {
            for (int b = a + 1; b < HALL_STATES.length; b++) {
                assertTrue(differingPixels(atlas.get("door_" + HALL_STATES[a]),
                        atlas.get("door_" + HALL_STATES[b])) > 20,
                        HALL_STATES[a] + " and " + HALL_STATES[b] + " doors must be easy to tell apart");
            }
        }
        assertTrue(differingPixels(CampusAtlas.landmarks().get("hall_door_locked"),
                CampusAtlas.landmarks().get("hall_door_open")) > 40);
    }

    @Test
    void connectedBarrierTilesJoinAtTheirOpenSides() {
        CampusAtlas atlas = CampusAtlas.shared();
        for (String family : new String[] {"hedge", "wall", "planter"}) {
            BufferedImage alone = atlas.get(family + "0");
            BufferedImage joined = atlas.get(family + "3");
            assertTrue(differingPixels(alone, joined) > 20, family + " runs must differ from end caps");
            // A tile joined east and west reaches the left and right edge of the cell.
            boolean leftEdge = false;
            boolean rightEdge = false;
            for (int y = 0; y < 32; y++) {
                leftEdge |= (joined.getRGB(0, y) >>> 24) != 0;
                rightEdge |= (joined.getRGB(31, y) >>> 24) != 0;
            }
            assertTrue(leftEdge && rightEdge, family + " tile must reach both cell edges when joined");
        }
    }

    @Test
    void oppositeContactPosesChangeTheFeetAsWellAsTheHead() throws IOException {
        for (String name : new String[] { "student", "professor" }) {
            BufferedImage sheet = readImage(name);
            for (int row = 0; row < 4; row++) {
                BufferedImage leftStep = frame(sheet, row, 1);
                BufferedImage rightStep = frame(sheet, row, 3);
                int feet = leftStep.getHeight() * 2 / 3;
                assertTrue(visibleChanges(leftStep, rightStep, feet) >= leftStep.getWidth() / 4,
                        name + " direction " + row + " needs a visible change in the lower-body poses");
            }
        }
    }

    private static boolean hasArtwork(BufferedImage image) {
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if ((image.getRGB(x, y) >>> 24) > 0) {
                    return true;
                }
            }
        }
        return false;
    }

    private static int differingPixels(BufferedImage a, BufferedImage b) {
        int width = Math.min(a.getWidth(), b.getWidth());
        int height = Math.min(a.getHeight(), b.getHeight());
        int count = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (a.getRGB(x, y) != b.getRGB(x, y)) {
                    count++;
                }
            }
        }
        return count;
    }

    private BufferedImage readImage(String name) throws IOException {
        try (InputStream input = getClass().getResourceAsStream("/art/" + name + ".png")) {
            assertNotNull(input, name + " must be packaged with the game");
            BufferedImage image = ImageIO.read(input);
            assertNotNull(image, name + " must be a readable PNG");
            return image;
        }
    }

    private int visibleChanges(BufferedImage first, BufferedImage second, int fromRow) {
        int count = 0;
        for (int y = fromRow; y < first.getHeight(); y++) {
            for (int x = 0; x < first.getWidth(); x++) {
                int a = first.getRGB(x, y);
                int b = second.getRGB(x, y);
                if (a != b && ((a >>> 24) == 255 || (b >>> 24) == 255)) count++;
            }
        }
        return count;
    }

    private BufferedImage frame(BufferedImage image, int row, int col) {
        int left = col * image.getWidth() / 4;
        int top = row * image.getHeight() / 4;
        int right = (col + 1) * image.getWidth() / 4;
        int bottom = (row + 1) * image.getHeight() / 4;
        return image.getSubimage(left, top, right - left, bottom - top);
    }
}
