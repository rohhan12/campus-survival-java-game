package campussurvival.ui;

import campussurvival.model.CampusBuilding;
import campussurvival.model.Direction;
import campussurvival.model.Game;
import campussurvival.model.GameMap;
import campussurvival.model.Position;
import campussurvival.model.RegularReward;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Offscreen renderer and animation checks run without a native window or timing sleeps. */
class BoardRendererTest {
    private final List<GameBoardPanel> boards = new ArrayList<>();

    @AfterEach
    void stopAnimationTimers() throws Exception {
        SwingUtilities.invokeAndWait(() -> boards.forEach(board -> board.setSuspended(true)));
    }

    @Test
    void paintsTheCampusAtPreferredSmallAndLargeSizesWithoutChangingTheModel() throws Exception {
        onEdt(() -> {
            Game game = new Game();
            GameBoardPanel board = board(game);
            Position position = game.getStudent().getPosition();
            int rewards = game.getRewards().size();
            Dimension size = board.getPreferredSize();
            for (Dimension target : new Dimension[] {
                    size, new Dimension(640, 420), new Dimension(size.width * 3 / 2, size.height * 3 / 2) }) {
                BufferedImage image = paint(board, target);
                int middle = image.getRGB(target.width / 2, target.height / 2);
                boolean varied = false;
                for (int y = 0; y < target.height && !varied; y += 7) {
                    for (int x = 0; x < target.width; x += 7) {
                        if (image.getRGB(x, y) != middle) {
                            varied = true;
                            break;
                        }
                    }
                }
                assertTrue(varied, "A rendered campus must contain more than its background color");
            }
            assertEquals(position, game.getStudent().getPosition());
            assertEquals(rewards, game.getRewards().size());
            assertEquals(0, game.getStudent().getCredits());
            assertEquals(0, game.getTickCount());
        });
    }

    @Test
    void maximizedBoardShowsALargerCampusAndKeepsZoomAvailable() throws Exception {
        onEdt(() -> {
            GameBoardPanel board = board(new Game());
            BufferedImage image = paint(board, new Dimension(1918, 872));
            int row = image.getHeight() / 2;
            int background = board.getBackground().getRGB();
            int left = 0;
            while (left < image.getWidth() && image.getRGB(left, row) == background) {
                left++;
            }
            int right = image.getWidth() - 1;
            while (right > left && image.getRGB(right, row) == background) {
                right--;
            }
            assertTrue(right - left > 1120, "The map should grow past its native 928-pixel tile width");
            assertTrue(left > 0 && right < image.getWidth() - 1, "A widescreen display keeps side margins");

            board.setSize(3840, 1930);
            assertTrue(board.cameraBounds().width < board.getPreferredSize().width,
                    "On a large display the player can still zoom into part of the campus");
        });
    }

    @Test
    void openingTheGraduationDoorChangesItsVisibleTile() throws Exception {
        onEdt(() -> {
            Game game = new Game();
            GameBoardPanel board = board(game);
            BufferedImage locked = paint(board, board.getPreferredSize());
            Position exit = game.getGameMap().getExitPosition();
            game.getGameMap().setExitUnlocked(true);
            board.modelUpdated();
            BufferedImage open = paint(board, board.getPreferredSize());
            int x = 12 + exit.getCol() * 32;
            int y = GameBoardPanel.MARGIN_TOP + exit.getRow() * 32;
            assertTrue(changedPixels(locked, open, x, y, 32, 32) > 20,
                    "The open and locked doors must differ in the door tile itself");
        });
    }

    @Test
    void theComputingLabShowsOneDoorCenteredOnTheCourseCell() throws Exception {
        onEdt(() -> {
            Game game = new Game(false);
            game.setMapSeed(3L);
            game.start();
            var lab = game.getCourses().get(1);
            assertTrue(game.isPrerequisiteLocked(lab));
            GameBoardPanel board = board(game);
            var frame = board.fullViewBounds();
            BufferedImage image = paint(board, frame.getSize());
            Position tile = lab.getPosition();
            var footprint = game.getGameMap().getPlan().building(CampusBuilding.COMPUTING_LAB).bounds();
            assertEquals(footprint.cols(), 2 * (tile.getCol() - footprint.col()) + 1,
                    "The course tile sits halfway across the lab facade");
            int x = GameBoardPanel.MARGIN + tile.getCol() * GameBoardPanel.CELL - frame.x;
            int y = GameBoardPanel.MARGIN_TOP + tile.getRow() * GameBoardPanel.CELL - frame.y;

            var landmarks = CampusAtlas.landmarks();
            BufferedImage glass = landmarks.get("lab_entrance_glass");
            BufferedImage facade = landmarks.get("computing_lab");
            assertEquals(glass.getRGB(6, 17), image.getRGB(x + 5, y + 17));
            assertEquals(glass.getRGB(29, 17), image.getRGB(x + 26, y + 17));
            assertEquals(facade.getRGB(4, 80), image.getRGB(x + 16, y - 16),
                    "The old door above the course cell is closed with siding");
            assertEquals(facade.getRGB(139, 119), image.getRGB(x + 43, y + 23),
                    "The tile on the right reads as a window bay");
            assertEquals(CampusStyle.NEGATIVE_TEXT.getRGB(), image.getRGB(x + 30, y + 3),
                    "The plaque uses the same one-cell width as CMPT 225");
        });
    }

    @Test
    void studentRendersOnTheShiftedComputingScienceDoorCenter() throws Exception {
        onEdt(() -> {
            Game game = new Game(false);
            game.setMapSeed(3L);
            game.start();
            var first = game.getCourses().get(0);
            Position tile = first.getPosition();
            game.getStudent().setPosition(tile);
            assertSame(first, game.beginCourse());
            assertTrue(game.answerCourse(game.getActiveQuestion().getAnswerIndex()));
            GameBoardPanel board = board(game);
            var frame = board.fullViewBounds();
            BufferedImage image = paint(board, frame.getSize());
            BufferedImage student = new CampusSprites().person(false, Direction.DOWN, 0);
            int left = GameBoardPanel.MARGIN + tile.getCol() * GameBoardPanel.CELL - frame.x - 6;
            int top = GameBoardPanel.MARGIN_TOP + tile.getRow() * GameBoardPanel.CELL - frame.y;
            for (int y = 0; y < student.getHeight(); y++) {
                for (int x = 0; x < student.getWidth(); x++) {
                    int pixel = student.getRGB(x, y);
                    if ((pixel >>> 24) == 255) {
                        assertEquals(pixel, image.getRGB(left + x, top + y));
                    }
                }
            }
        });
    }

    @Test
    void pauseChangesTheSceneAndResumeRestoresTheSameFrame() throws Exception {
        onEdt(() -> {
            GameBoardPanel board = board(new Game());
            Dimension size = board.getPreferredSize();
            BufferedImage active = paint(board, size);
            board.setPaused(true);
            BufferedImage paused = paint(board, size);
            assertTrue(changedPixels(active, paused, 0, 0, size.width, size.height)
                    > size.width * size.height / 4, "Pause should visibly dim the campus");
            board.setPaused(false);
            BufferedImage resumed = paint(board, size);
            assertEquals(0, changedPixels(active, resumed, 0, 0, size.width, size.height));
        });
    }

    @Test
    void anUnshownBoardKeepsItsAnimationTimerStopped() throws Exception {
        onEdt(() -> {
            GameBoardPanel board = board(new Game());
            board.modelUpdated();
            assertFalse(board.isShowing());
            assertFalse(timer(board).isRunning());
            board.setPaused(true);
            board.setPaused(false);
            board.setSuspended(true);
            board.setSuspended(false);
            assertFalse(timer(board).isRunning());
        });
    }

    @Test
    void animationRequiresVisibilityAndStopsForPauseAndDialogs() throws Exception {
        onEdt(() -> {
            ShowingBoard board = new ShowingBoard(new Game());
            boards.add(board);
            board.showing = true;
            board.modelUpdated();
            assertTrue(timer(board).isRunning());
            board.setSuspended(true);
            assertFalse(timer(board).isRunning());
            board.setSuspended(false);
            assertTrue(timer(board).isRunning());
            board.setPaused(true);
            assertFalse(timer(board).isRunning());
            board.setPaused(false);
            assertTrue(timer(board).isRunning());
            board.showing = false;
            board.modelUpdated();
            assertFalse(timer(board).isRunning());
        });
    }

    @Test
    void quickTurnsAnimateAlongTheirCardinalRoute() throws Exception {
        onEdt(() -> {
            Game game = arrangedGame();
            GameBoardPanel board = board(game);
            assertTrue(game.moveStudent(Direction.RIGHT));
            board.modelUpdated();
            assertTrue(game.moveStudent(Direction.DOWN));
            board.modelUpdated();
            Object walker = walkers(board).get(game.getStudent());
            for (int frame = 0; frame < 36; frame++) {
                advance(walker, 10);
                double row = number(walker, "row");
                double col = number(walker, "col");
                boolean horizontal = Math.abs(row - 1) < .0001 && col >= 1 && col <= 2;
                boolean vertical = Math.abs(col - 2) < .0001 && row >= 1 && row <= 2;
                assertTrue(horizontal || vertical, "A quick turn must follow the corridor corner");
            }
            assertEquals(2, number(walker, "row"), .0001);
            assertEquals(2, number(walker, "col"), .0001);
        });
    }

    @Test
    void aSingleTapKeepsWalkingThroughTheHeldKeyRepeatInterval() throws Exception {
        onEdt(() -> {
            Game game = arrangedGame();
            GameBoardPanel board = board(game);
            assertTrue(game.moveStudent(Direction.RIGHT));
            board.modelUpdated();
            Object walker = walkers(board).get(game.getStudent());

            advance(walker, 40);
            assertEquals(1.25, number(walker, "col"), .0001);
            assertEquals(0, walkFrame(walker));
            advance(walker, 40);
            assertEquals(1.5, number(walker, "col"), .0001);
            assertEquals(1, walkFrame(walker));
            advance(walker, 30);
            assertTrue((boolean) invoke(walker, "moving"),
                    "The student must not stop after the old 110 ms glide");
            assertEquals(1, walkFrame(walker));
            advance(walker, 50);
            assertEquals(2, number(walker, "col"), .0001);
            assertFalse((boolean) invoke(walker, "moving"));
            assertEquals(2, walkFrame(walker), "Keep the gait at a tile boundary while a held step arrives");
            advance(walker, 80);
            assertEquals(0, walkFrame(walker), "A released tap settles after a short pause");
            assertEquals(new Position(1, 2), game.getStudent().getPosition());
            assertEquals(0, game.getTickCount(), "Visual movement must not advance the game clock");
        });
    }

    @Test
    void successiveStepsContinueTheGaitAndIgnoreTheGlobalEffectClock() throws Exception {
        onEdt(() -> {
            Game game = arrangedGame();
            GameBoardPanel board = board(game);
            game.moveStudent(Direction.RIGHT);
            board.modelUpdated();
            Object walker = walkers(board).get(game.getStudent());
            advance(walker, 80);
            assertEquals(1, walkFrame(walker));
            setField(board, "animationMillis", 100_000.0);
            assertEquals(1, walkFrame(walker),
                    "A character's pose must not change when the bonus/effect clock changes");
            advance(walker, 80);

            game.moveStudent(Direction.DOWN);
            board.modelUpdated();
            assertEquals(2, walkFrame(walker), "The next step should use the other foot");
            advance(walker, 80);
            assertEquals(3, walkFrame(walker));
            advance(walker, 80);
            assertEquals(2, number(walker, "walkedTiles"), .0001);
            assertEquals(0, walkFrame(walker));
        });
    }

    @Test
    void teleportingOrRestartingClearsTheOldWalkingPhase() throws Exception {
        onEdt(() -> {
            Game game = arrangedGame();
            GameBoardPanel board = board(game);
            game.moveStudent(Direction.RIGHT);
            board.modelUpdated();
            Object walker = walkers(board).get(game.getStudent());
            advance(walker, 80);
            assertEquals(1, walkFrame(walker));

            game.getStudent().setPosition(new Position(4, 4));
            board.modelUpdated();
            assertEquals(4, number(walker, "row"), .0001);
            assertEquals(4, number(walker, "col"), .0001);
            assertEquals(0, number(walker, "walkedTiles"), .0001);
            assertEquals(0, walkFrame(walker));
            assertFalse((boolean) invoke(walker, "moving"));

            game.start();
            board.modelUpdated();
            Object restarted = walkers(board).get(game.getStudent());
            assertEquals(0, number(restarted, "walkedTiles"), .0001);
            assertEquals(0, walkFrame(restarted));
        });
    }

    @Test
    void pauseAndCourseDialogsFreezeTheWalkingPose() throws Exception {
        onEdt(() -> {
            Game game = arrangedGame();
            ShowingBoard board = new ShowingBoard(game);
            boards.add(board);
            board.showing = true;
            game.moveStudent(Direction.RIGHT);
            board.modelUpdated();
            Object walker = walkers(board).get(game.getStudent());
            advance(walker, 80);
            double phase = number(walker, "walkedTiles");
            double col = number(walker, "col");

            board.setPaused(true);
            invoke(board, "animate");
            assertEquals(phase, number(walker, "walkedTiles"));
            assertEquals(col, number(walker, "col"));
            assertEquals(1, walkFrame(walker));

            board.setSuspended(true);
            board.setPaused(false);
            invoke(board, "animate");
            assertEquals(phase, number(walker, "walkedTiles"));
            assertEquals(col, number(walker, "col"));
            assertEquals(1, walkFrame(walker));
            assertFalse(timer(board).isRunning());
        });
    }

    @Test
    void queuedTapsCannotSpeedAcrossTwoTilesInOneAnimationFrame() throws Exception {
        onEdt(() -> {
            Game game = arrangedGame();
            GameBoardPanel board = board(game);
            for (Direction direction : new Direction[] {
                    Direction.RIGHT, Direction.DOWN, Direction.LEFT, Direction.UP }) {
                assertTrue(game.moveStudent(direction));
                board.modelUpdated();
            }
            Object walker = walkers(board).get(game.getStudent());
            advance(walker, 80);
            assertEquals(1, number(walker, "row"), .0001);
            assertEquals(1.5, number(walker, "col"), .0001,
                    "Queued input must keep a normal step duration instead of jumping ahead");
            advance(walker, 80);
            assertEquals(1, number(walker, "row"), .0001);
            assertEquals(2, number(walker, "col"), .0001);
        });
    }

    @Test
    void courseMarkerMovesToTheNextCourseAndResetsForANewGame() throws Exception {
        onEdt(() -> {
            Game game = arrangedGame();
            GameBoardPanel board = board(game);
            for (var course : game.getCourses()) {
                assertSame(course, board.objectiveCourse());
                assertEquals(game.getPassedCourseCount() == 0 ? "START HERE" : "NEXT", board.objectiveLabel(course));
                game.getStudent().setPosition(course.getPosition());
                assertSame(course, game.beginCourse());
                assertTrue(game.answerCourse(game.getActiveQuestion().getAnswerIndex()));
                board.modelUpdated();
                assertNotSame(course, board.objectiveCourse());
            }
            assertNull(board.objectiveCourse());
            game.start();
            board.modelUpdated();
            assertSame(game.getCourses().get(0), board.objectiveCourse());
            assertEquals("START HERE", board.objectiveLabel(board.objectiveCourse()));
        });
    }

    @Test
    void failedAndCancelledAnswersKeepTheMarkerOnTheUnfinishedCourse() throws Exception {
        onEdt(() -> {
            Game game = arrangedGame();
            GameBoardPanel board = board(game);
            var course = game.getCourses().get(0);
            game.getStudent().setPosition(course.getPosition());
            assertSame(course, game.beginCourse());
            game.cancelCourse();
            assertSame(course, board.objectiveCourse());
            assertEquals("START HERE", board.objectiveLabel(course));
            assertSame(course, game.beginCourse());
            assertTrue(game.answerCourse((game.getActiveQuestion().getAnswerIndex() + 1) % 4));
            assertSame(course, board.objectiveCourse());
            assertEquals("RETRY", board.objectiveLabel(course));
        });
    }

    @Test
    void closeCameraClampsToEveryCampusEdge() throws Exception {
        onEdt(() -> {
            Game game = arrangedGame();
            GameBoardPanel board = board(game);
            board.setSize(952, 660);
            board.setFullMap(false);
            for (Position position : new Position[] {new Position(0, 0), new Position(18, 28), new Position(9, 14)}) {
                game.getStudent().setPosition(position);
                board.modelUpdated();
                var camera = board.cameraBounds();
                assertTrue(camera.x >= 0 && camera.y >= 0);
                assertTrue(camera.x + camera.width <= board.getPreferredSize().width);
                assertTrue(camera.y + camera.height <= board.getPreferredSize().height);
                assertTrue(camera.width < board.getPreferredSize().width);
                assertDoesNotThrow(() -> paint(board, new Dimension(952, 660)));
            }
        });
    }

    @Test
    void startsInNormalViewAndZoomIsAnExplicitPlayerChoice() throws Exception {
        onEdt(() -> {
            GameBoardPanel board = new GameBoardPanel(new Game());
            boards.add(board);
            assertTrue(board.isFullMap(), "A new window must start with the complete campus visible");
            board.getActionMap().get("view-map").actionPerformed(null);
            assertFalse(board.isFullMap(), "The player can opt into zoom");
            board.getActionMap().get("view-map-release").actionPerformed(null);
            board.getActionMap().get("view-map").actionPerformed(null);
            assertTrue(board.isFullMap(), "The player can return to normal view");
        });
    }

    @Test
    void fullMapToggleChangesTheViewWithoutMovingTheStudent() throws Exception {
        onEdt(() -> {
            Game game = arrangedGame();
            GameBoardPanel board = board(game);
            Position position = game.getStudent().getPosition();
            board.setFullMap(false);
            var close = paint(board, board.getPreferredSize());
            board.setFullMap(true);
            var overview = paint(board, board.getPreferredSize());
            assertTrue(changedPixels(close, overview, 0, 0, close.getWidth(), close.getHeight()) > 1000);
            assertEquals(position, game.getStudent().getPosition());
            assertEquals(0, game.getTickCount());
        });
    }

    @Test
    void heldViewKeyTogglesOnlyOnceAndReleaseAllowsTheNextToggle() throws Exception {
        onEdt(() -> {
            GameBoardPanel board = board(new Game());
            board.setFullMap(false);
            var press = board.getActionMap().get("view-map");
            press.actionPerformed(null);
            press.actionPerformed(null);
            assertTrue(board.isFullMap());
            board.getActionMap().get("view-map-release").actionPerformed(null);
            press.actionPerformed(null);
            assertFalse(board.isFullMap());
        });
    }

    @Test
    void pauseNoticeButtonsCallTheirRegisteredActions() throws Exception {
        onEdt(() -> {
            GameBoardPanel board = board(new Game());
            int[] calls = new int[3];
            board.setPauseActions(e -> calls[0]++, e -> calls[1]++, e -> calls[2]++);
            board.setSize(952, 660);
            board.setPaused(true);
            ((javax.swing.JButton) field(board, "resumeButton")).doClick(0);
            ((javax.swing.JButton) field(board, "recordButton")).doClick(0);
            ((javax.swing.JButton) field(board, "menuButton")).doClick(0);
            assertArrayEquals(new int[]{1, 1, 1}, calls);
            assertFalse(((javax.swing.JButton) field(board, "resumeButton")).isFocusable());
        });
    }

    @Test
    void cameraFollowsTheVisualStepInsteadOfJumpingToTheLogicalDestination() throws Exception {
        onEdt(() -> {
            Game game = arrangedGame();
            game.getStudent().setPosition(new Position(9, 14));
            game.getGameMap().getCell(new Position(9, 15)).setWalkable(true);
            GameBoardPanel board = board(game);
            board.setSize(952, 660);
            int before = board.cameraBounds().x;
            game.moveStudent(Direction.RIGHT);
            board.modelUpdated();
            assertEquals(before, board.cameraBounds().x);
            advance(walkers(board).get(game.getStudent()), 80);
            assertEquals(before + 16, board.cameraBounds().x);
        });
    }

    @Test
    void identicalPickupsInOneWorldTickEachCreateCreditFeedback() throws Exception {
        onEdt(() -> {
            Game game = arrangedGame();
            game.getRewards().add(new RegularReward(new Position(1, 2), 3));
            game.getRewards().add(new RegularReward(new Position(2, 2), 3));
            GameBoardPanel board = board(game);
            game.moveStudent(Direction.RIGHT);
            board.modelUpdated();
            game.moveStudent(Direction.DOWN);
            board.modelUpdated();
            assertEquals(6, game.getStudent().getCredits());
            assertEquals(0, game.getTickCount());
            assertEquals(2, ((List<?>) field(board, "creditFloats")).size());
            board.modelUpdated();
            assertEquals(2, ((List<?>) field(board, "creditFloats")).size(),
                    "A repaint without a credit change must not repeat feedback");
        });
    }

    @Test
    void aNewMapClearsPendingMovementAndFeedback() throws Exception {
        onEdt(() -> {
            Game game = arrangedGame();
            GameBoardPanel board = board(game);
            game.moveStudent(Direction.RIGHT);
            game.getStudent().addCredits(3);
            board.modelUpdated();
            GameMap previous = game.getGameMap();
            game.start();
            board.modelUpdated();
            assertNotSame(previous, game.getGameMap());
            assertTrue(((List<?>) field(board, "creditFloats")).isEmpty());
            Object walker = walkers(board).get(game.getStudent());
            Position entrance = game.getGameMap().getEntrancePosition();
            assertEquals(entrance.getRow(), number(walker, "row"));
            assertEquals(entrance.getCol(), number(walker, "col"));
            assertDoesNotThrow(() -> paint(board, board.getPreferredSize()));
            assertFalse(timer(board).isRunning());
        });
    }

    @Test
    void menuConstructionCanRenderBeforeTheFirstGameExists() throws Exception {
        onEdt(() -> {
            Game game = new Game(false);
            GameBoardPanel board = board(game);
            assertDoesNotThrow(() -> paint(board, board.getPreferredSize()));
            game.start();
            board.modelUpdated();
            assertDoesNotThrow(() -> paint(board, board.getPreferredSize()));
        });
    }

    private Game arrangedGame() {
        Game game = new Game();
        game.getProfessors().clear();
        game.getRewards().clear();
        game.getPenalties().clear();
        game.getBonusRewards().clear();
        for (int row = 1; row <= 2; row++) {
            for (int col = 1; col <= 2; col++) {
                game.getGameMap().getCell(new Position(row, col)).setWalkable(true);
            }
        }
        game.getStudent().setPosition(new Position(1, 1));
        return game;
    }

    private GameBoardPanel board(Game game) {
        GameBoardPanel board = new GameBoardPanel(game);
        board.setFullMap(true);
        boards.add(board);
        return board;
    }

    private BufferedImage paint(GameBoardPanel board, Dimension size) {
        board.setSize(size);
        BufferedImage image = new BufferedImage(size.width, size.height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        try {
            board.paint(graphics);
        } finally {
            graphics.dispose();
        }
        return image;
    }

    private int changedPixels(BufferedImage first, BufferedImage second, int x, int y, int width, int height) {
        int count = 0;
        for (int row = y; row < y + height; row++) {
            for (int col = x; col < x + width; col++) {
                if (first.getRGB(col, row) != second.getRGB(col, row)) count++;
            }
        }
        return count;
    }

    private Timer timer(GameBoardPanel board) { return (Timer) field(board, "animation"); }
    private Map<?, ?> walkers(GameBoardPanel board) { return (Map<?, ?>) field(board, "walkers"); }
    private double number(Object target, String name) { return ((Number) field(target, name)).doubleValue(); }
    private int walkFrame(Object walker) { return ((Number) invoke(walker, "frame")).intValue(); }

    private Object invoke(Object target, String name) {
        try {
            Class<?> type = target instanceof GameBoardPanel ? GameBoardPanel.class : target.getClass();
            Method method = type.getDeclaredMethod(name);
            method.setAccessible(true);
            return method.invoke(target);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
    }

    private void setField(Object target, String name, Object value) {
        try {
            Class<?> type = target instanceof GameBoardPanel ? GameBoardPanel.class : target.getClass();
            Field field = type.getDeclaredField(name);
            field.setAccessible(true);
            field.set(target, value);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
    }

    private Object field(Object target, String name) {
        try {
            Class<?> type = target instanceof GameBoardPanel ? GameBoardPanel.class : target.getClass();
            Field field = type.getDeclaredField(name);
            field.setAccessible(true);
            return field.get(target);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
    }

    private void advance(Object walker, double elapsed) {
        try {
            Method advance = walker.getClass().getDeclaredMethod("advance", double.class);
            advance.setAccessible(true);
            advance.invoke(walker, elapsed);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
    }

    private void onEdt(Runnable check) throws Exception { SwingUtilities.invokeAndWait(check); }

    private static class ShowingBoard extends GameBoardPanel {
        boolean showing;
        ShowingBoard(Game game) { super(game); }
        @Override public boolean isShowing() { return showing; }
    }
}
