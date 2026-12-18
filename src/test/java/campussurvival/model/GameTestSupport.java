package campussurvival.model;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Shared arrangements for integration tests using actual movement and map paths. */
public final class GameTestSupport {
    private static final Direction[] DIRECTIONS = {
            Direction.UP, Direction.DOWN, Direction.LEFT, Direction.RIGHT
    };

    private GameTestSupport() { }

    /** Walks a safe route with normal model movement, keeping world ticks stopped. */
    public static void walkTo(Game game, Position target) {
        Position start = game.getStudent().getPosition();
        Set<Position> blocked = new HashSet<>();
        for (Penalty penalty : game.getPenalties()) blocked.add(penalty.getPosition());
        for (Professor professor : game.getProfessors()) blocked.add(professor.getPosition());
        Queue<Position> pending = new ArrayDeque<>();
        Map<Position, Direction> previous = new HashMap<>();
        pending.add(start);
        previous.put(start, Direction.NONE);
        while (!pending.isEmpty() && !previous.containsKey(target)) {
            Position cell = pending.remove();
            for (Direction direction : DIRECTIONS) {
                Position next = cell.translate(direction.getDRow(), direction.getDCol());
                if (game.getGameMap().isWalkable(next) && !blocked.contains(next)
                        && !previous.containsKey(next)) {
                    previous.put(next, direction);
                    pending.add(next);
                }
            }
        }
        assertTrue(previous.containsKey(target), "The arranged destination needs a safe route");
        List<Direction> reversed = new ArrayList<>();
        for (Position cell = target; !cell.equals(start); ) {
            Direction step = previous.get(cell);
            reversed.add(step);
            cell = cell.translate(-step.getDRow(), -step.getDCol());
        }
        for (int i = reversed.size() - 1; i >= 0; i--) {
            assertTrue(game.moveStudent(reversed.get(i)), "An arranged route step should succeed");
            assertEquals(GameStatus.PLAYING, game.getStatus());
        }
        assertEquals(target, game.getStudent().getPosition());
    }

    /** Arranges one ordinary movement into the supplied item or station cell. */
    public static Direction standBeside(Game game, Position target) {
        for (Direction direction : DIRECTIONS) {
            Position adjacent = target.translate(-direction.getDRow(), -direction.getDCol());
            boolean occupied = game.getProfessors().stream()
                    .anyMatch(professor -> professor.getPosition().equals(adjacent));
            if (game.getGameMap().isWalkable(adjacent) && !occupied) {
                game.getStudent().setPosition(adjacent);
                return direction;
            }
        }
        throw new AssertionError("The destination needs an available adjacent cell");
    }

    /** Completes prerequisites in order using the normal question submission API. */
    public static void passAllCourses(Game game) {
        for (Course course : game.getCourses()) {
            walkTo(game, course.getPosition());
            assertSame(course, game.beginCourse());
            assertTrue(game.answerCourse(game.getActiveQuestion().getAnswerIndex()));
            assertTrue(course.isPassed());
        }
    }
}
