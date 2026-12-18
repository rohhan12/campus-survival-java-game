package campussurvival.ui;

import campussurvival.model.CampusBuilding;
import campussurvival.model.CampusGenerator;
import campussurvival.model.CampusPlan;
import campussurvival.model.GameMap;
import campussurvival.model.Position;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.Comparator;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The scene is drawn from the same plan the game collides with, so pictures and walls agree. */
class CampusDecoratorTest {
    private static final int SEEDS = 5;

    private static boolean tall(String sprite) {
        return sprite.startsWith("tree_") || sprite.equals("lamp") || sprite.equals("info_board");
    }

    @Test
    void drawnPavingIsExactlyTheWalkablePlan() {
        for (long seed = 1; seed <= SEEDS; seed++) {
            CampusPlan plan = CampusGenerator.generate(seed);
            CampusDecorator.Scene scene = CampusDecorator.decorate(plan);
            for (int row = 0; row < plan.getRows(); row++) {
                for (int col = 0; col < plan.getCols(); col++) {
                    String ground = scene.ground(row, col);
                    boolean paving = ground.startsWith("brick") || ground.startsWith("side")
                            || ground.startsWith("plaza") || ground.equals("recess");
                    assertEquals(plan.isWalkable(row, col), paving, "tile " + row + "," + col + " seed " + seed);
                }
            }
        }
    }

    @Test
    void mainAndSecondaryPavingAndThePlazaLookDifferent() {
        CampusPlan plan = CampusGenerator.generate(3);
        CampusDecorator.Scene scene = CampusDecorator.decorate(plan);
        boolean main = false;
        boolean side = false;
        boolean plaza = false;
        for (int row = 0; row < plan.getRows(); row++) {
            for (int col = 0; col < plan.getCols(); col++) {
                String ground = scene.ground(row, col);
                main |= ground.startsWith("brick");
                side |= ground.startsWith("side");
                plaza |= ground.startsWith("plaza");
            }
        }
        assertTrue(main && side && plaza);
    }

    @Test
    void everyBuildingSpriteCoversExactlyItsFootprint() {
        for (long seed = 1; seed <= SEEDS; seed++) {
            CampusPlan plan = CampusGenerator.generate(seed);
            CampusDecorator.Scene scene = CampusDecorator.decorate(plan);
            assertEquals(plan.getBuildings().size(), scene.landmarks().size());
            for (CampusDecorator.Landmark landmark : scene.landmarks()) {
                CampusPlan.Placed placed = plan.building(landmark.type());
                assertEquals(placed.bounds().row(), landmark.row());
                assertEquals(placed.bounds().col(), landmark.col());
                assertEquals(placed.bounds().rows(), landmark.rows());
                assertEquals(placed.bounds().cols(), landmark.cols());
                assertEquals(placed.type().getSprite(), landmark.sprite());
            }
        }
    }

    @Test
    void doorwaysSitOnTheRealDoorTiles() {
        for (long seed = 1; seed <= SEEDS; seed++) {
            CampusPlan plan = CampusGenerator.generate(seed);
            for (CampusPlan.Placed placed : plan.getBuildings()) {
                if (placed.door() == null) {
                    continue;
                }
                int pixelColumn = (placed.door().getCol() - placed.bounds().col()) * 32;
                // The sprite is drawn at the footprint, so the door tile is exactly doorCol tiles from its left edge.
                assertEquals(placed.type().getDoorCol() * 32, pixelColumn);
                assertEquals(placed.bounds().row() + placed.bounds().rows() - 1, placed.door().getRow());
            }
            Position exit = plan.getExit();
            CampusPlan.Placed hall = plan.building(CampusBuilding.GRADUATION_HALL);
            assertTrue(hall.bounds().contains(exit.getRow(), exit.getCol()));
            assertEquals(CampusPlan.EXIT, plan.tile(exit.getRow(), exit.getCol()));
        }
    }

    @Test
    void everySpriteTheSceneUsesExistsInTheAtlas() {
        for (long seed = 1; seed <= SEEDS; seed++) {
            CampusPlan plan = CampusGenerator.generate(seed);
            CampusDecorator.Scene scene = CampusDecorator.decorate(plan);
            CampusAtlas atlas = CampusAtlas.shared();
            for (int row = 0; row < plan.getRows(); row++) {
                for (int col = 0; col < plan.getCols(); col++) {
                    assertTrue(atlas.has(scene.ground(row, col)), scene.ground(row, col));
                    int rim = scene.rim(row, col);
                    if (rim != 0) {
                        assertTrue(atlas.has("rim" + rim));
                    }
                }
            }
            for (CampusDecorator.Placement placement : scene.barriers()) {
                assertTrue(atlas.has(placement.sprite()), placement.sprite());
            }
            for (CampusDecorator.Placement placement : scene.props()) {
                assertTrue(atlas.has(placement.sprite()), placement.sprite());
            }
        }
    }

    @Test
    void sceneryNeverStandsOnPavingAndTallPropsNeverOverhangIt() {
        for (long seed = 1; seed <= SEEDS; seed++) {
            CampusPlan plan = CampusGenerator.generate(seed);
            CampusDecorator.Scene scene = CampusDecorator.decorate(plan);
            for (CampusDecorator.Placement prop : scene.props()) {
                if (prop.sprite().equals("gate_start")) {
                    assertEquals(CampusPlan.GATE, plan.tile(prop.row(), prop.col()));
                    continue;
                }
                assertFalse(plan.isWalkable(prop.row(), prop.col()), prop.sprite() + " on a path, seed " + seed);
                boolean border = prop.row() == 0 || prop.col() == 0 || prop.row() == plan.getRows() - 1
                        || prop.col() == plan.getCols() - 1;
                if (tall(prop.sprite()) && !border) {
                    assertFalse(plan.isWalkable(prop.row() - 1, prop.col()),
                            prop.sprite() + " overhangs paving at " + prop.row() + "," + prop.col() + " seed " + seed);
                }
            }
        }
    }

    @Test
    void propsAreSortedBackToFront() {
        CampusDecorator.Scene scene = CampusDecorator.decorate(CampusGenerator.generate(5));
        double last = Double.NEGATIVE_INFINITY;
        for (CampusDecorator.Placement prop : scene.props()) {
            assertTrue(prop.order() >= last);
            last = prop.order();
        }
    }

    @Test
    void hedgesWallsAndPlantersJoinIntoRunsAcrossNeighbours() {
        int joins = 0;
        for (long seed = 1; seed <= SEEDS; seed++) {
            CampusPlan plan = CampusGenerator.generate(seed);
            CampusDecorator.Scene scene = CampusDecorator.decorate(plan);
            for (CampusDecorator.Placement barrier : scene.barriers()) {
                String sprite = barrier.sprite();
                String family = sprite.replaceAll("[0-9]+$", "");
                int mask = Integer.parseInt(sprite.substring(family.length()));
                char symbol = switch (family) {
                    case "hedge" -> CampusPlan.HEDGE;
                    case "wall" -> CampusPlan.WALL;
                    default -> CampusPlan.PLANTER;
                };
                if ((mask & 1) != 0) {
                    char east = plan.tile(barrier.row(), barrier.col() + 1);
                    assertTrue(east == symbol || (symbol == CampusPlan.HEDGE && "blk".indexOf(east) >= 0));
                    joins++;
                }
                if ((mask & 4) != 0) {
                    char south = plan.tile(barrier.row() + 1, barrier.col());
                    assertTrue(south == symbol || (symbol == CampusPlan.HEDGE && "blk".indexOf(south) >= 0));
                }
            }
        }
        assertTrue(joins > 50, "campuses contain long connected runs");
    }

    @Test
    void everyCampusUsesHedgesWallsAndPlantersSomewhere() {
        int hedges = 0;
        int walls = 0;
        int planters = 0;
        for (long seed = 1; seed <= SEEDS; seed++) {
            CampusDecorator.Scene scene = CampusDecorator.decorate(CampusGenerator.generate(seed));
            hedges += scene.count(CampusPlan.HEDGE);
            walls += scene.count(CampusPlan.WALL);
            planters += scene.count(CampusPlan.PLANTER);
        }
        assertTrue(hedges > 0 && walls > 0 && planters > 0);
    }

    @Test
    void theOuterRingIsForestWithAGapOnlyAtTheGate() {
        for (long seed = 0; seed < SEEDS; seed++) {
            CampusPlan plan = CampusGenerator.generate(seed);
            CampusDecorator.Scene scene = CampusDecorator.decorate(plan);
            var trees = scene.props().stream().filter(p -> p.sprite().startsWith("tree_")).toList();
            assertTrue(trees.stream().allMatch(p -> scene.isBorder(p.row(), p.col())));
            int maxX = (plan.getCols() - 1) * CampusScenePainter.CELL;
            int maxY = (plan.getRows() - 1) * CampusScenePainter.CELL;
            int minY = -CampusDecorator.TREE_OVERHANG;
            assertJoined(trees.stream().filter(p -> treeY(p) == minY).toList(), true, -1);
            assertJoined(trees.stream().filter(p -> treeY(p) == maxY).toList(), true, -1);
            assertJoined(trees.stream().filter(p -> treeX(p) == maxX).toList(), false, -1);
            assertJoined(trees.stream().filter(p -> treeX(p) == 0).toList(), false, plan.getEntrance().getRow());
            for (int x : new int[] {0, maxX}) {
                for (int y : new int[] {minY, maxY}) {
                    assertEquals(1, trees.stream().filter(p -> treeX(p) == x && treeY(p) == y).count());
                }
            }
            assertEquals(1, scene.props().stream().filter(p -> p.sprite().equals("gate_start")).count());
        }
    }

    private static void assertJoined(List<CampusDecorator.Placement> run, boolean horizontal, int gateRow) {
        var ordered = run.stream().sorted(Comparator.comparingInt(p -> horizontal ? treeX(p) : treeY(p))).toList();
        for (int i = 1; i < ordered.size(); i++) {
            var a = ordered.get(i - 1);
            var b = ordered.get(i);
            if (gateRow >= 0 && a.row() < gateRow && b.row() > gateRow) {
                continue;
            }
            assertTrue(opaquePixelsOverlap(a, b), () -> "Visible tree gap between " + a + " and " + b);
        }
    }

    private static int treeX(CampusDecorator.Placement tree) {
        return tree.col() * CampusScenePainter.CELL + tree.dx();
    }

    private static int treeY(CampusDecorator.Placement tree) {
        return tree.row() * CampusScenePainter.CELL + tree.dy();
    }

    private static boolean opaquePixelsOverlap(CampusDecorator.Placement a, CampusDecorator.Placement b) {
        BufferedImage first = CampusAtlas.shared().get(a.sprite());
        BufferedImage second = CampusAtlas.shared().get(b.sprite());
        int dx = treeX(b) - treeX(a);
        int dy = treeY(b) - treeY(a);
        for (int y = dy; y < Math.min(first.getHeight(), dy + second.getHeight()); y++) {
            for (int x = dx; x < Math.min(first.getWidth(), dx + second.getWidth()); x++) {
                if ((first.getRGB(x, y) >>> 24) >= 128 && (second.getRGB(x - dx, y - dy) >>> 24) >= 128) {
                    return true;
                }
            }
        }
        return false;
    }

    @Test
    void sceneIsDeterministicForAPlanAndPaintsAFullImage() {
        CampusPlan plan = CampusGenerator.generate(12);
        CampusDecorator.Scene first = CampusDecorator.decorate(plan);
        CampusDecorator.Scene second = CampusDecorator.decorate(plan);
        assertEquals(first.props(), second.props());
        assertEquals(first.barriers(), second.barriers());
        BufferedImage image = CampusScenePainter.paint(first, CampusAtlas.shared(), new Color(0x202630));
        assertEquals(plan.getCols() * 32 + 2 * CampusScenePainter.SIDE, image.getWidth());
        assertEquals(CampusScenePainter.OVERHANG + plan.getRows() * 32 + CampusScenePainter.BOTTOM_BLEED,
                image.getHeight());
        // A path tile in the middle of the map is paving coloured, not background.
        int pathPixels = 0;
        for (int row = 1; row < plan.getRows() - 1; row++) {
            for (int col = 1; col < plan.getCols() - 1; col++) {
                if (plan.tile(row, col) == CampusPlan.MAIN) {
                    int rgb = image.getRGB(CampusScenePainter.SIDE + col * 32 + 16,
                            CampusScenePainter.OVERHANG + row * 32 + 16);
                    if ((rgb & 0xFFFFFF) != 0x202630) {
                        pathPixels++;
                    }
                }
            }
        }
        assertTrue(pathPixels > 20);
    }

    @Test
    void buildingNamesComeFromTheBuildingEnum() {
        assertEquals("Computing Science Building", CampusBuilding.COMPUTING_SCIENCE.getDisplayName());
        assertEquals("Computing Lab", CampusBuilding.COMPUTING_LAB.getDisplayName());
        assertEquals("Academic Quadrangle (AQ)", CampusBuilding.ACADEMIC_QUADRANGLE.getDisplayName());
        assertEquals("Graduation Hall", CampusBuilding.GRADUATION_HALL.getDisplayName());
        assertEquals("Bookstore", CampusBuilding.BOOKSTORE.getDisplayName());
        assertEquals(CampusBuilding.COMPUTING_LAB, CampusBuilding.forCourse("CMPT 125"));
        assertNull(CampusBuilding.forCourse("CMPT 999"));
        assertEquals(CampusBuilding.GRADUATION_HALL, CampusBuilding.forSymbol('G'));
        assertEquals(List.of(), List.of());
        assertNotNull(new GameMap(1L).getPlan());
    }
}
