package campussurvival.model;

import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Fixed obstacle fixtures make professor pathfinding assertions deterministic. */
class ProfessorTest {
    @Test
    void professorHasItsAssignedNameAndOneCellSpeed() {
        Professor professor = new Professor(new Position(2, 2), "Test Professor");
        assertEquals("Test Professor", professor.getName());
        assertEquals(1, professor.getChaseSpeed());
    }

    @Test
    void chaseMovesOneCellAlongAnOpenCorridor() {
        GameMap map = closedMap();
        open(map, 2, 2); open(map, 2, 3); open(map, 2, 4);
        Professor professor = new Professor(new Position(2, 2), "Test Professor");
        Student student = new Student(new Position(2, 4));
        professor.chase(student, map, List.of(professor));
        assertEquals(new Position(2, 3), professor.getPosition());
        professor.chase(student, map, List.of(professor));
        assertEquals(student.getPosition(), professor.getPosition());
    }

    @Test
    void shortestRouteGoesAroundTheWallInsteadOfThroughIt() {
        GameMap map = closedMap();
        open(map, 2, 2); open(map, 2, 4);
        open(map, 1, 2); open(map, 1, 3); open(map, 1, 4);
        Professor professor = new Professor(new Position(2, 2), "Test Professor");
        Student student = new Student(new Position(2, 4));
        Position[] expected = { new Position(1, 2), new Position(1, 3),
                new Position(1, 4), new Position(2, 4) };
        for (Position position : expected) {
            professor.chase(student, map, List.of(professor));
            assertEquals(position, professor.getPosition());
            assertTrue(map.isWalkable(position));
        }
        assertFalse(map.isWalkable(new Position(2, 3)));
    }

    @Test
    void enclosedProfessorStaysPutWhenNoPathExists() {
        GameMap map = closedMap();
        open(map, 2, 2); open(map, 4, 4);
        Professor professor = new Professor(new Position(2, 2), "Test Professor");
        professor.chase(new Student(new Position(4, 4)), map, List.of());
        assertEquals(new Position(2, 2), professor.getPosition());
    }

    @Test
    void occupiedCorridorPreventsProfessorsFromOverlapping() {
        GameMap map = closedMap();
        open(map, 2, 2); open(map, 2, 3); open(map, 2, 4);
        Professor first = new Professor(new Position(2, 2), "First");
        Professor second = new Professor(new Position(2, 3), "Second");
        first.chase(new Student(new Position(2, 4)), map, List.of(first, second));
        assertEquals(new Position(2, 2), first.getPosition());
        assertNotEquals(second.getPosition(), first.getPosition());
    }

    @Test
    void unreachableStudentStillAllowsACloserReachableAlternative() {
        GameMap map = closedMap();
        open(map, 2, 2); open(map, 2, 3); open(map, 2, 4); open(map, 2, 6);
        Professor professor = new Professor(new Position(2, 2), "Test Professor");
        Student student = new Student(new Position(2, 6));
        professor.chase(student, map, null);
        assertEquals(new Position(2, 3), professor.getPosition());
        professor.chase(student, map, null);
        assertEquals(new Position(2, 4), professor.getPosition());
        professor.chase(student, map, null);
        assertEquals(new Position(2, 4), professor.getPosition());
    }

    @Test
    void missingInputsAndAlreadyReachedStudentDoNotMove() {
        GameMap map = closedMap();
        Professor professor = new Professor(new Position(2, 2), "Test Professor");
        assertDoesNotThrow(() -> professor.chase(null, map, List.of()));
        assertDoesNotThrow(() -> professor.chase(new Student(new Position(3, 3)), null, List.of()));
        professor.chase(new Student(new Position(2, 2)), map, List.of());
        assertEquals(new Position(2, 2), professor.getPosition());
        professor.setPosition(null);
        assertDoesNotThrow(() -> professor.chase(new Student(new Position(3, 3)), map, List.of()));
    }

    @Test
    void steppingOntoProfessorImmediatelyLosesAndRecordsItsName() {
        Game game = new Game();
        Position target = game.getGameMap().getEntrancePosition().translate(0, 1);
        game.getProfessors().clear();
        game.getProfessors().add(new Professor(target, "Prof. Capture"));
        assertTrue(game.moveStudent(Direction.RIGHT));
        assertEquals(GameStatus.LOSE, game.getStatus());
        assertEquals("Caught by Prof. Capture!", game.getLoseReason());
    }

    @Test
    void movingProfessorCapturesStudentOnItsFirstScheduledWorldStep() {
        Game game = new Game();
        game.start(Difficulty.HARD);
        game.getProfessors().clear();
        Position target = game.getGameMap().getEntrancePosition().translate(0, 1);
        game.getProfessors().add(new Professor(target, "Prof. Chase"));
        for (int i = 0; i < 3; i++) game.advanceWorld();
        assertEquals(GameStatus.PLAYING, game.getStatus());
        game.advanceWorld();
        assertEquals(GameStatus.LOSE, game.getStatus());
        assertEquals("Caught by Prof. Chase!", game.getLoseReason());
    }

    private GameMap closedMap() {
        GameMap map = new GameMap(276L);
        for (int row = 0; row < map.getRows(); row++) {
            for (int col = 0; col < map.getCols(); col++) {
                Cell cell = map.getCell(new Position(row, col));
                cell.setType(CellType.WALL);
                cell.setWalkable(false);
            }
        }
        return map;
    }

    private void open(GameMap map, int row, int col) {
        Cell cell = map.getCell(new Position(row, col));
        cell.setType(CellType.EMPTY);
        cell.setWalkable(true);
    }
}
