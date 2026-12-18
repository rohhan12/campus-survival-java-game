package campussurvival.controller;

import campussurvival.audio.SoundManager;
import campussurvival.model.*;
import campussurvival.ui.GameWindow;

import java.awt.event.*;
import java.util.*;
import java.util.function.LongSupplier;

import javax.swing.Timer;

/** Handles movement, game timing, course screens, pause, and sound effects. */
public class GameController {

    private static final int TICK_RATE_MS = 500;
    private static final int MOVE_DELAY_MS = 160;
    private static final int HOLD_DELAY_MS = 240;

    private static final Map<Integer, Direction> KEYS = Map.of(
            KeyEvent.VK_UP, Direction.UP,
            KeyEvent.VK_W, Direction.UP,

            KeyEvent.VK_DOWN, Direction.DOWN,
            KeyEvent.VK_S, Direction.DOWN,

            KeyEvent.VK_LEFT, Direction.LEFT,
            KeyEvent.VK_A, Direction.LEFT,

            KeyEvent.VK_RIGHT, Direction.RIGHT,
            KeyEvent.VK_D, Direction.RIGHT);

    private final Game model;
    private final Timer gameTimer;
    private final Timer moveTimer;

    private final SoundManager soundManager;
    private final HighScoreManager highScores;
    private final LongSupplier clock;
    private long repeatDueNanos;

    private final Map<Integer, Direction> pressedKeys =
            new LinkedHashMap<>();

    private final Set<Integer> commands =
            new HashSet<>();

    private GameWindow view;

    private Direction lastDirection = Direction.NONE;
    private Direction pendingTurn = Direction.NONE;
    private int turnTicksLeft;

    private boolean paused;
    private boolean dialogOpen;

    private boolean resultHandled;

    /**
     * Creates separate timers for the world and held movement keys.
     *
     * @param model shared game state
     */
    public GameController(Game model) {
        this(model, new HighScoreManager());
    }

    /** Shares the score store with the score screen. */
    public GameController(Game model, HighScoreManager highScores) {
        this(model, new SoundManager(), System::nanoTime, highScores);
    }

    /** Uses an injectable monotonic clock for deterministic keyboard timing checks. */
    GameController(Game model, SoundManager soundManager, LongSupplier clock, HighScoreManager highScores) {
        this.clock = Objects.requireNonNull(clock);
        this.highScores = Objects.requireNonNull(highScores);

        this.model =
                Objects.requireNonNull(model);

        this.soundManager =
                Objects.requireNonNull(soundManager);

        gameTimer =
                new Timer(
                        TICK_RATE_MS,
                        event -> {
                            model.advanceWorld();
                            updateView();
                        });

        moveTimer =
                new Timer(
                        MOVE_DELAY_MS,
                        event -> repeatMovement());

        moveTimer.setInitialDelay(
                HOLD_DELAY_MS);
    }

    /**
     * Connects the window and installs movement, E, C, and P controls.
     *
     * @param view game window
     */
    public void setView(GameWindow view) {

        if (this.view != null) {
            throw new IllegalStateException(
                    "A window is already connected.");
        }

        this.view =
                Objects.requireNonNull(view);

        view.addGameKeyListener(
                new KeyAdapter() {

                    @Override
                    public void keyPressed(
                            KeyEvent event) {

                        int key =
                                event.getKeyCode();

                        Direction direction =
                                KEYS.get(key);

                        if (direction != null) {

                            pressKey(
                                    key,
                                    direction);

                        } else if (commands.add(key)) {

                            if (key == KeyEvent.VK_E) {

                                attemptCourse();

                            } else if (key == KeyEvent.VK_C) {

                                showCourses();

                            } else if (key == KeyEvent.VK_P) {

                                togglePause();
                            }
                        }
                    }

                    @Override
                    public void keyReleased(
                            KeyEvent event) {

                        int key =
                                event.getKeyCode();

                        if (pressedKeys.remove(key) != null
                                && pressedKeys.isEmpty()
                                && pendingTurn == Direction.NONE) {

                            moveTimer.stop();
                        }

                        commands.remove(key);
                    }
                });

        view.addWindowListener(
                new WindowAdapter() {

                    @Override
                    public void windowDeactivated(
                            WindowEvent event) {

                        clearMovement();
                        commands.clear();

                        if (!dialogOpen
                                && gameTimer.isRunning()
                                && !paused) {

                            togglePause();
                        }
                    }
                });
    }

    private void pressKey(
            int key,
            Direction direction) {

        if (!gameTimer.isRunning()
                || pressedKeys.containsKey(key)) {

            return;
        }

        pressedKeys.put(key, direction);
        if (moveTimer.isRunning()) {
            // Change direction at the next step, never add a second immediate move.
            if (direction != lastDirection) {
                pendingTurn = direction;
                turnTicksLeft = 3;
            } else {
                pendingTurn = Direction.NONE;
                turnTicksLeft = 0;
            }
            return;
        }
        moveStudent();
        if (gameTimer.isRunning()) {
            repeatDueNanos = clock.getAsLong() + HOLD_DELAY_MS * 1_000_000L;
            moveTimer.restart();
        }
    }

    private void repeatMovement() {
        long now = clock.getAsLong();
        if (!moveTimer.isRunning() || !gameTimer.isRunning()) return;
        if (now < repeatDueNanos) {
            // Swing may deliver an early or stale event. Wait only the remaining time,
            // rather than skipping an entire repeat interval and making walking stutter.
            int remaining = (int) Math.max(1, (repeatDueNanos - now + 999_999L) / 1_000_000L);
            moveTimer.setInitialDelay(remaining);
            moveTimer.restart();
            moveTimer.setInitialDelay(HOLD_DELAY_MS);
            return;
        }
        moveStudent();
        repeatDueNanos = now + MOVE_DELAY_MS * 1_000_000L;
    }

    /**
     * Moves the student and compares credits before/after movement.
     * This lets the controller determine whether the player collected
     * a reward or penalty.
     */
    private void moveStudent() {

        if (!gameTimer.isRunning()) {
            moveTimer.stop();
            return;
        }
        Direction held = Direction.NONE;
        for (Direction direction : pressedKeys.values()) held = direction;
        Direction direction = pendingTurn != Direction.NONE ? pendingTurn : held;
        if (direction == Direction.NONE) {
            moveTimer.stop();
            return;
        }
        boolean turnIsOpen = canStep(direction);
        if (pendingTurn != Direction.NONE) {
            if (turnIsOpen || --turnTicksLeft == 0 || pressedKeys.isEmpty()) {
                pendingTurn = Direction.NONE;
            }
        }
        // A blocked perpendicular turn must not swallow the direction still being held.
        if (!turnIsOpen && lastDirection != Direction.NONE
                && pressedKeys.containsValue(lastDirection)
                && direction.getDRow() * lastDirection.getDRow()
                   + direction.getDCol() * lastDirection.getDCol() == 0) {
            direction = lastDirection;
        }

        int creditsBefore =
                model.getStudent()
                        .getCredits();

        boolean moved =
                model.moveStudent(
                        direction);

        if (moved) {
            lastDirection = direction;

            int creditsAfter =
                    model.getStudent()
                            .getCredits();

            int creditChange =
                    creditsAfter
                            - creditsBefore;

            if (creditChange > 0) {

                soundManager.playReward();

            } else if (creditChange < 0) {

                soundManager.playPenalty();
            }
        }

        updateView();
        if (pressedKeys.isEmpty() && pendingTurn == Direction.NONE) moveTimer.stop();
    }

    private boolean canStep(Direction direction) {
        return model.getGameMap().isWalkable(model.getStudent().getPosition().translate(
                direction.getDRow(), direction.getDCol()));
    }

    /**
     * Refreshes the UI and handles victory/game-over sounds.
     */
    private void updateView() {

        if (view != null) {

            view.update(model);
        }

        if (model.getStatus()
                == GameStatus.WIN
                || model.getStatus()
                == GameStatus.LOSE) {

            stopTimers();

            if (resultHandled) {
                return;
            }
            resultHandled = true;
            if (model.getStatus() == GameStatus.WIN) {
                highScores.recordScore(model.getElapsedSeconds());
                soundManager.playWin();
            } else {
                soundManager.playLose();
            }

            if (view != null) {

                view.showResultView(model);
            }
        }
    }

    /** Starts a fresh game using the current difficulty. */
    public void startNewGame() {

        startNewGame(
                model.getDifficulty());
    }

    /**
     * Starts a fresh game using the selected difficulty.
     *
     * @param difficulty selected difficulty; null uses Normal
     */
    public void startNewGame(
            Difficulty difficulty) {

        if (dialogOpen) {
            return;
        }

        stopTimers();

        commands.clear();

        paused =
                false;

        resultHandled =
                false;

        try {

            model.start(
                    difficulty);

            if (view != null) {

                view.setAnimationSuspended(false);
                view.setPaused(false);
                view.update(model);
                view.showGameView();
            }

            gameTimer.start();

        } catch (IllegalStateException exception) {

            if (view != null) {

                view.showMenuView();

                view.showError(
                        "Cannot start the game",
                        exception.getMessage());
            }
        }
    }

    /**
     * Opens one course question and keeps the game stopped until it closes.
     */
    public void attemptCourse() {

        if (view == null
                || paused
                || dialogOpen
                || !gameTimer.isRunning()) {

            return;
        }

        Course course =
                model.beginCourse();

        if (course == null) {

            view.update(model);
            return;
        }

        stopTimers();

        dialogOpen =
                true;
        view.setAnimationSuspended(true);

        try {

            Question question =
                    model.getActiveQuestion();

            Integer answer =
                    view.showCourseAttempt(
                            model,
                            course);

            if (answer == null) {

                model.cancelCourse();

            } else {

                /*
                 * Check correctness before sending the answer to the model.
                 * This is only used to decide which sound to play.
                 */
                boolean correct =
                        question.isCorrect(answer);

                boolean recorded =
                        model.answerCourse(answer);

                if (!recorded) {

                    model.cancelCourse();

                } else {

                    if (correct) {

                        soundManager.playCoursePass();

                    } else {

                        soundManager.playCourseFail();
                    }

                    view.update(model);

                    view.showCourseResult(
                            course,
                            question,
                            answer);
                }
            }

            view.update(model);

        } finally {

            if (model.getStatus()
                    == GameStatus.STUDYING) {

                model.cancelCourse();
            }

            dialogOpen =
                    false;

            resumeAfterDialog();
        }
    }

    /**
     * Opens the course record while both timers are stopped.
     */
    public void showCourses() {

        if (view == null
                || dialogOpen
                || model.getStatus()
                        != GameStatus.PLAYING) {

            return;
        }

        stopTimers();

        dialogOpen =
                true;
        view.setAnimationSuspended(true);

        try {

            view.showCourses(model);

        } finally {

            dialogOpen =
                    false;

            resumeAfterDialog();
        }
    }

    private void resumeAfterDialog() {

        if (view != null) {

            view.setAnimationSuspended(false);
            view.setPaused(
                    paused);

            view.update(model);

            view.focusBoard();
        }

        if (!paused
                && model.getStatus()
                        == GameStatus.PLAYING) {

            gameTimer.restart();
        }
    }

    /**
     * Pauses or resumes gameplay and clears held movement keys.
     */
    public void togglePause() {

        if (dialogOpen
                || model.getStatus()
                        != GameStatus.PLAYING) {

            return;
        }

        paused =
                !paused;

        stopTimers();

        if (view != null) {

            view.setPaused(
                    paused);

            view.focusBoard();
        }

        if (!paused) {

            gameTimer.restart();
        }
    }

    /**
     * Reports whether the player has paused the current run.
     *
     * @return true while gameplay is paused
     */
    public boolean isPaused() {

        return paused;
    }

    private void clearMovement() {

        moveTimer.stop();
        repeatDueNanos = 0;

        pressedKeys.clear();
        pendingTurn = Direction.NONE;
        lastDirection = Direction.NONE;
        turnTicksLeft = 0;
    }

    private void stopTimers() {

        gameTimer.stop();

        clearMovement();
    }

    /**
     * Stops the current game and returns to the main menu.
     */
    public void quitToMenu() {

        if (dialogOpen) {
            return;
        }

        stopTimers();

        model.quitToMenu();

        paused =
                false;

        resultHandled =
                false;

        commands.clear();

        if (view != null) {

            view.setAnimationSuspended(false);
            view.setPaused(false);

            view.showMenuView();
        }
    }
}
