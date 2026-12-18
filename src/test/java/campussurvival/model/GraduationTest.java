package campussurvival.model;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static campussurvival.model.GameTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

/** Integration tests for course progress, credits, exit access and winning. */
class GraduationTest {
    private Game game;

    @BeforeEach
    void setUp() {
        game = new Game();
    }

    @Test
    void everyCampusCanBeCompletedWithNormalMovementAndPickups() {
        for (long seed = 0; seed < 5; seed++) {
            game.setMapSeed(seed);
            game.start();
            assertFalse(game.moveStudent(Direction.UP), "the tree border blocks movement");
            passAllCourses(game);
            for (Reward reward : List.copyOf(game.getRewards())) {
                if (game.canGraduate()) {
                    break;
                }
                walkTo(game, reward.getPosition());
            }
            assertTrue(game.canGraduate(), "available pickups allow graduation on layout " + seed);
            walkTo(game, game.getGameMap().getExitApproach());
            assertTrue(game.moveStudent(Direction.UP));
            assertEquals(GameStatus.WIN, game.getStatus());
        }
    }

    @Test
    void creditsAloneDoNotUnlockTheExit() {
        game.getStudent().setCredits(120);
        game.advanceWorld();
        assertFalse(game.canGraduate());
        assertFalse(game.getGameMap().isExitUnlocked());
        assertFalse(game.getGameMap().isWalkable(game.getGameMap().getExitPosition()));
        assertTrue(game.getGraduationMessage().contains("3 core courses"));
    }

    @Test
    void oneUnpassedCourseStillPreventsGraduation() {
        for (int i = 0; i < 2; i++) {
            Course course = game.getCourses().get(i);
            walkTo(game, course.getPosition());
            game.beginCourse();
            game.answerCourse(game.getActiveQuestion().getAnswerIndex());
        }
        game.getStudent().setCredits(120);
        game.advanceWorld();
        assertEquals(2, game.getPassedCourseCount());
        assertFalse(game.canGraduate());
        assertFalse(game.getGameMap().isExitUnlocked());
        assertTrue(game.getGraduationMessage().contains("1 core course"));
    }

    @Test
    void allCoursesAt119CreditsStillLeaveTheExitLocked() {
        passAllCourses(game);
        game.getStudent().setCredits(119);
        game.advanceWorld();
        assertEquals(3, game.getPassedCourseCount());
        assertFalse(game.canGraduate());
        assertFalse(game.getGameMap().isExitUnlocked());
        assertTrue(game.getGraduationMessage().contains("1 credit"));
    }

    @Test
    void exactly120CreditsAndAllPassesUnlockTheExit() {
        passAllCourses(game);
        game.getStudent().setCredits(120);
        game.advanceWorld();
        assertTrue(game.canGraduate());
        assertTrue(game.getGameMap().isExitUnlocked());
        assertTrue(game.getGameMap().isWalkable(game.getGameMap().getExitPosition()));
        assertEquals(GameStatus.PLAYING, game.getStatus());
        assertFalse(game.checkWinCondition());
        assertEquals("Exit open - reach Graduation Hall", game.getGraduationMessage());
    }

    @Test
    void moreThan120CreditsAlsoSatisfyTheThreshold() {
        passAllCourses(game);
        game.getStudent().setCredits(121);
        game.advanceWorld();
        assertTrue(game.canGraduate());
        assertTrue(game.getGameMap().isExitUnlocked());
    }

    @Test
    void collectingEveryRegularPickupIsOptional() {
        passAllCourses(game);
        Position free = game.getGameMap().getEntrancePosition().translate(0, 1);
        game.getRewards().add(new RegularReward(free, 3));
        game.getStudent().setCredits(120);
        game.advanceWorld();
        assertFalse(game.getRewards().isEmpty());
        assertTrue(game.canGraduate());
        assertTrue(game.getGameMap().isExitUnlocked());
    }

    @Test
    void collectingAPenaltyRelocksTheExit() {
        passAllCourses(game);
        game.getStudent().setCredits(120);
        game.advanceWorld();
        assertTrue(game.getGameMap().isExitUnlocked());
        Penalty penalty = game.getPenalties().get(0);
        int change = penalty.getAmount();
        Direction direction = standBeside(game, penalty.getPosition());
        assertTrue(game.moveStudent(direction));
        assertEquals(120 + change, game.getStudent().getCredits());
        assertEquals(3, game.getPassedCourseCount());
        assertFalse(game.canGraduate());
        assertFalse(game.getGameMap().isExitUnlocked());
        assertFalse(game.getGameMap().isWalkable(game.getGameMap().getExitPosition()));
    }

    @Test
    void enteringLockedExitCannotWin() {
        GameMap map = game.getGameMap();
        game.getStudent().setPosition(map.getExitPosition().translate(0, -1));
        assertFalse(game.moveStudent(Direction.RIGHT));
        assertFalse(game.checkWinCondition());
        assertEquals(GameStatus.PLAYING, game.getStatus());
    }

    @Test
    void enteringOpenExitWinsAndStopsFurtherUpdates() {
        passAllCourses(game);
        game.getStudent().setCredits(120);
        game.advanceWorld();
        GameMap map = game.getGameMap();
        game.getStudent().setPosition(map.getExitPosition().translate(0, -1));
        assertTrue(game.moveStudent(Direction.RIGHT));
        assertEquals(GameStatus.WIN, game.getStatus());
        assertTrue(game.checkWinCondition());
        assertEquals(map.getExitPosition(), game.getStudent().getPosition());
        int ticks = game.getTickCount();
        int credits = game.getStudent().getCredits();
        game.advanceWorld();
        assertFalse(game.moveStudent(Direction.LEFT));
        assertEquals(ticks, game.getTickCount());
        assertEquals(credits, game.getStudent().getCredits());
        assertEquals(map.getExitPosition(), game.getStudent().getPosition());
    }
}
