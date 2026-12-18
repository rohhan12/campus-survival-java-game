package campussurvival.model;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The playable map: collisions come from the plan and pickups, hazards and professors are placed safely. */
class GameMapTest {
    private static final int SEEDS = 80;

    private static boolean[][] mask(GameMap map, boolean exitOpen) {
        boolean[][] mask = new boolean[map.getRows()][map.getCols()];
        for (int row = 0; row < mask.length; row++) {
            for (int col = 0; col < mask[row].length; col++) {
                mask[row][col] = map.isWalkable(new Position(row, col));
            }
        }
        Position exit = map.getExitPosition();
        mask[exit.getRow()][exit.getCol()] = exitOpen;
        return mask;
    }

    private static List<Position> hazards(GameMap map) {
        List<Position> all = new ArrayList<>(map.getFailedExamSpawns());
        all.addAll(map.getMissedDeadlineSpawns());
        all.addAll(map.getProfessorSpawns());
        return all;
    }

    @Test
    void collisionsMatchThePlanTileForTile() {
        for (long seed = 1; seed <= 20; seed++) {
            GameMap map = new GameMap(seed);
            CampusPlan plan = map.getPlan();
            assertEquals(plan.getRows(), map.getRows());
            assertEquals(plan.getCols(), map.getCols());
            for (int row = 0; row < map.getRows(); row++) {
                for (int col = 0; col < map.getCols(); col++) {
                    boolean exitDoor = plan.tile(row, col) == CampusPlan.EXIT;
                    assertEquals(plan.isWalkable(row, col) && !exitDoor, map.isWalkable(new Position(row, col)),
                            "tile " + row + "," + col + " seed " + seed);
                }
            }
            assertEquals(plan.getEntrance(), map.getEntrancePosition());
            assertEquals(plan.getExit(), map.getExitPosition());
            assertEquals(plan.getExitApproach(), map.getExitApproach());
        }
    }

    @Test
    void sameSeedReproducesTheCampusAndEveryPlacement() {
        GameMap first = new GameMap(257L);
        GameMap second = new GameMap(257L);
        assertEquals(first.getPlan().toAscii(), second.getPlan().toAscii());
        assertEquals(first.getRewardSpawns(), second.getRewardSpawns());
        assertEquals(first.getFailedExamSpawns(), second.getFailedExamSpawns());
        assertEquals(first.getMissedDeadlineSpawns(), second.getMissedDeadlineSpawns());
        assertEquals(first.getProfessorSpawns(), second.getProfessorSpawns());
        assertEquals(257L, first.getSeed());
        assertNotEquals(first.getPlan().toAscii(), new GameMap(258L).getPlan().toAscii());
    }

    @Test
    void unseededMapsUseTheFiveApprovedLayouts() {
        Set<String> layouts = new HashSet<>();
        for (long seed = 0; seed < 5; seed++) {
            layouts.add(CampusGenerator.generate(seed).toAscii());
        }
        for (int i = 0; i < 8; i++) {
            assertTrue(layouts.contains(new GameMap().getPlan().toAscii()));
        }
    }

    @Test
    void invalidCoordinatesAreSafelyRejected() {
        GameMap map = new GameMap(GameMap.DEFAULT_SEED);
        assertFalse(map.isValidRowCol(-1, 0));
        assertFalse(map.isValidRowCol(0, map.getCols()));
        assertFalse(map.isValidPosition(null));
        assertNull(map.getCell(new Position(map.getRows(), 0)));
        assertFalse(map.isWalkable(new Position(-3, -3)));
        assertTrue(map.isValidPosition(map.getEntrancePosition()));
    }

    @Test
    void exitWalkabilityTracksLockState() {
        GameMap map = new GameMap(3L);
        assertFalse(map.isExitUnlocked());
        assertFalse(map.isWalkable(map.getExitPosition()));
        map.setExitUnlocked(true);
        assertTrue(map.isWalkable(map.getExitPosition()));
        map.setExitUnlocked(false);
        assertFalse(map.isWalkable(map.getExitPosition()));
    }

    @Test
    void returnedPositionsCannotChangeStoredMapPositions() {
        GameMap map = new GameMap(4L);
        assertThrows(UnsupportedOperationException.class, () -> map.getRewardSpawns().set(5, new Position(0, 0)));
        assertThrows(UnsupportedOperationException.class, () -> map.getProfessorSpawns().clear());
        assertEquals(map.getRewardSpawns(), map.getRewardSpawns());
        assertEquals(map.getEntrancePosition(), map.getEntrancePosition());
        assertNotSame(map.getEntrancePosition(), map.getEntrancePosition());
    }

    @Test
    void doorsExitApproachAndEveryPickupAreReachable() {
        for (long seed = 1; seed <= SEEDS; seed++) {
            GameMap map = new GameMap(seed);
            int[][] distance = MapQuality.distancesFrom(mask(map, false), map.getEntrancePosition());
            for (Position door : map.getPlan().getCourseDoors()) {
                assertTrue(distance[door.getRow()][door.getCol()] > 0, "door, seed " + seed);
            }
            Position approach = map.getExitApproach();
            assertTrue(distance[approach.getRow()][approach.getCol()] > 0, "exit approach, seed " + seed);
            for (List<Position> group : List.of(map.getRewardSpawns(), hazards(map))) {
                for (Position position : group) {
                    assertTrue(distance[position.getRow()][position.getCol()] >= 0,
                            "unreachable " + position + " seed " + seed);
                }
            }
        }
    }

    @Test
    void enoughReachableCreditsToGraduateEvenAfterEveryPenalty() {
        for (long seed = 1; seed <= SEEDS; seed++) {
            GameMap map = new GameMap(seed);
            assertEquals(46, map.getRewardSpawns().size());
            assertEquals(3, map.getFailedExamSpawns().size());
            assertEquals(3, map.getMissedDeadlineSpawns().size());
            assertEquals(3, map.getProfessorSpawns().size());
            assertEquals(map.getPlan().getCourseDoors(), map.getRewardSpawns().subList(0, 3),
                    "the first three rewards are the course doors");
            int credits = (map.getRewardSpawns().size() - 3) * 3 + 3 * 3
                    - map.getFailedExamSpawns().size() * 4 - map.getMissedDeadlineSpawns().size() * 2;
            assertTrue(credits >= Game.GRADUATION_CREDITS, "credits " + credits + " seed " + seed);
            Game game = new Game(false);
            game.setMapSeed(seed);
            assertDoesNotThrow(() -> game.start(Difficulty.NORMAL), "the game accepts seed " + seed);
        }
    }

    @Test
    void placementsKeepEntrancesClearAndAreAllDistinct() {
        for (long seed = 1; seed <= SEEDS; seed++) {
            GameMap map = new GameMap(seed);
            CampusPlan plan = map.getPlan();
            Set<Position> all = new HashSet<>();
            List<Position> placed = new ArrayList<>(map.getRewardSpawns());
            placed.addAll(hazards(map));
            for (Position position : placed) {
                assertTrue(all.add(position), "two items share " + position + " seed " + seed);
                assertTrue(map.isWalkable(position), "item on a wall at " + position);
            }
            Position gate = map.getEntrancePosition();
            for (int dc = 1; dc <= 2; dc++) {
                assertFalse(all.contains(gate.translate(0, dc)), "tile inside the gate stays clear, seed " + seed);
            }
            List<Position> doors = new ArrayList<>(plan.getCourseDoors());
            doors.add(plan.getExit());
            for (Position door : doors) {
                for (int dr = 1; dr <= 2; dr++) {
                    for (int dc = -1; dc <= 1; dc++) {
                        Position apron = door.translate(dr, dc);
                        if (!plan.isWalkable(apron.getRow(), apron.getCol())) {
                            continue;
                        }
                        assertFalse(all.contains(apron), "pickup or hazard in front of door " + door + " seed " + seed);
                    }
                }
            }
            assertFalse(all.contains(plan.getExit()));
        }
    }

    @Test
    void professorsStartFarFromTheEntranceAndHazardsNeverTouch() {
        for (long seed = 1; seed <= SEEDS; seed++) {
            GameMap map = new GameMap(seed);
            int[][] distance = MapQuality.distancesFrom(mask(map, false), map.getEntrancePosition());
            for (Position professor : map.getProfessorSpawns()) {
                assertTrue(distance[professor.getRow()][professor.getCol()] >= MapQuality.MIN_PROFESSOR_DISTANCE,
                        "professor too close on seed " + seed);
            }
            List<Position> hazards = hazards(map);
            for (int i = 0; i < hazards.size(); i++) {
                for (int j = i + 1; j < hazards.size(); j++) {
                    Position a = hazards.get(i);
                    Position b = hazards.get(j);
                    assertTrue(Math.abs(a.getRow() - b.getRow()) + Math.abs(a.getCol() - b.getCol()) > 1);
                }
            }
        }
    }

    @Test
    void avoidingEveryHazardStillLeavesAlternateRoutes() {
        for (long seed = 1; seed <= SEEDS; seed++) {
            GameMap map = new GameMap(seed);
            boolean[][] floor = MapQuality.floor(map.getPlan());
            for (Position hazard : hazards(map)) {
                floor[hazard.getRow()][hazard.getCol()] = false;
            }
            assertTrue(new CampusRoutes(floor, map.getEntrancePosition().translate(0, 1)).isBiconnected(),
                    "hazards split the campus on seed " + seed);
        }
    }

    @Test
    void courseBuildingsAreNamedForHints() {
        GameMap map = new GameMap(1L);
        assertEquals("Computing Science Building", map.getBuildingName("CMPT 120"));
        assertEquals("Computing Lab", map.getBuildingName("CMPT 125"));
        assertEquals("Academic Quadrangle (AQ)", map.getBuildingName("CMPT 225"));
        assertEquals("", map.getBuildingName("MACM 101"));
    }

    @Test
    void playAndRetryEachBuildANewCampusAndAFixedSeedReproducesOne() {
        Game game = new Game(false);
        String previous = null;
        for (int run = 0; run < 20; run++) {
            game.start(Difficulty.NORMAL);
            String layout = game.getGameMap().getPlan().toAscii();
            assertNotEquals(previous, layout, "Play and Retry must switch layouts");
            previous = layout;
            game.quitToMenu();
        }
        game.setMapSeed(99L);
        game.start(Difficulty.NORMAL);
        String reproduced = game.getGameMap().getPlan().toAscii();
        game.start(Difficulty.HARD);
        assertEquals(reproduced, game.getGameMap().getPlan().toAscii());
        assertEquals(99L, game.getCurrentMapSeed());
    }
}
