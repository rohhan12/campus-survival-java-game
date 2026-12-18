package campussurvival.model;

import java.util.List;
import org.junit.jupiter.api.Test;

import static campussurvival.model.GameTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

/** Tests session initialization, restart, state transitions and world-clock values. */
class GameResetTest {
    @Test
    void menuConstructionDefersTheFirstRun() {
        Game game = new Game(false);
        assertEquals(GameStatus.MENU, game.getStatus());
        assertNull(game.getGameMap());
        assertNull(game.getStudent());
        assertTrue(game.getCourses().isEmpty());
        assertEquals(Difficulty.NORMAL, game.getDifficulty());
        assertFalse(game.canGraduate());
        assertNull(game.getNearbyCourse());
        assertEquals("Start a game to begin.", game.getGraduationMessage());
        assertEquals("00:00", game.getFormattedElapsedTime());
        game.advanceWorld();
        assertEquals(0, game.getTickCount());
        assertFalse(game.moveStudent(Direction.RIGHT));
        assertNull(game.beginCourse());
    }

    @Test
    void newGameBuildsACompleteFreshSession() {
        Game game = new Game();
        assertEquals(GameStatus.PLAYING, game.getStatus());
        assertEquals(game.getGameMap().getEntrancePosition(), game.getStudent().getPosition());
        assertEquals(0, game.getStudent().getCredits());
        assertEquals(0, game.getTickCount());
        assertEquals(43, game.getRewards().size());
        assertEquals(43, game.getTotalInitialRewards());
        assertEquals(6, game.getPenalties().size());
        assertEquals(3, game.getProfessors().size());
        assertEquals(3, game.getCourses().size());
        assertTrue(game.getBonusRewards().isEmpty());
        assertEquals("", game.getLoseReason());
        assertFalse(game.getGameMap().isExitUnlocked());
        assertThrows(UnsupportedOperationException.class, () -> game.getCourses().clear());
    }

    @Test
    void restartRestoresItemsCoursesCreditsAndClock() {
        Game game = new Game();
        passAllCourses(game);
        List<Course> oldCourses = game.getCourses();
        GameMap oldMap = game.getGameMap();
        Student oldStudent = game.getStudent();
        game.getRewards().clear();
        game.getPenalties().clear();
        game.getProfessors().clear();
        game.getBonusRewards().add(new BonusReward(oldMap.getEntrancePosition(), BonusType.INTERNSHIP));
        game.getStudent().setCredits(120);
        game.advanceWorld();
        assertTrue(game.getGameMap().isExitUnlocked());

        game.start();
        assertNotSame(oldMap, game.getGameMap());
        assertNotSame(oldStudent, game.getStudent());
        assertNotSame(oldCourses.get(0), game.getCourses().get(0));
        assertEquals(0, game.getPassedCourseCount());
        assertTrue(game.getCourses().stream().allMatch(course -> course.getAttempts() == 0));
        assertEquals(0, game.getStudent().getCredits());
        assertEquals(0, game.getTickCount());
        assertEquals(43, game.getRewards().size());
        assertEquals(6, game.getPenalties().size());
        assertEquals(3, game.getProfessors().size());
        assertTrue(game.getBonusRewards().isEmpty());
        assertFalse(game.getGameMap().isExitUnlocked());
        assertEquals(GameStatus.PLAYING, game.getStatus());
        assertEquals(game.getGameMap().getEntrancePosition(), game.getStudent().getPosition());
    }

    @Test
    void restartRecoversFromLossAndKeepsDifficulty() {
        Game game = new Game(false);
        game.start(Difficulty.HARD);
        game.getStudent().setCredits(-1);
        assertTrue(game.checkLoseCondition());
        assertEquals(GameStatus.LOSE, game.getStatus());
        assertFalse(game.getLoseReason().isBlank());
        game.start();
        assertEquals(Difficulty.HARD, game.getDifficulty());
        assertEquals(GameStatus.PLAYING, game.getStatus());
        assertEquals("", game.getLoseReason());
        assertEquals(0, game.getStudent().getCredits());
        game.start(null);
        assertEquals(Difficulty.NORMAL, game.getDifficulty());
    }

    @Test
    void leavingAQuestionForTheMenuClearsTheActiveAttempt() {
        Game game = new Game();
        walkTo(game, game.getCourses().get(0).getPosition());
        game.beginCourse();
        assertEquals(GameStatus.STUDYING, game.getStatus());
        game.quitToMenu();
        assertEquals(GameStatus.MENU, game.getStatus());
        assertNull(game.getActiveCourse());
        assertNull(game.getActiveQuestion());
        Position position = game.getStudent().getPosition();
        game.advanceWorld();
        assertFalse(game.moveStudent(Direction.RIGHT));
        assertFalse(game.answerCourse(0));
        assertEquals(0, game.getTickCount());
        assertEquals(position, game.getStudent().getPosition());
        game.cancelCourse();
        assertEquals(GameStatus.MENU, game.getStatus());
        game.start();
        assertEquals(GameStatus.PLAYING, game.getStatus());
        assertEquals(0, game.getPassedCourseCount());
    }

    @Test
    void twoWorldTicksEqualOneElapsedSecond() {
        Game game = new Game();
        game.getProfessors().clear();
        game.advanceWorld();
        assertEquals(1, game.getTickCount());
        assertEquals("00:00", game.getFormattedElapsedTime());
        game.advanceWorld();
        assertEquals("00:01", game.getFormattedElapsedTime());
        for (int i = 0; i < 120; i++) {
            game.advanceWorld();
        }
        assertEquals(122, game.getTickCount());
        assertEquals("01:01", game.getFormattedElapsedTime());
    }
}
