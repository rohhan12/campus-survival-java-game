package campussurvival.ui;

import campussurvival.controller.GameController;
import campussurvival.model.*;
import java.awt.*;
import java.awt.event.ActionListener;
import java.awt.event.KeyListener;
import java.util.Objects;
import javax.swing.*;

/** Connects the menu, gameplay, course dialogs, high scores, and result screens. */
public class GameWindow extends JFrame {

        private static final String CARD_MENU = "MENU";
        private static final String CARD_GAME = "GAME";
        private static final String CARD_RESULT = "RESULT";
        private static final String CARD_HIGH_SCORES = "HIGH_SCORES";

        private final CardLayout cardLayout;
        private final JPanel containerPanel;

        private final MainMenuPanel menuPanel;
        private final GameInfoPanel infoPanel;
        private final GameBoardPanel boardPanel;
        private final BottomBarPanel bottomBarPanel;
        private final GameResultPanel resultPanel;

        private final HighScorePanel highScorePanel;

        private GameController controller;

        /**
         * Builds the screens around the shared game model and score store.
         *
         * @param game shared game state
         * @param highScoreManager store read by the high-score screen
         */
        public GameWindow(Game game, HighScoreManager highScoreManager) {

                setTitle("Campus Survival: Road to Graduation");
                setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
                setResizable(true);
                setMinimumSize(new Dimension(900, 640));

                cardLayout = new CardLayout();
                containerPanel = new JPanel(cardLayout);

                highScorePanel = new HighScorePanel(
                                Objects.requireNonNull(highScoreManager),
                                e -> showMenuView());

                ActionListener retryAction = e -> {
                        if (controller != null) {
                                controller.startNewGame();
                        }
                };

                ActionListener menuAction = e -> {
                        if (controller != null) {
                                controller.quitToMenu();
                        }
                };

                ActionListener coursesAction = e -> {
                        if (controller != null) {
                                controller.showCourses();
                        }
                };

                ActionListener pauseAction = e -> {
                        if (controller != null) {
                                controller.togglePause();
                        }
                };

                menuPanel = new MainMenuPanel(
                                e -> startSelectedGame(),
                                e -> showHighScoreView(),
                                e -> System.exit(0));

                JPanel gameplayPanel = new JPanel(new BorderLayout());

                infoPanel = new GameInfoPanel();
                boardPanel = new GameBoardPanel(game);

                bottomBarPanel = new BottomBarPanel(
                                menuAction,
                                coursesAction,
                                pauseAction);

                boardPanel.setPauseActions(pauseAction, coursesAction, menuAction);

                gameplayPanel.add(infoPanel, BorderLayout.NORTH);
                gameplayPanel.add(boardPanel, BorderLayout.CENTER);
                gameplayPanel.add(bottomBarPanel, BorderLayout.SOUTH);

                resultPanel = new GameResultPanel(
                                retryAction,
                                menuAction);

                containerPanel.add(menuPanel, CARD_MENU);
                containerPanel.add(gameplayPanel, CARD_GAME);
                containerPanel.add(resultPanel, CARD_RESULT);
                containerPanel.add(highScorePanel, CARD_HIGH_SCORES);

                setContentPane(containerPanel);
                pack();

                Rectangle available = GraphicsEnvironment
                                .getLocalGraphicsEnvironment()
                                .getMaximumWindowBounds();

                setSize(
                                Math.min(getWidth(), available.width),
                                Math.min(getHeight(), available.height));

                setLocationRelativeTo(null);
        }

        /** Starts a run using the difficulty chosen on the menu. */
        private void startSelectedGame() {

                if (controller != null) {
                        controller.startNewGame(menuPanel.getSelectedDifficulty());
                }
        }

        /**
         * Registers movement input on the board that receives keyboard focus.
         *
         * @param listener keyboard handler for gameplay
         */
        public void addGameKeyListener(KeyListener listener) {

                boardPanel.addKeyListener(listener);
        }

        /**
         * Connects screen buttons to the gameplay controller.
         *
         * @param controller controller handling screen actions
         */
        public void setController(GameController controller) {

                this.controller = controller;
        }

        /**
         * Refreshes displayed values from the supplied game state.
         *
         * @param game shared game state
         */
        public void update(Game game) {

                infoPanel.update(game);
                boardPanel.modelUpdated();
                bottomBarPanel.update(game);
        }

        /** Shows the title screen. */
        public void showMenuView() {

                cardLayout.show(
                                containerPanel,
                                CARD_MENU);

                SwingUtilities.invokeLater(menuPanel::focusPlay);
        }

        /** Shows the saved high-score screen. */
        public void showHighScoreView() {

                highScorePanel.refreshScores();

                cardLayout.show(
                                containerPanel,
                                CARD_HIGH_SCORES);

                SwingUtilities.invokeLater(highScorePanel::focusBack);
        }

        /** Shows gameplay and requests keyboard focus. */
        public void showGameView() {

                cardLayout.show(
                                containerPanel,
                                CARD_GAME);

                focusBoard();
        }

        /**
         * Displays the result of the completed run.
         *
         * @param game shared game state
         */
        public void showResultView(Game game) {

                resultPanel.setResult(game);

                cardLayout.show(
                                containerPanel,
                                CARD_RESULT);

                SwingUtilities.invokeLater(resultPanel::focusRetry);
        }

        /** Returns keyboard focus to the game board. */
        public void focusBoard() {

                SwingUtilities.invokeLater(
                                () -> boardPanel.requestFocusInWindow());
        }

        /**
         * Displays the current pause state.
         *
         * @param paused true when play is paused
         */
        public void setPaused(boolean paused) {

                boardPanel.setPaused(paused);
                bottomBarPanel.setPaused(paused);
        }

        /** Suspends visual movement while a course or record dialog is open. */
        public void setAnimationSuspended(boolean suspended) {
                boardPanel.setSuspended(suspended);
        }

        /**
         * Presents the one untimed question for this attempt.
         *
         * @param game   current run
         * @param course course being attempted
         * @return selected answer index, or null on cancellation
         */
        public Integer showCourseAttempt(Game game, Course course) {

                CourseDialog dialog = new CourseDialog(
                                this,
                                game,
                                course);

                dialog.setVisible(true);

                return dialog.getAnswer();
        }

        /**
         * Gives brief answer feedback while the controller keeps both timers stopped.
         *
         * @param course   answered course
         * @param question question presented
         * @param answer   selected answer index
         */
        public void showCourseResult(
                        Course course,
                        Question question,
                        int answer) {

                boolean correct = question.isCorrect(answer);

                String text;
                int messageType;

                if (correct) {

                        text = "Correct! You passed "
                                        + course.getCode()
                                        + ".";

                        text += "\nCourse credits earned: +"
                                        + course.getCredits();

                        messageType =
                                        JOptionPane.INFORMATION_MESSAGE;

                } else {

                        text = "Incorrect. You can retry "
                                        + course.getCode()
                                        + ".";

                        text += "\nCourse credits earned: 0";

                        text += "\n\nCorrect answer: "
                                        + question
                                                        .getOptions()
                                                        .get(
                                                                        question
                                                                                        .getAnswerIndex());

                        messageType =
                                        JOptionPane.WARNING_MESSAGE;
                }

                text += "\n\n"
                                + question.getExplanation();

                if (!correct) {

                        text += "\n\nLeave the tile and return to retry.";
                }

                JTextArea feedback =
                                new JTextArea(
                                                text,
                                                10,
                                                48);

                feedback.setBackground(CampusBackdrop.PAPER);
                feedback.setForeground(CampusBackdrop.INK);
                feedback.setEditable(false);
                feedback.setLineWrap(true);
                feedback.setWrapStyleWord(true);

                feedback.setFont(CampusStyle.font(Font.BOLD, 15));

                feedback.setBorder(
                                BorderFactory.createEmptyBorder(
                                                10,
                                                12,
                                                10,
                                                12));

                showCampusMessage(
                                new JScrollPane(feedback),
                                "Course result - game paused",
                                messageType);
        }

        /**
         * Displays the read-only course record.
         *
         * @param game current run
         */
        public void showCourses(Game game) {
                CourseRecordDialog dialog = new CourseRecordDialog(this, game);
                dialog.setVisible(true);
        }

        /**
         * Displays a startup or validation error.
         *
         * @param title   dialog title
         * @param message error details
         */
        public void showError(
                        String title,
                        String message) {

                showCampusMessage(message, title, JOptionPane.ERROR_MESSAGE);
        }

        private void showCampusMessage(Object message, String title, int messageType) {
                JButton ok = CampusStyle.button("OK", true, null);
                JOptionPane pane = new JOptionPane(message, messageType,
                                JOptionPane.DEFAULT_OPTION, null, new Object[] {ok}, ok);
                ok.addActionListener(event -> pane.setValue(JOptionPane.OK_OPTION));

                JDialog dialog = pane.createDialog(this, title);
                try {
                        dialog.getRootPane().setDefaultButton(ok);
                        ok.requestFocusInWindow();
                        dialog.setVisible(true);
                } finally {
                        dialog.dispose();
                }
        }
}
