package campussurvival.controller;

import campussurvival.audio.SoundManager;
import campussurvival.model.*;
import campussurvival.ui.GameWindow;
import campussurvival.ui.CourseDialog;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.JButton;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JRadioButton;
import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.WindowEvent;
import java.io.BufferedInputStream;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

/** Controller/model/view integration using hidden windows and deterministic timer callbacks. */
class GameControllerTest {
    private Fixture fixture;
    @TempDir
    Path directory;

    @AfterEach
    void closeWindowAndStopTimers() throws Exception {
        if (fixture != null) {
            SwingUtilities.invokeAndWait(() -> {
                fixture.controller.quitToMenu();
                fixture.window.dispose();
            });
        }
    }

    @Test
    void requiresAModelAndSoundService() {
        assertThrows(NullPointerException.class, () -> new GameController(null));
        assertThrows(NullPointerException.class, () -> new GameController(new Game(false), null, System::nanoTime,
                new HighScoreManager(directory.resolve("scores.txt"))));
    }

    @Test
    void controllerStartsWithStoppedTimers() throws Exception {
        withGame(f -> {
            assertFalse(f.controller.isPaused());
            assertFalse(f.timer("gameTimer").isRunning());
            assertFalse(f.timer("moveTimer").isRunning());
            assertEquals(GameStatus.MENU, f.game.getStatus());
            assertThrows(IllegalStateException.class, () -> f.controller.setView(f.window));
        });
    }

    @Test
    void tapMovesOnceAndHeldMovementStartsAfterItsDelay() throws Exception {
        withGame(f -> {
            f.start();
            Timer movement = f.timer("moveTimer");
            assertEquals(240, movement.getInitialDelay());
            assertEquals(160, movement.getDelay());
            f.press(KeyEvent.VK_RIGHT);
            assertEquals(new Position(1, 2), f.game.getStudent().getPosition());
            f.press(KeyEvent.VK_RIGHT); // Operating-system repeat for the same held key.
            assertEquals(new Position(1, 2), f.game.getStudent().getPosition());
            assertTrue(movement.isRunning());
            f.fire("moveTimer");
            assertEquals(new Position(1, 3), f.game.getStudent().getPosition());
            f.release(KeyEvent.VK_RIGHT);
            assertFalse(movement.isRunning());
            f.press(KeyEvent.VK_RIGHT); // A separate quick tap must move immediately.
            assertEquals(new Position(1, 4), f.game.getStudent().getPosition());
            assertEquals(0, f.game.getTickCount());
        });
    }

    @Test
    void newestDirectionTakesPriorityAndReleaseRestoresPreviousKey() throws Exception {
        withGame(f -> {
            f.start();
            f.press(KeyEvent.VK_RIGHT);
            f.press(KeyEvent.VK_DOWN);
            assertEquals(new Position(1, 2), f.game.getStudent().getPosition());
            f.fire("moveTimer");
            assertEquals(new Position(2, 2), f.game.getStudent().getPosition());
            f.release(KeyEvent.VK_DOWN);
            f.fire("moveTimer");
            assertEquals(new Position(2, 3), f.game.getStudent().getPosition());
            f.release(KeyEvent.VK_RIGHT);
            assertFalse(f.timer("moveTimer").isRunning());
        });
    }

    @Test
    void sameDirectionAliasAndOsRepeatsDoNotAddImmediateSteps() throws Exception {
        withGame(f -> {
            f.start();
            f.press(KeyEvent.VK_RIGHT);
            for (int i = 0; i < 10; i++) f.press(KeyEvent.VK_RIGHT);
            f.press(KeyEvent.VK_D);
            assertEquals(new Position(1, 2), f.game.getStudent().getPosition());
            f.release(KeyEvent.VK_RIGHT);
            f.release(KeyEvent.VK_D);
            assertFalse(f.timer("moveTimer").isRunning());
            f.fire("moveTimer"); // A callback already queued before release cannot move again.
            assertEquals(new Position(1, 2), f.game.getStudent().getPosition());
        });
    }

    @Test
    void earlyOrDuplicateTimerCallbacksCannotAddASecondStep() throws Exception {
        withGame(f -> {
            f.start();
            f.press(KeyEvent.VK_RIGHT);
            f.nowNanos[0] += 239_000_000L;
            f.fireNow("moveTimer");
            assertEquals(new Position(1, 2), f.game.getStudent().getPosition());
            f.nowNanos[0] += 1_000_000L;
            f.fireNow("moveTimer");
            assertEquals(new Position(1, 3), f.game.getStudent().getPosition());
            f.fireNow("moveTimer");
            assertEquals(new Position(1, 3), f.game.getStudent().getPosition());
            f.release(KeyEvent.VK_RIGHT);
            f.press(KeyEvent.VK_RIGHT);
            f.fireNow("moveTimer"); // An old queued event after a fresh tap is too early.
            assertEquals(new Position(1, 4), f.game.getStudent().getPosition());
        });
    }

    @Test
    void aQuickTurnTapSurvivesReleaseUntilTheNextStep() throws Exception {
        withGame(f -> {
            f.start();
            f.press(KeyEvent.VK_RIGHT);
            f.press(KeyEvent.VK_DOWN);
            f.release(KeyEvent.VK_DOWN);
            f.release(KeyEvent.VK_RIGHT);
            assertEquals(new Position(1, 2), f.game.getStudent().getPosition());
            f.fire("moveTimer");
            assertEquals(new Position(2, 2), f.game.getStudent().getPosition());
            assertFalse(f.timer("moveTimer").isRunning());
            f.fire("moveTimer");
            assertEquals(new Position(2, 2), f.game.getStudent().getPosition());
        });
    }

    @Test
    void blockedTurnKeepsGoingAndTurnsAtTheNextOpening() throws Exception {
        withGame(f -> {
            f.start();
            f.game.getGameMap().getCell(new Position(2, 2)).setWalkable(false);
            f.press(KeyEvent.VK_RIGHT);
            f.press(KeyEvent.VK_DOWN);
            f.release(KeyEvent.VK_DOWN);
            f.fire("moveTimer");
            assertEquals(new Position(1, 3), f.game.getStudent().getPosition());
            f.fire("moveTimer");
            assertEquals(new Position(2, 3), f.game.getStudent().getPosition());
            f.release(KeyEvent.VK_RIGHT);
            assertFalse(f.timer("moveTimer").isRunning());
        });
    }

    @Test
    void pausingCancelsAPendingCornerTurn() throws Exception {
        withGame(f -> {
            f.start();
            f.press(KeyEvent.VK_RIGHT);
            f.press(KeyEvent.VK_DOWN);
            f.controller.togglePause();
            f.controller.togglePause();
            f.fire("moveTimer");
            assertEquals(new Position(1, 2), f.game.getStudent().getPosition());
        });
    }

    @Test
    void pauseStopsTimersAndResumingClearsOldMovement() throws Exception {
        withGame(f -> {
            f.start();
            f.press(KeyEvent.VK_D);
            Position stopped = f.game.getStudent().getPosition();
            f.press(KeyEvent.VK_P);
            assertTrue(f.controller.isPaused());
            assertTrue(f.window.paused);
            assertFalse(f.timer("gameTimer").isRunning());
            assertFalse(f.timer("moveTimer").isRunning());
            f.press(KeyEvent.VK_W);
            assertEquals(stopped, f.game.getStudent().getPosition());
            f.press(KeyEvent.VK_P); // Repeated key-down cannot toggle twice.
            assertTrue(f.controller.isPaused());
            f.release(KeyEvent.VK_P);
            f.press(KeyEvent.VK_P);
            assertFalse(f.controller.isPaused());
            assertTrue(f.timer("gameTimer").isRunning());
            assertFalse(f.timer("moveTimer").isRunning());
            f.press(KeyEvent.VK_D);
            assertEquals(stopped.translate(0, 1), f.game.getStudent().getPosition());
        });
    }

    @Test
    void losingWindowFocusPausesAndClearsHeldKeys() throws Exception {
        withGame(f -> {
            f.start();
            f.press(KeyEvent.VK_RIGHT);
            for (var listener : f.window.getWindowListeners()) {
                listener.windowDeactivated(new WindowEvent(f.window, WindowEvent.WINDOW_DEACTIVATED));
            }
            assertTrue(f.controller.isPaused());
            assertFalse(f.timer("gameTimer").isRunning());
            assertFalse(f.timer("moveTimer").isRunning());
            f.controller.togglePause();
            Position position = f.game.getStudent().getPosition();
            f.press(KeyEvent.VK_RIGHT);
            assertEquals(position.translate(0, 1), f.game.getStudent().getPosition());
        });
    }

    @Test
    void courseDialogFreezesWorldAndIgnoresConflictingCommands() throws Exception {
        withGame(f -> {
            f.start();
            f.game.getStudent().setPosition(f.game.getCourses().get(0).getPosition());
            GameMap originalMap = f.game.getGameMap();
            f.window.onQuestion = () -> {
                assertEquals(GameStatus.STUDYING, f.game.getStatus());
                assertFalse(f.timer("gameTimer").isRunning());
                assertFalse(f.timer("moveTimer").isRunning());
                f.controller.startNewGame();
                f.controller.quitToMenu();
                f.controller.attemptCourse();
                f.controller.showCourses();
                f.controller.togglePause();
                assertSame(originalMap, f.game.getGameMap());
                assertFalse(f.controller.isPaused());
            };
            f.press(KeyEvent.VK_E);
            f.press(KeyEvent.VK_E);
            assertEquals(1, f.window.questions);
            assertEquals(0, f.game.getCourses().get(0).getAttempts());
            assertEquals(GameStatus.PLAYING, f.game.getStatus());
            assertTrue(f.timer("gameTimer").isRunning());
            assertFalse(f.timer("moveTimer").isRunning());
            f.release(KeyEvent.VK_E);
            f.press(KeyEvent.VK_E);
            assertEquals(2, f.window.questions);
        });
    }

    @Test
    void correctCourseAnswerUpdatesModelViewAndSound() throws Exception {
        withGame(f -> {
            f.start();
            Course course = f.game.getCourses().get(0);
            f.game.getStudent().setPosition(course.getPosition());
            f.window.answer = game -> game.getActiveQuestion().getAnswerIndex();
            f.controller.attemptCourse();
            assertTrue(course.isPassed());
            assertEquals(3, f.game.getStudent().getCredits());
            assertEquals(1, f.window.courseResults);
            assertEquals(1, f.sounds.coursePass);
            assertEquals(0, f.sounds.courseFail);
            assertTrue(f.timer("gameTimer").isRunning());
        });
    }

    @Test
    void wrongCourseAnswerRecordsFailureAndPlaysFailureSound() throws Exception {
        withGame(f -> {
            f.start();
            Course course = f.game.getCourses().get(0);
            f.game.getStudent().setPosition(course.getPosition());
            f.window.answer = game -> (game.getActiveQuestion().getAnswerIndex() + 1) % 4;
            f.controller.attemptCourse();
            assertFalse(course.isPassed());
            assertEquals(1, course.getAttempts());
            assertEquals(0, f.game.getStudent().getCredits());
            assertEquals(1, f.window.courseResults);
            assertEquals(0, f.sounds.coursePass);
            assertEquals(1, f.sounds.courseFail);
        });
    }

    @Test
    void invalidDialogAnswerIsCancelledWithoutFeedbackOrCredits() throws Exception {
        withGame(f -> {
            f.start();
            Course course = f.game.getCourses().get(0);
            f.game.getStudent().setPosition(course.getPosition());
            f.window.answer = game -> -1;
            f.controller.attemptCourse();
            assertEquals(0, course.getAttempts());
            assertEquals(0, f.window.courseResults);
            assertEquals(GameStatus.PLAYING, f.game.getStatus());
            assertNull(f.game.getActiveQuestion());
        });
    }

    @Test
    void dialogFailureStillCancelsQuestionAndRestoresTimers() throws Exception {
        withGame(f -> {
            f.start();
            f.game.getStudent().setPosition(f.game.getCourses().get(0).getPosition());
            f.window.onQuestion = () -> { throw new IllegalStateException("Simulated view failure"); };
            assertThrows(IllegalStateException.class, f.controller::attemptCourse);
            assertEquals(GameStatus.PLAYING, f.game.getStatus());
            assertNull(f.game.getActiveCourse());
            assertTrue(f.timer("gameTimer").isRunning());
        });
    }

    @Test
    void courseRecordPreservesAnExistingManualPause() throws Exception {
        withGame(f -> {
            f.start();
            f.controller.togglePause();
            f.window.onRecord = () -> {
                assertFalse(f.timer("gameTimer").isRunning());
                assertFalse(f.timer("moveTimer").isRunning());
                f.controller.showCourses();
            };
            f.controller.showCourses();
            assertEquals(1, f.window.records);
            assertTrue(f.controller.isPaused());
            assertFalse(f.timer("gameTimer").isRunning());
        });
    }

    @Test
    void rewardAndPenaltyMovementRequestMatchingSounds() throws Exception {
        withGame(f -> {
            f.start();
            f.game.getStudent().setCredits(10);
            f.game.getRewards().add(new RegularReward(new Position(1, 2), 3));
            f.game.getPenalties().add(new Penalty(new Position(1, 3), PenaltyType.FAILED_EXAM));
            f.press(KeyEvent.VK_RIGHT);
            assertEquals(13, f.game.getStudent().getCredits());
            assertEquals(1, f.sounds.reward);
            f.release(KeyEvent.VK_RIGHT);
            f.press(KeyEvent.VK_RIGHT);
            assertEquals(9, f.game.getStudent().getCredits());
            assertEquals(1, f.sounds.penalty);
        });
    }

    @Test
    void worldTickUpdatesTheViewAndLossStopsTheTimers() throws Exception {
        withGame(f -> {
            f.start();
            int updates = f.window.updates;
            f.fire("gameTimer");
            assertEquals(1, f.game.getTickCount());
            assertTrue(f.window.updates > updates);
            f.game.getStudent().setCredits(-1);
            f.fire("gameTimer");
            assertEquals(GameStatus.LOSE, f.game.getStatus());
            assertFalse(f.timer("gameTimer").isRunning());
            assertFalse(f.timer("moveTimer").isRunning());
            assertEquals(1, f.window.results);
            assertEquals(1, f.sounds.lose);
            f.fire("gameTimer");
            assertEquals(1, f.sounds.lose, "Result sound plays once per run");
        });
    }

    @Test
    void winningMovementDisplaysResultAndPlaysVictorySound() throws Exception {
        withGame(f -> {
            f.start();
            // The generated campus is not connected to the small arranged area, so begin inside the gate.
            f.game.getStudent().setPosition(f.game.getGameMap().getEntrancePosition().translate(0, 1));
            GameTestSupport.passAllCourses(f.game);
            f.game.getStudent().setCredits(120);
            f.game.advanceWorld();
            f.game.getStudent().setPosition(f.game.getGameMap().getExitApproach());
            f.press(KeyEvent.VK_UP);
            assertEquals(GameStatus.WIN, f.game.getStatus());
            assertEquals(1, f.window.results);
            assertEquals(1, f.sounds.win);
            assertFalse(f.timer("gameTimer").isRunning());
            assertFalse(f.timer("moveTimer").isRunning());
        });
    }

    @Test
    void restartClearsCommandKeysAndMenuStopsGameplay() throws Exception {
        withGame(f -> {
            f.start();
            f.press(KeyEvent.VK_P);
            f.controller.startNewGame(Difficulty.HARD);
            assertEquals(Difficulty.HARD, f.game.getDifficulty());
            assertEquals(0, f.game.getTickCount());
            assertEquals(0, f.game.getStudent().getCredits());
            assertFalse(f.controller.isPaused());
            f.press(KeyEvent.VK_P); // The old P key must not suppress this press after Retry.
            assertTrue(f.controller.isPaused());
            f.controller.quitToMenu();
            assertEquals(GameStatus.MENU, f.game.getStatus());
            assertFalse(f.timer("gameTimer").isRunning());
            assertFalse(f.timer("moveTimer").isRunning());
            f.controller.attemptCourse();
            f.controller.showCourses();
            f.controller.togglePause();
            assertEquals(0, f.window.questions);
            assertEquals(0, f.window.records);
            assertFalse(f.controller.isPaused());
        });
    }

    @Test
    void eachWinSavesOneScoreEvenIfTheResultIsShownAgain() throws Exception {
        withGame(f -> {
            HighScoreManager scores = new HighScoreManager(directory.resolve("scores.txt"));
            for (int wins = 1; wins <= 2; wins++) {
                f.start();
                f.game.getStudent().setPosition(f.game.getGameMap().getEntrancePosition().translate(0, 1));
                GameTestSupport.passAllCourses(f.game);
                f.game.getStudent().setCredits(120);
                for (int tick = 0; tick < 5; tick++) f.game.advanceWorld();
                f.window.useRealResult = true;
                f.game.getStudent().setPosition(f.game.getGameMap().getExitApproach());
                f.press(KeyEvent.VK_UP);
                assertEquals(GameStatus.WIN, f.game.getStatus());
                assertEquals(wins, f.sounds.win);
                int displayed = f.window.results;
                f.fire("gameTimer");
                assertEquals(displayed, f.window.results, "A late timer callback does not reopen the result");
                f.window.showResultView(f.game);
                assertEquals(java.util.Collections.nCopies(wins, 2), scores.loadScores());
            }
            f.window.showHighScoreView();
            f.window.showMenuView();
        });
    }

    @Test
    void actualLossScreenDoesNotSaveACompletionTime() throws Exception {
        withGame(f -> {
            f.start();
            f.window.useRealResult = true;
            f.game.getStudent().setCredits(-1);
            f.fire("gameTimer");
            assertEquals(GameStatus.LOSE, f.game.getStatus());
            assertFalse(Files.exists(directory.resolve("scores.txt")));
            assertEquals(1, f.window.results);
            assertEquals(1, f.sounds.lose);
        });
    }

    @Test
    void eachCourseDialogShowsItsBuildingIcon() throws Exception {
        withGame(f -> {
            f.start();
            for (Course course : f.game.getCourses()) {
                f.game.getStudent().setPosition(course.getPosition());
                assertSame(course, f.game.beginCourse());
                CourseDialog dialog = new CourseDialog(f.window, f.game, course);
                try {
                    JLabel title = (JLabel) findNamed(dialog, "course-title");
                    assertNotNull(title, course.getCode());
                    var icon = assertInstanceOf(ImageIcon.class, title.getIcon());
                    var building = CampusBuilding.forCourse(course.getCode());
                    assertEquals(building.getDisplayName(), icon.getDescription());
                    assertEquals(32, icon.getIconHeight());
                    assertEquals(32 * building.getWidth() / building.getHeight(), icon.getIconWidth());
                    assertTrue(f.game.answerCourse(f.game.getActiveQuestion().getAnswerIndex()));
                } finally {
                    dialog.dispose();
                }
            }
        });
    }

    @Test
    void actualCourseDialogKeepsAnswerIndexesAndSupportsCancellation() throws Exception {
        withGame(f -> {
            f.start();
            Course course = f.game.getCourses().get(0);
            f.game.getStudent().setPosition(course.getPosition());
            assertSame(course, f.game.beginCourse());
            int correct = f.game.getActiveQuestion().getAnswerIndex();
            CourseDialog question = new CourseDialog(f.window, f.game, course);
            try {
                JButton submit = (JButton) findNamed(question, "course-submit");
                assertNotNull(submit);
                assertFalse(submit.isEnabled());
                assertNull(question.getAnswer());
                for (int index = 0; index < 4; index++) {
                    JRadioButton choice = (JRadioButton) findNamed(question, "answer-" + index);
                    assertNotNull(choice);
                    assertEquals(f.game.getActiveQuestion().getOptions().get(index), choice.getText());
                }
                JRadioButton wrongChoice = (JRadioButton) findNamed(question, "answer-" + ((correct + 1) % 4));
                JRadioButton rightChoice = (JRadioButton) findNamed(question, "answer-" + correct);
                wrongChoice.doClick(0);
                rightChoice.doClick(0);
                assertFalse(wrongChoice.isSelected(), "Only one answer may be selected");
                assertTrue(rightChoice.isSelected());
                assertTrue(submit.isEnabled());
                submit.doClick(0);
                assertEquals(Integer.valueOf(correct), question.getAnswer(), "Shuffling keeps the original answer index");
                assertTrue(f.game.answerCourse(question.getAnswer()));
                assertTrue(course.isPassed());
            } finally {
                question.dispose();
            }

            Course next = f.game.getCourses().get(1);
            f.game.getStudent().setPosition(next.getPosition());
            assertSame(next, f.game.beginCourse());
            CourseDialog cancelled = new CourseDialog(f.window, f.game, next);
            try {
                ((JRadioButton) findNamed(cancelled, "answer-0")).doClick(0);
                ((JButton) findNamed(cancelled, "course-cancel")).doClick(0);
                assertNull(cancelled.getAnswer());
                f.game.cancelCourse();
                assertEquals(0, next.getAttempts());
                assertEquals(GameStatus.PLAYING, f.game.getStatus());
            } finally {
                cancelled.dispose();
            }
        });
    }

    @Test
    void bundledSoundsDecodeWithoutAnAudioDevice() throws Exception {
        for (String name : new String[] {"reward", "penalty", "course-pass", "course-fail", "win", "lose"}) {
            try (InputStream resource = getClass().getResourceAsStream("/audio/" + name + ".wav")) {
                assertNotNull(resource, name + " resource is packaged");
                try (AudioInputStream original = AudioSystem.getAudioInputStream(new BufferedInputStream(resource))) {
                    AudioFormat format = original.getFormat();
                    AudioFormat pcm = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, format.getSampleRate(),
                            16, format.getChannels(), format.getChannels() * 2, format.getSampleRate(), false);
                    try (AudioInputStream decoded = AudioSystem.getAudioInputStream(pcm, original)) {
                        assertEquals(16, decoded.getFormat().getSampleSizeInBits());
                        assertTrue(decoded.readAllBytes().length > 0, name + " contains decodable sound frames");
                    }
                }
            }
        }
    }

    private void withGame(java.util.function.Consumer<Fixture> check) throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Swing controller tests require a graphical environment");
        SwingUtilities.invokeAndWait(() -> {
            fixture = new Fixture(directory.resolve("scores.txt"));
            check.accept(fixture);
        });
    }

    private static Component findNamed(Container container, String name) {
        for (Component component : container.getComponents()) {
            if (name.equals(component.getName())) return component;
            if (component instanceof Container child) {
                Component found = findNamed(child, name);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static class Fixture {
        final Game game = new Game(false);
        final SilentSounds sounds = new SilentSounds();
        final TestWindow window;
        final GameController controller;
        final long[] nowNanos = {0};

        Fixture(Path scoreFile) {
            HighScoreManager scores = new HighScoreManager(scoreFile);
            window = new TestWindow(game, scores);
            controller = new GameController(game, sounds, () -> nowNanos[0], scores);
            controller.setView(window);
            window.setController(controller);
        }

        void start() {
            controller.startNewGame();
            game.getProfessors().clear();
            game.getRewards().clear();
            game.getPenalties().clear();
            game.getBonusRewards().clear();
            // A small arranged area isolates keyboard behavior from random layout and collisions.
            for (int row = 1; row <= 3; row++) {
                for (int col = 1; col <= 8; col++) {
                    game.getGameMap().getCell(new Position(row, col)).setWalkable(true);
                }
            }
            game.getStudent().setPosition(new Position(1, 1));
        }

        Timer timer(String name) {
            try {
                Field field = GameController.class.getDeclaredField(name);
                field.setAccessible(true);
                return (Timer) field.get(controller);
            } catch (ReflectiveOperationException exception) {
                throw new AssertionError(exception);
            }
        }

        void fire(String name) {
            if (name.equals("moveTimer")) nowNanos[0] += 240_000_000L;
            fireNow(name);
        }

        void fireNow(String name) {
            Timer timer = timer(name);
            for (var listener : timer.getActionListeners()) {
                listener.actionPerformed(new ActionEvent(timer, ActionEvent.ACTION_PERFORMED, "test tick"));
            }
        }

        void press(int key) {
            window.keys.keyPressed(new KeyEvent(window, KeyEvent.KEY_PRESSED, 0, 0, key, KeyEvent.CHAR_UNDEFINED));
        }

        void release(int key) {
            window.keys.keyReleased(new KeyEvent(window, KeyEvent.KEY_RELEASED, 0, 0, key, KeyEvent.CHAR_UNDEFINED));
        }
    }

    private static class TestWindow extends GameWindow {
        KeyListener keys;
        Function<Game, Integer> answer = game -> null;
        Runnable onQuestion = () -> {};
        Runnable onRecord = () -> {};
        int questions;
        int courseResults;
        int records;
        int results;
        int updates;
        boolean paused;
        boolean useRealResult;

        TestWindow(Game game, HighScoreManager scores) { super(game, scores); }
        @Override public void addGameKeyListener(KeyListener listener) { super.addGameKeyListener(listener); keys = listener; }
        @Override public void update(Game game) { super.update(game); updates++; }
        @Override public void setPaused(boolean paused) { super.setPaused(paused); this.paused = paused; }
        @Override public void focusBoard() { /* Hidden test windows never request desktop focus. */ }
        @Override public Integer showCourseAttempt(Game game, Course course) { questions++; onQuestion.run(); return answer.apply(game); }
        @Override public void showCourseResult(Course course, Question question, int answer) { courseResults++; }
        @Override public void showCourses(Game game) { records++; onRecord.run(); }
        @Override public void showResultView(Game game) { results++; if (useRealResult) super.showResultView(game); }
    }

    private static class SilentSounds extends SoundManager {
        int reward;
        int penalty;
        int coursePass;
        int courseFail;
        int win;
        int lose;
        @Override public void playReward() { reward++; }
        @Override public void playPenalty() { penalty++; }
        @Override public void playCoursePass() { coursePass++; }
        @Override public void playCourseFail() { courseFail++; }
        @Override public void playWin() { win++; }
        @Override public void playLose() { lose++; }
    }
}
