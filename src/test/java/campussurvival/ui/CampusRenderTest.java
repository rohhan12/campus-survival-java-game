package campussurvival.ui;

import campussurvival.model.Course;
import campussurvival.model.Difficulty;
import campussurvival.model.Game;
import campussurvival.model.GameStatus;
import campussurvival.model.HighScoreManager;
import java.awt.Component;
import java.awt.Container;
import java.awt.DefaultKeyboardFocusManager;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.KeyboardFocusManager;
import java.awt.RenderingHints;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import javax.swing.AbstractButton;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static campussurvival.model.GameTestSupport.passAllCourses;
import static campussurvival.model.GameTestSupport.standBeside;
import static campussurvival.model.GameTestSupport.walkTo;
import static org.junit.jupiter.api.Assertions.*;

/** The running board draws the generated campus, course markers, door states and building names. */
class CampusRenderTest {

    private static Game seededGame() {
        Game game = new Game(false);
        game.setMapSeed(11L);
        game.start(Difficulty.NORMAL);
        return game;
    }

    private static BufferedImage render(GameBoardPanel board) {
        return render(board, 1100, 700);
    }

    private static BufferedImage render(GameBoardPanel board, int width, int height) {
        board.setSize(width, height);
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        board.paint(g);
        g.dispose();
        return image;
    }

    private static int difference(BufferedImage a, BufferedImage b) {
        int different = 0;
        for (int y = 0; y < a.getHeight(); y++) {
            for (int x = 0; x < a.getWidth(); x++) {
                different += a.getRGB(x, y) != b.getRGB(x, y) ? 1 : 0;
            }
        }
        return different;
    }

    @Test
    void gameplayBarsAndCourseRecordShareTheTheme() {
        Game game = seededGame();
        GameInfoPanel header = new GameInfoPanel();
        BottomBarPanel footer = new BottomBarPanel(event -> { }, event -> { }, event -> { });
        JButton back = new JButton("Back to campus");
        var record = CourseRecordDialog.createContent(game, back);
        assertEquals(CampusStyle.PAPER, header.getBackground());
        assertEquals(header.getBackground(), footer.getBackground());
        assertEquals(header.getBackground(), record.getBackground());
        assertEquals(header.getPreferredSize().height, footer.getPreferredSize().height);
        assertEquals(header.getInsets().left, footer.getInsets().left);
        assertEquals(header.getInsets().right, footer.getInsets().right);
        assertEquals(header.getInsets().top, footer.getInsets().bottom);
        assertEquals(CampusStyle.RED, back.getBackground());
        assertEquals(Font.SANS_SERIF, back.getFont().getFamily());
    }

    @Test
    void fullCampusFitsNormalAndMaximizedWindowsAndZoomStillWorks() {
        for (long seed = 0; seed < 5; seed++) {
            Game game = new Game(false);
            game.setMapSeed(seed);
            game.start();
            GameBoardPanel board = new GameBoardPanel(game);
            try {
                assertTrue(board.isFullMap(), "the full campus opens by default");
                for (int[] size : new int[][] {{1100, 700}, {1917, 877}, {960, 640}}) {
                    board.setSize(size[0], size[1]);
                    var layout = board.overviewLayout();
                    assertTrue(layout.scale() > 0);
                    var bounds = board.fullViewBounds();
                    double width = bounds.width * layout.scale();
                    double height = bounds.height * layout.scale();
                    assertTrue(layout.left() >= 0 && layout.left() + width <= size[0] + 0.5);
                    assertTrue(layout.top() >= 0 && layout.top() + height <= size[1] + 0.5);
                    if (size[0] == 1917) {
                        assertTrue(layout.hasGuide());
                        assertTrue(layout.left() + width / 2 < size[0] / 2.0);
                        assertTrue(layout.guideLeft() > layout.left() + width);
                        assertTrue(layout.guideLeft() + 244 <= size[0]);
                        assertTrue(height < size[1] && height > size[1] * 0.90);
                    } else {
                        assertFalse(layout.hasGuide());
                        assertEquals(size[0] / 2.0, layout.left() + width / 2, 0.5);
                    }
                }
                board.setFullMap(false);
                assertFalse(board.isFullMap());
                render(board);
                board.setFullMap(true);
            } finally {
                board.setSuspended(true);
            }
        }
    }

    @Test
    void courseMarkerStartsOnTheFirstCourseAndMovesAfterAPass() {
        Game game = seededGame();
        GameBoardPanel board = new GameBoardPanel(game);
        try {
            Course first = game.getCourses().get(0);
            assertSame(first, board.objectiveCourse());
            BufferedImage before = render(board);
            walkTo(game, first.getPosition());
            game.beginCourse();
            assertTrue(game.answerCourse(game.getActiveQuestion().getAnswerIndex()));
            assertSame(game.getCourses().get(1), board.objectiveCourse(), "the marker moves to CMPT 125");
            board.modelUpdated();
            assertTrue(difference(before, render(board)) > 200, "the door state and marker change on screen");
        } finally {
            board.setSuspended(true);
        }
    }

    @Test
    void everyPassedCourseShowsAVisibleCheckOnItsDoor() {
        Game game = seededGame();
        GameBoardPanel board = new GameBoardPanel(game);
        try {
            passAllCourses(game);
            game.getStudent().setPosition(game.getGameMap().getEntrancePosition());
            board.modelUpdated();

            var frame = board.fullViewBounds();
            BufferedImage image = render(board, frame.width, frame.height);
            Course science = game.getCourses().get(0);
            int scienceX = GameBoardPanel.MARGIN + science.getPosition().getCol() * GameBoardPanel.CELL - frame.x;
            int scienceY = GameBoardPanel.MARGIN_TOP + science.getPosition().getRow() * GameBoardPanel.CELL - frame.y;
            assertEquals(CampusStyle.POSITIVE_TEXT.getRGB(), image.getRGB(scienceX - 5, scienceY + 3),
                    "The 120 plaque and doorway shift left together");
            assertNotEquals(CampusStyle.POSITIVE_TEXT.getRGB(), image.getRGB(scienceX + 25, scienceY + 3),
                    "The plaque keeps the same width as the other courses");
            int[] checkOffsets = {9, 15, 15};
            for (int i = 0; i < game.getCourses().size(); i++) {
                Course course = game.getCourses().get(i);
                int x = GameBoardPanel.MARGIN + course.getPosition().getCol() * GameBoardPanel.CELL
                        - frame.x + checkOffsets[i];
                int y = GameBoardPanel.MARGIN_TOP + course.getPosition().getRow() * GameBoardPanel.CELL - frame.y + 15;
                assertEquals(CampusStyle.POSITIVE_TEXT.getRGB(), image.getRGB(x + 1, y + 1), course.getCode());
                assertEquals(image.getRGB(x + 11, y + 6), image.getRGB(x + 7, y + 10), course.getCode());
                assertTrue(new java.awt.Color(image.getRGB(x + 11, y + 6)).getRed() > 240, course.getCode());
            }
        } finally {
            board.setSuspended(true);
        }
    }

    @Test
    void lockedAndOpenExitLookDifferent() {
        Game game = seededGame();
        GameBoardPanel board = new GameBoardPanel(game);
        try {
            BufferedImage locked = render(board);
            game.getGameMap().setExitUnlocked(true);
            assertTrue(difference(locked, render(board)) > 200, "the unlocked hall door must be clearly different");
        } finally {
            board.setSuspended(true);
        }
    }

    @Test
    void aNewRunPaintsADifferentCampus() {
        Game game = new Game(false);
        game.start(Difficulty.NORMAL);
        GameBoardPanel board = new GameBoardPanel(game);
        try {
            BufferedImage first = render(board);
            game.start(Difficulty.NORMAL);
            board.modelUpdated();
            assertTrue(difference(first, render(board)) > 20000, "Retry should show a new layout");
        } finally {
            board.setSuspended(true);
        }
    }

    @Test
    void hintsAndTheCourseRecordNameTheBuildings() {
        Game game = seededGame();
        Course first = game.getCourses().get(0);
        walkTo(game, first.getPosition());
        BottomBarPanel bar = new BottomBarPanel(event -> { });
        bar.update(game);
        assertTrue(labels(bar).stream().anyMatch(text -> text.contains("Computing Science Building")), labels(bar).toString());
        List<String> record = labels(CourseRecordDialog.createContent(game, new JButton("Back")));
        assertTrue(record.stream().anyMatch(text -> text.contains("Computing Lab")), record.toString());
        assertTrue(record.stream().anyMatch(text -> text.contains("Academic Quadrangle (AQ)")), record.toString());
    }

    @Test
    void menuOffersDifficultyAndNoCampusSelector() {
        MainMenuPanel menu = new MainMenuPanel(event -> { }, event -> { }, event -> { });
        assertEquals(Difficulty.NORMAL, menu.getSelectedDifficulty());
        assertNull(find(menu, "Random maze"));
        assertNull(find(menu, "Designed campus"));
        JToggleButton hard = find(menu, Difficulty.HARD.getDisplayName());
        assertNotNull(hard);
        hard.doClick();
        assertEquals(Difficulty.HARD, menu.getSelectedDifficulty());
    }

    @Test
    void homeButtonsHaveNoHoverTooltipsOrHoverHighlight() {
        MainMenuPanel menu = new MainMenuPanel(event -> { }, event -> { }, event -> { });
        List<AbstractButton> buttons = Arrays.stream(menu.getComponents())
                .filter(AbstractButton.class::isInstance)
                .map(AbstractButton.class::cast)
                .toList();
        assertEquals(6, buttons.size());
        for (AbstractButton button : buttons) {
            assertNoHoverMessage(button);
            assertFalse(button.isRolloverEnabled(), button.getText());
        }
    }

    @Test
    void gameplayButtonsHaveNoHoverMessagesWhenPlayingOrPaused() {
        BottomBarPanel bar = new BottomBarPanel(event -> { }, event -> { }, event -> { });
        bar.update(seededGame());
        var layout = (java.awt.BorderLayout) bar.getLayout();
        JPanel actions = (JPanel) layout.getLayoutComponent(java.awt.BorderLayout.EAST);
        List<AbstractButton> buttons = Arrays.stream(actions.getComponents())
                .filter(AbstractButton.class::isInstance)
                .map(AbstractButton.class::cast)
                .toList();
        assertEquals(List.of("Courses (C)", "Pause (P)", "Menu"),
                buttons.stream().map(AbstractButton::getText).toList());
        buttons.forEach(CampusRenderTest::assertNoHoverMessage);
        bar.setPaused(true);
        assertEquals("Resume (P)", buttons.get(1).getText());
        buttons.forEach(CampusRenderTest::assertNoHoverMessage);
    }

    private static void assertNoHoverMessage(AbstractButton button) {
        MouseEvent hover = new MouseEvent(button, MouseEvent.MOUSE_MOVED, 0, 0, 1, 1, 0, false);
        assertNull(button.getToolTipText(hover), button.getText());
    }

    @Test
    void titleScreenActionsStayRedAndKeepPlainBordersWhenFocused(@TempDir Path directory) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var menu = new MainMenuPanel(event -> { }, event -> { }, event -> { });
            var result = new GameResultPanel(event -> { }, event -> { });
            var scores = new HighScorePanel(new HighScoreManager(directory.resolve("scores.txt")), event -> { });
            List<AbstractButton> resultButtons = Stream.concat(
                            Arrays.stream(result.getComponents()), Arrays.stream(scores.getComponents()))
                    .filter(AbstractButton.class::isInstance)
                    .map(AbstractButton.class::cast)
                    .toList();
            assertEquals(List.of("Try Again", "Main Menu", "Back"),
                    resultButtons.stream().map(AbstractButton::getText).toList());
            assertPlainBorder(paintButton(resultButtons.get(1)));
            assertRedWhenFocused(resultButtons.get(0));
            assertRedWhenFocused(resultButtons.get(2));
            AbstractButton play = Arrays.stream(menu.getComponents())
                    .filter(AbstractButton.class::isInstance)
                    .map(AbstractButton.class::cast)
                    .filter(button -> button.getText().equals("Play"))
                    .findFirst().orElseThrow();
            assertRedWhenFocused(play);

            Game game = seededGame();
            passAllCourses(game);
            game.getStudent().setCredits(Game.GRADUATION_CREDITS);
            game.advanceWorld();
            assertTrue(game.moveStudent(standBeside(game, game.getGameMap().getExitPosition())));
            assertEquals(GameStatus.WIN, game.getStatus());
            result.setResult(game);
            assertEquals("Play Again", resultButtons.get(0).getText());
            assertRedWhenFocused(resultButtons.get(0));
        });
    }

    private static void assertRedWhenFocused(AbstractButton button) {
        assertEquals(Art.RED.getRGB(), paintButton(button).getRGB(3, 3), button.getText());
        var previous = KeyboardFocusManager.getCurrentKeyboardFocusManager();
        KeyboardFocusManager.setCurrentKeyboardFocusManager(new DefaultKeyboardFocusManager() {
            @Override
            public Component getFocusOwner() {
                return button;
            }
        });
        try {
            assertTrue(button.hasFocus(), button.getText());
            BufferedImage image = paintButton(button);
            assertEquals(Art.RED.getRGB(), image.getRGB(3, 3), button.getText());
            assertPlainBorder(image);
        } finally {
            KeyboardFocusManager.setCurrentKeyboardFocusManager(previous);
        }
    }

    private static BufferedImage paintButton(AbstractButton button) {
        assertNoHoverMessage(button);
        button.setSize(360, 60);
        BufferedImage image = new BufferedImage(360, 60, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        try {
            button.printAll(graphics);
        } finally {
            graphics.dispose();
        }
        return image;
    }

    private static void assertPlainBorder(BufferedImage image) {
        for (int x = 0; x < image.getWidth(); x++) {
            assertEquals(Art.INK.getRGB(), image.getRGB(x, 0));
            assertEquals(Art.INK.getRGB(), image.getRGB(x, image.getHeight() - 1));
            if (x >= 3 && x < image.getWidth() - 3) {
                assertEquals(image.getRGB(3, 3), image.getRGB(x, 3));
            }
        }
        assertNotEquals(Art.INK.getRGB(), image.getRGB(3, 3));
    }

    @Test
    void menuButtonLabelsFitWhenThePixelGridStepsUp() {
        MainMenuPanel menu = new MainMenuPanel(event -> { }, event -> { }, event -> { });
        menu.setSize(1204, 890);
        menu.doLayout();
        JToggleButton hard = find(menu, "Hard");
        assertNotNull(hard);
        hard.doClick(0);

        for (String label : List.of("Normal", "High Scores")) {
            AbstractButton button = java.util.Arrays.stream(menu.getComponents())
                    .filter(AbstractButton.class::isInstance)
                    .map(AbstractButton.class::cast)
                    .filter(component -> label.equals(component.getText()))
                    .findFirst().orElseThrow();
            int step = 3;
            BufferedImage expected = new BufferedImage(
                    PixelFont.labelWidth(label, step, true, 0), PixelFont.height(step), BufferedImage.TYPE_INT_RGB);
            Graphics2D text = expected.createGraphics();
            try {
                PixelFont.drawLabel(text, label, 0, 0, step, true, 0, Art.CREAM);
            } finally {
                text.dispose();
            }

            BufferedImage actual = new BufferedImage(button.getWidth(), button.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D graphics = actual.createGraphics();
            try {
                button.printAll(graphics);
            } finally {
                graphics.dispose();
            }
            assertEquals(creamPixels(expected), creamPixels(actual), label + " should draw all its letters");
        }
    }

    private static long creamPixels(BufferedImage image) {
        int[] pixels = image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
        return IntStream.of(pixels).filter(color -> color == Art.CREAM.getRGB()).count();
    }

    @Test
    void menuShortcutsStayReadableAndWrapTogetherInNarrowWindows() {
        MainMenuPanel menu = new MainMenuPanel(event -> { }, event -> { }, event -> { });
        JPanel shortcuts = java.util.Arrays.stream(menu.getComponents())
                .filter(component -> "menu-shortcuts".equals(component.getName()))
                .map(JPanel.class::cast)
                .findFirst().orElseThrow();
        int singleRowHeight = 0;
        for (int width : new int[] {900, 675, 440, 900}) {
            menu.setSize(width, 640);
            menu.doLayout();
            shortcuts.doLayout();
            assertEquals(menu.getHeight(), shortcuts.getY() + shortcuts.getHeight());
            assertEquals(5, shortcuts.getComponentCount());
            for (Component component : shortcuts.getComponents()) {
                JPanel group = (JPanel) component;
                group.doLayout();
                assertTrue(shortcuts.contains(group.getX(), group.getY()));
                assertTrue(shortcuts.contains(group.getX() + group.getWidth() - 1,
                        group.getY() + group.getHeight() - 1));
                for (Component label : group.getComponents()) {
                    assertTrue(label.getWidth() >= label.getPreferredSize().width,
                            "shortcut text is clipped at window width " + width);
                    if (width == 675 || width == 440) {
                        for (double scale : new double[] {1.25, 1.5, 1.75, 2.0}) {
                            assertShortcutRendersInFull((JLabel) label, scale);
                        }
                    }
                }
            }
            if (singleRowHeight == 0) {
                singleRowHeight = shortcuts.getHeight();
            }
            if (width == 440) {
                assertTrue(shortcuts.getHeight() > singleRowHeight);
            } else if (width == 900) {
                assertEquals(singleRowHeight, shortcuts.getHeight());
            }
        }
    }

    private static void assertShortcutRendersInFull(JLabel label, double scale) {
        var size = label.getSize();
        int width = (int) (size.width * scale);
        int height = (int) (size.height * scale);
        int[] fitted = renderShortcut(label, width, height, scale);
        try {
            // Extra layout space reveals whether Swing shortened any text at its normal width.
            label.setSize(size.width + 64, size.height);
            assertArrayEquals(renderShortcut(label, width, height, scale), fitted,
                    label.getText() + " is clipped at display scale " + scale);
        } finally {
            label.setSize(size);
        }
    }

    private static int[] renderShortcut(JLabel label, int width, int height, double scale) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.scale(scale, scale);
            graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            graphics.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS,
                    RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            label.printAll(graphics);
        } finally {
            graphics.dispose();
        }
        return image.getRGB(0, 0, width, height, null, 0, width);
    }

    private static List<String> labels(Container container) {
        List<String> text = new ArrayList<>();
        List<Component> pending = new ArrayList<>(List.of(container.getComponents()));
        while (!pending.isEmpty()) {
            Component component = pending.remove(0);
            if (component instanceof JLabel label && label.getText() != null) {
                text.add(label.getText());
            }
            if (component instanceof Container child) {
                pending.addAll(List.of(child.getComponents()));
            }
        }
        return text;
    }

    private static JToggleButton find(Container container, String text) {
        List<Component> pending = new ArrayList<>(List.of(container.getComponents()));
        while (!pending.isEmpty()) {
            Component component = pending.remove(0);
            if (component instanceof JToggleButton button && text.equals(button.getText())) {
                return button;
            }
            if (component instanceof Container child) {
                pending.addAll(List.of(child.getComponents()));
            }
        }
        return null;
    }
}
