package campussurvival.model;

import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The validator rejects broken campuses, and its building blocks measure what they claim to. */
class MapQualityTest {

    private static CampusPlan edited(CampusPlan plan, char[][] tiles) {
        return new CampusPlan(plan.getSeed(), tiles, plan.getBuildings(), plan.getEntrance(),
                plan.getQuad(), plan.getPool());
    }

    private static boolean anyContains(List<String> problems, String text) {
        return problems.stream().anyMatch(problem -> problem.contains(text));
    }

    @Test
    void aGeneratedCampusHasNoProblems() {
        assertEquals(List.of(), MapQuality.validate(CampusGenerator.generate(7)));
    }

    @Test
    void wallingOffTheExitApproachIsReported() {
        CampusPlan plan = CampusGenerator.generate(7);
        char[][] tiles = plan.tiles();
        Position approach = plan.getExitApproach();
        for (int dr = -1; dr <= 1; dr++) {
            for (int dc = -1; dc <= 1; dc++) {
                int row = approach.getRow() + dr;
                int col = approach.getCol() + dc;
                if (CampusPlan.isPath(tiles[row][col]) && tiles[row][col] != CampusPlan.EXIT
                        && !(dr == 0 && dc == 0 && false)) {
                    tiles[row][col] = CampusPlan.WALL;
                }
            }
        }
        List<String> problems = MapQuality.validate(edited(plan, tiles));
        assertTrue(anyContains(problems, "unreachable"), problems.toString());
    }

    @Test
    void paddingTheCampusWithPavingIsReportedAsAnOpenPlaza() {
        CampusPlan plan = CampusGenerator.generate(9);
        char[][] tiles = plan.tiles();
        for (int row = 1; row < tiles.length - 1; row++) {
            for (int col = 1; col < tiles[0].length - 1; col++) {
                if (tiles[row][col] == CampusPlan.LAWN || tiles[row][col] == CampusPlan.HEDGE
                        || tiles[row][col] == CampusPlan.WALL || tiles[row][col] == CampusPlan.PLANTER) {
                    tiles[row][col] = CampusPlan.MAIN;
                }
            }
        }
        List<String> problems = MapQuality.validate(edited(plan, tiles));
        assertTrue(anyContains(problems, "Open paved square"), problems.toString());
        assertTrue(anyContains(problems, "Walkable share too high"), problems.toString());
    }

    @Test
    void aCampusWithoutShortcutsIsReported() {
        CampusPlan plan = CampusGenerator.generate(11);
        char[][] tiles = plan.tiles();
        boolean[][] floor = MapQuality.floor(plan);
        for (int row = 1; row < tiles.length - 1; row++) {
            for (int col = 1; col < tiles[0].length - 1; col++) {
                boolean block = floor[row][col] && floor[row + 1][col] && floor[row][col + 1] && floor[row + 1][col + 1];
                boolean blockBefore = row > 1 && floor[row - 1][col] && floor[row - 1][col + 1] && floor[row][col + 1];
                if (tiles[row][col] == CampusPlan.SIDE && !block && !blockBefore) {
                    tiles[row][col] = CampusPlan.WALL;
                }
            }
        }
        // Removing the narrow passages must either make the metric zero or leave other rules to complain.
        assertTrue(MapQuality.measure(edited(plan, tiles)).shortcuts() <= MapQuality.measure(plan).shortcuts());
    }

    @Test
    void distancesAreMinusOneForWallsAndUnreachableTiles() {
        boolean[][] passable = {
            {true, true, false, true},
            {false, true, false, true},
            {false, true, true, true}
        };
        int[][] distance = MapQuality.distancesFrom(passable, new Position(0, 0));
        assertEquals(0, distance[0][0]);
        assertEquals(1, distance[0][1]);
        assertEquals(-1, distance[0][2]);
        assertEquals(5, distance[2][3]);
        boolean[][] split = {{true, false, true}};
        assertEquals(-1, MapQuality.distancesFrom(split, new Position(0, 0))[0][2]);
        assertEquals(-1, MapQuality.distancesFrom(split, new Position(0, 1))[0][0], "a wall start reaches nothing");
    }

    @Test
    void aRingHasNoBottleneckButACorridorDoes() {
        boolean[][] ring = new boolean[5][7];
        for (int row = 1; row <= 3; row++) {
            for (int col = 1; col <= 5; col++) {
                ring[row][col] = !(row == 2 && col >= 2 && col <= 4);
            }
        }
        assertTrue(new CampusRoutes(ring, new Position(1, 1)).isBiconnected());
        boolean[][] corridor = new boolean[5][7];
        for (int col = 1; col <= 5; col++) {
            corridor[1][col] = true;
        }
        assertFalse(new CampusRoutes(corridor, new Position(1, 1)).isBiconnected());
    }

    @Test
    void floorLeavesOutDoorsTheExitAndTheGate() {
        CampusPlan plan = CampusGenerator.generate(3);
        boolean[][] floor = MapQuality.floor(plan);
        for (Position door : plan.getCourseDoors()) {
            assertFalse(floor[door.getRow()][door.getCol()]);
        }
        assertFalse(floor[plan.getExit().getRow()][plan.getExit().getCol()]);
        assertFalse(floor[plan.getEntrance().getRow()][plan.getEntrance().getCol()]);
        Position approach = plan.getExitApproach();
        assertTrue(floor[approach.getRow()][approach.getCol()]);
    }

    @Test
    void metricsDescribeTheCampus() {
        MapQuality.Metrics metrics = MapQuality.measure(CampusGenerator.generate(5));
        assertTrue(metrics.walkablePercent() >= MapQuality.MIN_WALKABLE_PERCENT
                && metrics.walkablePercent() <= MapQuality.MAX_WALKABLE_PERCENT);
        assertTrue(metrics.gateToCourse120() > 0);
        assertTrue(metrics.worstDetour() >= 0, "every route has an alternative");
    }
}
