package campussurvival.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Boundary checks for professor start delays and movement schedules. */
class DifficultyTest {
    @Test
    void normalIsTheDefaultDifficulty() {
        assertEquals(Difficulty.NORMAL, new Game().getDifficulty());
        assertEquals(Difficulty.NORMAL, new Game(false).getDifficulty());
    }

    @Test
    void eachDifficultyHasTheExpectedStartDelayAndInterval() {
        assertSchedule(Difficulty.EASY, 8, 3);
        assertSchedule(Difficulty.NORMAL, 6, 2);
        assertSchedule(Difficulty.HARD, 4, 1);
    }

    @Test
    void movementScheduleIncludesTheFirstAllowedTick() {
        for (Difficulty difficulty : Difficulty.values()) {
            int start = difficulty.getProfessorStartDelayTicks();
            int interval = difficulty.getProfessorMoveIntervalTicks();
            assertFalse(difficulty.shouldProfessorsMove(-1));
            for (int tick = 0; tick < start; tick++) {
                assertFalse(difficulty.shouldProfessorsMove(tick), difficulty + " tick " + tick);
            }
            assertTrue(difficulty.shouldProfessorsMove(start));
            assertTrue(difficulty.shouldProfessorsMove(start + interval));
            for (int tick = start + 1; tick < start + interval; tick++) {
                assertFalse(difficulty.shouldProfessorsMove(tick));
            }
        }
    }

    @Test
    void startingAndRestartingPreservesTheSelectedDifficulty() {
        Game game = new Game(false);
        for (Difficulty difficulty : Difficulty.values()) {
            game.start(difficulty);
            assertEquals(difficulty, game.getDifficulty());
            assertEquals(GameStatus.PLAYING, game.getStatus());
            game.start();
            assertEquals(difficulty, game.getDifficulty());
        }
    }

    @Test
    void nullDifficultyUsesNormal() {
        Game game = new Game(false);
        game.start(Difficulty.HARD);
        game.start(null);
        assertEquals(Difficulty.NORMAL, game.getDifficulty());
    }

    private void assertSchedule(Difficulty difficulty, int start, int interval) {
        assertEquals(start, difficulty.getProfessorStartDelayTicks());
        assertEquals(interval, difficulty.getProfessorMoveIntervalTicks());
        assertFalse(difficulty.getDisplayName().isBlank());
        assertFalse(difficulty.getDescription().isBlank());
        assertEquals(difficulty.getDisplayName(), difficulty.toString());
    }
}
