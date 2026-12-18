package campussurvival.model;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static campussurvival.model.GameTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

/** Integration tests joining course stations, student input and game state. */
class CourseAttemptTest {
    private Game game;
    private Course first;

    @BeforeEach
    void setUp() {
        game = new Game();
        first = game.getCourses().get(0);
    }

    @Test
    void requiresAStationUnderTheStudent() {
        assertNull(game.beginCourse());
        assertEquals(GameStatus.PLAYING, game.getStatus());
        assertTrue(game.getRecentEvent().contains("Stand on a numbered course tile"));
        assertNull(game.getActiveCourse());
        assertNull(game.getActiveQuestion());
    }

    @Test
    void openingAQuestionFreezesWorldAndMovement() {
        walkTo(game, first.getPosition());
        Position position = game.getStudent().getPosition();
        int ticks = game.getTickCount();
        assertSame(first, game.beginCourse());
        assertEquals(GameStatus.STUDYING, game.getStatus());
        assertSame(first, game.getActiveCourse());
        assertSame(first.getQuestions().get(0), game.getActiveQuestion());
        assertSame(first, game.getNearbyCourse());
        assertFalse(game.canAttempt(first));
        game.advanceWorld();
        assertFalse(game.moveStudent(Direction.RIGHT));
        assertEquals(ticks, game.getTickCount());
        assertEquals(position, game.getStudent().getPosition());
        assertNull(game.beginCourse());
    }

    @Test
    void cancellationRecordsNoAttemptAndAllowsReopening() {
        walkTo(game, first.getPosition());
        int credits = game.getStudent().getCredits();
        game.beginCourse();
        Question question = game.getActiveQuestion();
        game.cancelCourse();
        assertEquals(GameStatus.PLAYING, game.getStatus());
        assertEquals(0, first.getAttempts());
        assertFalse(first.isPassed());
        assertEquals(credits, game.getStudent().getCredits());
        assertNull(game.getActiveCourse());
        assertNull(game.getActiveQuestion());
        assertSame(first, game.beginCourse());
        assertSame(question, game.getActiveQuestion());
    }

    @Test
    void invalidAnswersKeepTheCurrentAttemptUnchanged() {
        walkTo(game, first.getPosition());
        game.beginCourse();
        Question question = game.getActiveQuestion();
        int credits = game.getStudent().getCredits();
        assertFalse(game.answerCourse(-1));
        assertFalse(game.answerCourse(question.getOptions().size()));
        assertEquals(GameStatus.STUDYING, game.getStatus());
        assertSame(question, game.getActiveQuestion());
        assertSame(first, game.getActiveCourse());
        assertEquals(0, first.getAttempts());
        assertEquals(credits, game.getStudent().getCredits());
    }

    @Test
    void rejectsAnAnswerWithoutAnActiveQuestion() {
        assertFalse(game.answerCourse(0));
        assertEquals(0, first.getAttempts());
        assertEquals(GameStatus.PLAYING, game.getStatus());
    }

    @Test
    void movingOffTheStationInvalidatesTheAnswer() {
        walkTo(game, first.getPosition());
        game.beginCourse();
        int answer = game.getActiveQuestion().getAnswerIndex();
        game.getStudent().setPosition(game.getGameMap().getEntrancePosition());
        assertFalse(game.answerCourse(answer));
        assertFalse(first.isPassed());
        assertEquals(0, first.getAttempts());
        game.cancelCourse();
        assertEquals(GameStatus.PLAYING, game.getStatus());
    }

    @Test
    void failureRequiresLeavingBeforeTheNextQuestion() {
        walkTo(game, first.getPosition());
        int credits = game.getStudent().getCredits();
        game.beginCourse();
        Question originalQuestion = game.getActiveQuestion();
        int wrongAnswer = (originalQuestion.getAnswerIndex() + 1) % 4;
        assertTrue(game.answerCourse(wrongAnswer));
        assertEquals(1, first.getAttempts());
        assertEquals("Failed", first.getStatus());
        assertFalse(first.isPassed());
        assertEquals(credits, game.getStudent().getCredits());
        assertFalse(game.isRecentEventGood());
        assertEquals(0, game.getRecentEventAmount());
        assertNull(game.beginCourse());
        assertTrue(game.getCourseLockReason(first).contains("Leave this tile"));
        assertFalse(game.isPrerequisiteLocked(first));

        walkTo(game, game.getGameMap().getEntrancePosition());
        walkTo(game, first.getPosition());
        assertSame(first, game.beginCourse());
        assertSame(first.getQuestions().get(1), game.getActiveQuestion());
        assertNotSame(originalQuestion, game.getActiveQuestion());
    }

    @Test
    void retriesCycleThroughTheQuestionBank() {
        walkTo(game, first.getPosition());
        for (int attempt = 0; attempt < first.getQuestions().size(); attempt++) {
            assertSame(first, game.beginCourse());
            Question question = game.getActiveQuestion();
            assertSame(first.getQuestions().get(attempt), question);
            assertTrue(game.answerCourse((question.getAnswerIndex() + 1) % 4));
            walkTo(game, game.getGameMap().getEntrancePosition());
            walkTo(game, first.getPosition());
        }
        assertEquals(3, first.getAttempts());
        assertFalse(first.isPassed());
        assertSame(first, game.beginCourse());
        assertSame(first.getQuestions().get(0), game.getActiveQuestion());
    }

    @Test
    void newRunsContinueTheCourseQuestionRotation() {
        Set<String> seen = new HashSet<>();
        String initialPrompt = first.getQuestions().get(0).getText();
        for (int run = 0; run < 3; run++) {
            Course course = game.getCourses().get(0);
            assertEquals(0, course.getAttempts());
            walkTo(game, course.getPosition());
            assertSame(course, game.beginCourse());
            Question question = game.getActiveQuestion();
            assertTrue(seen.add(question.getText()), "Each new run should use the next question");
            assertTrue(game.answerCourse(question.getAnswerIndex()));
            game.quitToMenu();
            game.start();
        }

        Course course = game.getCourses().get(0);
        walkTo(game, course.getPosition());
        assertSame(course, game.beginCourse());
        assertEquals(initialPrompt, game.getActiveQuestion().getText());
    }

    @Test
    void passingAwardsThreeCreditsOnlyOnce() {
        walkTo(game, first.getPosition());
        int credits = game.getStudent().getCredits();
        game.beginCourse();
        assertTrue(game.answerCourse(game.getActiveQuestion().getAnswerIndex()));
        assertTrue(first.isPassed());
        assertEquals(credits + 3, game.getStudent().getCredits());
        assertEquals(1, first.getAttempts());
        assertEquals(1, game.getPassedCourseCount());
        assertEquals(3, game.getRecentEventAmount());
        assertTrue(game.isRecentEventGood());
        assertTrue(game.getRecentEvent().contains("Unlocked: CMPT 125"));
        assertNull(game.beginCourse());
        assertFalse(game.answerCourse(0));
        assertEquals(credits + 3, game.getStudent().getCredits());
        assertEquals(1, first.getAttempts());
        assertEquals("Course already passed.", game.getCourseLockReason(first));
    }

    @Test
    void prerequisitesUnlockInOrderWithoutPassingOtherCourses() {
        Course second = game.getCourses().get(1);
        Course third = game.getCourses().get(2);
        assertFalse(game.isPrerequisiteLocked(first));
        assertTrue(game.isPrerequisiteLocked(second));
        assertTrue(game.isPrerequisiteLocked(third));
        walkTo(game, second.getPosition());
        assertNull(game.beginCourse());
        assertTrue(game.getCourseLockReason(second).contains("CMPT 120"));
        assertTrue(game.getCourseLockReason(third).contains("CMPT 125"));
        assertFalse(game.getCourseLockReason(third).contains("MACM 101"));

        walkTo(game, first.getPosition());
        game.beginCourse();
        game.answerCourse(game.getActiveQuestion().getAnswerIndex());
        assertTrue(game.canAttempt(second));
        assertFalse(game.isPrerequisiteLocked(second));
        assertFalse(second.isPassed());
        assertFalse(game.canAttempt(third));
        walkTo(game, second.getPosition());
        game.beginCourse();
        game.answerCourse(game.getActiveQuestion().getAnswerIndex());
        assertTrue(game.canAttempt(third));
        assertFalse(game.isPrerequisiteLocked(third));
        assertFalse(third.isPassed());
        assertEquals(2, game.getPassedCourseCount());
    }

    @Test
    void professorsResumeChasingOnTheThirdTickAfterAnAnswer() {
        game.setMapSeed(4L);
        game.start(Difficulty.HARD);
        game.getProfessors().clear();
        for (int tick = 0; tick < Difficulty.HARD.getProfessorStartDelayTicks(); tick++) {
            game.advanceWorld();
        }
        Course course = game.getCourses().get(0);
        Position station = course.getPosition();
        Position approach = station.translate(1, 0);
        Position start = station.translate(2, 0);
        game.getGameMap().getCell(approach).setWalkable(true);
        game.getGameMap().getCell(start).setWalkable(true);
        Professor professor = new Professor(start, "Prof. Test");
        game.getProfessors().add(professor);
        game.getStudent().setPosition(station);
        assertSame(course, game.beginCourse());
        assertTrue(game.answerCourse(game.getActiveQuestion().getAnswerIndex()));

        game.advanceWorld();
        assertEquals(start, professor.getPosition());
        game.advanceWorld();
        assertEquals(start, professor.getPosition());
        game.advanceWorld();
        assertEquals(approach, professor.getPosition());
    }

    @Test
    void rejectsCoursesOutsideTheCurrentRun() {
        Course foreign = CourseCatalog.create(game.getGameMap().getRewardSpawns()).get(0);
        assertFalse(game.canAttempt(foreign));
        assertFalse(game.canAttempt(null));
        assertTrue(game.getCourseLockReason(foreign).contains("not part of the current run"));
        assertTrue(game.getCourseLockReason(null).contains("not part of the current run"));
    }
}
