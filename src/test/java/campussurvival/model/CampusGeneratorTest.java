package campussurvival.model;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Validates all layouts for full building footprints, reachability and alternate routes. */
class CampusGeneratorTest {
    private static final int LAYOUTS = 5;
    private static final int[][] STEPS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private static boolean[][] walkable(CampusPlan plan) {
        boolean[][] mask = new boolean[plan.getRows()][plan.getCols()];
        for (int row = 0; row < mask.length; row++) {
            for (int col = 0; col < mask[row].length; col++) {
                mask[row][col] = plan.isWalkable(row, col);
            }
        }
        return mask;
    }

    @Test
    void everyCampusPassesValidation() {
        for (long seed = 0; seed < LAYOUTS; seed++) {
            CampusPlan plan = CampusGenerator.generate(seed);
            assertEquals(List.of(), MapQuality.validate(plan), "seed " + seed + "\n" + plan.toAscii());
            assertEquals(CampusGenerator.ROWS, plan.getRows());
            assertEquals(CampusGenerator.COLS, plan.getCols());
        }
    }

    @Test
    void landscapingUsesDefinedObstaclesAndKeepsBareLawnAtTheBorder() {
        for (long seed = 0; seed < LAYOUTS; seed++) {
            CampusPlan plan = CampusGenerator.generate(seed);
            for (int row = 1; row < plan.getRows() - 1; row++) {
                for (int col = 1; col < plan.getCols() - 1; col++) {
                    assertNotEquals(CampusPlan.LAWN, plan.tile(row, col),
                            "unfilled interior tile at " + row + "," + col + " on map " + seed);
                }
            }
        }
    }

    @Test
    void seedsReproduceTheSameCampus() {
        for (long seed : new long[] {0, 42, -276, Long.MIN_VALUE, Long.MAX_VALUE}) {
            CampusPlan first = CampusGenerator.generate(seed);
            CampusPlan second = CampusGenerator.generate(seed);
            assertEquals(first.toAscii(), second.toAscii());
            assertEquals(seed, first.getSeed());
        }
    }

    @Test
    void everyVariantHasADifferentLayout() {
        Set<String> layouts = new HashSet<>();
        for (long seed = 0; seed < LAYOUTS; seed++) {
            layouts.add(CampusGenerator.generate(seed).toAscii());
        }
        assertEquals(LAYOUTS, layouts.size());
    }

    @Test
    void buildingsMoveAroundBetweenSeeds() {
        Set<Position> hallDoors = new HashSet<>();
        Set<Position> labDoors = new HashSet<>();
        for (long seed = 0; seed < LAYOUTS; seed++) {
            CampusPlan plan = CampusGenerator.generate(seed);
            hallDoors.add(plan.getExit());
            labDoors.add(plan.getCourseDoors().get(1));
        }
        assertTrue(hallDoors.size() >= 4, "the Graduation Hall should sit in several places");
        assertEquals(LAYOUTS, labDoors.size(), "the Computing Lab has a different position in each layout");
    }

    @Test
    void buildingsAreCompleteFootprintsWithTheirDoorsOnTheSouthRow() {
        for (long seed = 0; seed < LAYOUTS; seed++) {
            CampusPlan plan = CampusGenerator.generate(seed);
            for (CampusBuilding type : new CampusBuilding[] {CampusBuilding.COMPUTING_SCIENCE,
                CampusBuilding.COMPUTING_LAB, CampusBuilding.ACADEMIC_QUADRANGLE, CampusBuilding.GRADUATION_HALL}) {
                assertNotNull(plan.building(type), type + " missing for seed " + seed);
            }
            int claimed = 0;
            for (CampusPlan.Placed placed : plan.getBuildings()) {
                CampusPlan.Rect box = placed.bounds();
                assertEquals(placed.type().getWidth(), box.cols());
                assertEquals(placed.type().getHeight(), box.rows());
                assertTrue(box.row() >= 1 && box.col() >= 1 && box.row() + box.rows() <= plan.getRows() - 1
                        && box.col() + box.cols() <= plan.getCols() - 1, "inside the border");
                for (int row = box.row(); row < box.row() + box.rows(); row++) {
                    for (int col = box.col(); col < box.col() + box.cols(); col++) {
                        claimed++;
                        boolean bottom = row == box.row() + box.rows() - 1;
                        char symbol = plan.tile(row, col);
                        boolean doorway = placed.door() != null && bottom && col == placed.door().getCol();
                        if (!doorway) {
                            assertEquals(placed.type().getSymbol(), symbol,
                                    placed.type() + " tile " + row + "," + col + " seed " + seed);
                            assertFalse(plan.isWalkable(row, col), "footprint tiles block movement");
                        }
                    }
                }
                if (placed.door() != null) {
                    assertEquals(box.row() + box.rows() - 1, placed.door().getRow());
                    assertEquals(box.col() + placed.type().getDoorCol(), placed.door().getCol());
                    Position approach = placed.approach();
                    assertTrue(plan.isWalkable(approach.getRow(), approach.getCol()), "approach is walkable");
                    assertFalse(box.contains(approach.getRow(), approach.getCol()));
                }
            }
            int blocked = 0;
            for (CampusPlan.Placed placed : plan.getBuildings()) {
                blocked += placed.bounds().rows() * placed.bounds().cols();
            }
            assertEquals(claimed, blocked, "buildings never overlap");
        }
    }

    @Test
    void theGateIsTheOnlyOpeningInTheBorder() {
        for (long seed = 0; seed < LAYOUTS; seed++) {
            CampusPlan plan = CampusGenerator.generate(seed);
            int openings = 0;
            for (int row = 0; row < plan.getRows(); row++) {
                for (int col = 0; col < plan.getCols(); col++) {
                    boolean border = row == 0 || col == 0 || row == plan.getRows() - 1 || col == plan.getCols() - 1;
                    if (border && plan.isWalkable(row, col)) {
                        openings++;
                        assertEquals(plan.getEntrance(), new Position(row, col));
                    }
                }
            }
            assertEquals(1, openings);
            assertEquals(0, plan.getEntrance().getCol(), "the gate is on the left edge");
            assertTrue(plan.isWalkable(plan.getEntrance().getRow(), 1), "a path starts right inside the gate");
        }
    }

    @Test
    void everyDoorAndTheExitApproachAreReachableFromTheGate() {
        for (long seed = 0; seed < LAYOUTS; seed++) {
            CampusPlan plan = CampusGenerator.generate(seed);
            int[][] distance = MapQuality.distancesFrom(walkable(plan), plan.getEntrance());
            for (Position door : plan.getCourseDoors()) {
                assertTrue(distance[door.getRow()][door.getCol()] > 0, "course door, seed " + seed);
            }
            Position approach = plan.getExitApproach();
            assertTrue(distance[approach.getRow()][approach.getCol()] > 0, "exit approach, seed " + seed);
        }
    }

    @Test
    void theRouteToCmpt120IsShortAndOnWidePaving() {
        for (long seed = 0; seed < LAYOUTS; seed++) {
            MapQuality.Metrics metrics = MapQuality.measure(CampusGenerator.generate(seed));
            assertTrue(metrics.wideRouteToCourse120() > 0
                    && metrics.wideRouteToCourse120() <= MapQuality.MAX_ROUTE_TO_COURSE_120, "seed " + seed);
            assertTrue(metrics.gateToExit() > metrics.gateToCourse120() - 20);
        }
    }

    @Test
    void campusesAreMazelikeWithMostlyTwoTileWidePathsAndShortcuts() {
        for (long seed = 0; seed < LAYOUTS; seed++) {
            MapQuality.Metrics metrics = MapQuality.measure(CampusGenerator.generate(seed));
            assertTrue(metrics.wideShare() >= MapQuality.MIN_WIDE_SHARE, "wide paths, seed " + seed);
            assertTrue(metrics.largestOpenSquare() <= MapQuality.MAX_OPEN_SQUARE, "no big plazas, seed " + seed);
            assertTrue(metrics.walkablePercent() <= MapQuality.MAX_WALKABLE_PERCENT);
            assertTrue(metrics.shortcuts() >= MapQuality.MIN_SHORTCUTS, "a shortcut, seed " + seed);
        }
    }

    @Test
    void eachCampusHasATwoTileWidePassageThroughItsLandscaping() {
        int[][] passages = {{13, 15, 3, 2}, {8, 4, 4, 2}, {5, 10, 2, 4}, {5, 17, 2, 6}, {9, 21, 2, 5}};
        for (int seed = 0; seed < passages.length; seed++) {
            var plan = CampusGenerator.generate(seed);
            int[] p = passages[seed];
            for (int row = p[0]; row < p[0] + p[2]; row++) {
                for (int col = p[1]; col < p[1] + p[3]; col++) {
                    assertTrue(plan.isWalkable(row, col), "blocked passage on map " + seed + " at " + row + "," + col);
                }
            }
        }
    }

    @Test
    void blockingAnySingleTileOnARouteLeavesAnotherWayToEveryDoor() {
        for (long seed = 0; seed < LAYOUTS; seed++) {
            CampusPlan plan = CampusGenerator.generate(seed);
            boolean[][] mask = walkable(plan);
            for (Position door : plan.getCourseDoors()) {
                mask[door.getRow()][door.getCol()] = false;
            }
            mask[plan.getExit().getRow()][plan.getExit().getCol()] = false;
            Position gate = plan.getEntrance();
            Position firstStep = gate.translate(0, 1);
            List<Position> targets = new ArrayList<>(plan.getCourseApproaches());
            targets.add(plan.getExitApproach());
            for (Position target : targets) {
                for (int row = 1; row < plan.getRows() - 1; row++) {
                    for (int col = 1; col < plan.getCols() - 1; col++) {
                        Position blocked = new Position(row, col);
                        if (!mask[row][col] || blocked.equals(target) || blocked.equals(firstStep)) {
                            continue;
                        }
                        mask[row][col] = false;
                        int[][] distance = MapQuality.distancesFrom(mask, gate);
                        mask[row][col] = true;
                        assertTrue(distance[target.getRow()][target.getCol()] >= 0,
                                "blocking " + blocked + " cuts off " + target + " on seed " + seed);
                    }
                }
            }
        }
    }

    @Test
    void scenerySitsOnlyOnBlockedTiles() {
        for (long seed = 0; seed < LAYOUTS; seed++) {
            CampusPlan plan = CampusGenerator.generate(seed);
            for (int row = 0; row < plan.getRows(); row++) {
                for (int col = 0; col < plan.getCols(); col++) {
                    char symbol = plan.tile(row, col);
                    if ("TNsbflkiWhwp".indexOf(symbol) >= 0) {
                        assertFalse(plan.isWalkable(row, col), "scenery on a path at " + row + "," + col);
                    }
                }
            }
        }
    }

    @Test
    void theQuadHasACourtyardRingAroundThePool() {
        for (long seed = 0; seed < LAYOUTS; seed++) {
            CampusPlan plan = CampusGenerator.generate(seed);
            CampusPlan.Rect pool = plan.getPool();
            CampusPlan.Rect quad = plan.getQuad();
            for (int row = pool.row(); row < pool.row() + pool.rows(); row++) {
                for (int col = pool.col(); col < pool.col() + pool.cols(); col++) {
                    assertEquals(CampusPlan.POOL, plan.tile(row, col));
                }
            }
            for (int row = pool.row() - 1; row <= pool.row() + pool.rows(); row++) {
                for (int col = pool.col() - 1; col <= pool.col() + pool.cols(); col++) {
                    if (!pool.contains(row, col)) {
                        assertTrue(plan.isWalkable(row, col), "ring tile " + row + "," + col + " seed " + seed);
                    }
                }
            }
            assertTrue(quad.contains(pool.row(), pool.col()));
        }
    }
}

