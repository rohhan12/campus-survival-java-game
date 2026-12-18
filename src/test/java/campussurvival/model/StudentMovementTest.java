package campussurvival.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Unit checks for coordinates and integration checks for movement through the map. */
class StudentMovementTest {
    @Test
    void studentStartsAtTheEntranceWithZeroCredits() {
        Game game = new Game();
        assertEquals(game.getGameMap().getEntrancePosition(), game.getStudent().getPosition());
        assertEquals(0, game.getStudent().getCredits());
        assertEquals(1, game.getStudent().getYear());
    }

    @Test
    void validMovementMovesOneCellWithoutAdvancingTheWorld() {
        Game game = new Game();
        Position entrance = game.getGameMap().getEntrancePosition();
        assertTrue(game.moveStudent(Direction.RIGHT));
        assertEquals(entrance.translate(0, 1), game.getStudent().getPosition());
        assertEquals(0, game.getTickCount());
    }

    @Test
    void boundaryWallsAndOutsideCoordinatesBlockMovement() {
        Game game = new Game();
        Position entrance = game.getStudent().getPosition();
        assertFalse(game.moveStudent(Direction.LEFT));
        assertFalse(game.moveStudent(Direction.UP));
        assertFalse(game.moveStudent(Direction.DOWN));
        assertEquals(entrance, game.getStudent().getPosition());
    }

    @Test
    void eachBarrierTypeBlocksAnOtherwiseAdjacentStep() {
        Game game = new Game();
        Position target = game.getGameMap().getEntrancePosition().translate(0, 1);
        Cell cell = game.getGameMap().getCell(target);
        for (CellType type : new CellType[] {
                CellType.WALL, CellType.CONSTRUCTION, CellType.PROFESSOR_OFFICE }) {
            cell.setType(type);
            cell.setWalkable(false);
            assertFalse(game.moveStudent(Direction.RIGHT), type.name());
            assertEquals(game.getGameMap().getEntrancePosition(), game.getStudent().getPosition());
        }
    }

    @Test
    void lockedExitCannotBeEntered() {
        Game game = new Game();
        Position approach = game.getGameMap().getExitPosition().translate(0, -1);
        game.getStudent().setPosition(approach);
        assertFalse(game.moveStudent(Direction.RIGHT));
        assertEquals(approach, game.getStudent().getPosition());
        assertEquals(GameStatus.PLAYING, game.getStatus());
    }

    @Test
    void theComputingLabCanOnlyBeEnteredThroughItsCourseCellOnEveryLayout() {
        for (long seed = 0; seed < CampusLayout.values().length; seed++) {
            Game game = new Game(false);
            game.setMapSeed(seed);
            game.start();
            var lab = game.getGameMap().getPlan().building(CampusBuilding.COMPUTING_LAB);
            Position door = lab.door();
            Position nextToEntrance = lab.approach().translate(0, 1);
            assertTrue(game.getGameMap().isWalkable(nextToEntrance));
            game.getStudent().setPosition(nextToEntrance);
            assertFalse(game.moveStudent(Direction.UP));
            assertEquals(nextToEntrance, game.getStudent().getPosition());

            game.getStudent().setPosition(lab.approach());
            assertTrue(game.moveStudent(Direction.UP));
            assertEquals(door, game.getStudent().getPosition());
            assertEquals("CMPT 125", game.getCourseAt(door).getCode());
            assertFalse(game.moveStudent(Direction.LEFT));
            assertFalse(game.moveStudent(Direction.RIGHT));
            assertEquals(door, game.getStudent().getPosition());
        }
    }

    @Test
    void absentDirectionAndMenuStateDoNotMoveTheStudent() {
        Game game = new Game();
        Position start = game.getStudent().getPosition();
        assertFalse(game.moveStudent(null));
        assertFalse(game.moveStudent(Direction.NONE));
        game.quitToMenu();
        assertFalse(game.moveStudent(Direction.RIGHT));
        assertEquals(start, game.getStudent().getPosition());
    }

    @Test
    void directionsHaveTheExpectedCoordinateOffsets() {
        assertEquals(new Position(3, 5), shifted(Direction.UP));
        assertEquals(new Position(5, 5), shifted(Direction.DOWN));
        assertEquals(new Position(4, 4), shifted(Direction.LEFT));
        assertEquals(new Position(4, 6), shifted(Direction.RIGHT));
        assertEquals(new Position(4, 5), shifted(Direction.NONE));
    }

    @Test
    void translatingCreatesANewPositionAndPreservesTheOriginal() {
        Position original = new Position(4, 5);
        Position moved = original.translate(-2, 3);
        assertEquals(new Position(2, 8), moved);
        assertEquals(new Position(4, 5), original);
        assertNotSame(original, moved);
        moved.setRow(7);
        moved.setCol(9);
        assertEquals(new Position(7, 9), moved);
        assertEquals(new Position(4, 5), original);
    }

    @Test
    void positionEqualityHashAndDisplayUseBothCoordinates() {
        Position position = new Position(2, 3);
        assertEquals(position, position);
        assertEquals(position, new Position(2, 3));
        assertEquals(position.hashCode(), new Position(2, 3).hashCode());
        assertNotEquals(position, new Position(3, 3));
        assertNotEquals(position, new Position(2, 4));
        assertNotEquals(position, null);
        assertNotEquals(position, "(2, 3)");
        assertEquals("(2, 3)", position.toString());
    }

    @Test
    void studentCoordinateMovementAndCreditAdjustmentsAreIndependent() {
        Student student = new Student(new Position(4, 5));
        student.move(Direction.UP);
        assertEquals(new Position(3, 5), student.getPosition());
        student.move(Direction.NONE);
        assertEquals(new Position(3, 5), student.getPosition());
        student.setPosition(new Position(8, 9));
        student.setCredits(10);
        student.addCredits(-4);
        student.addCredits(3);
        student.setYear(2);
        assertEquals(new Position(8, 9), student.getPosition());
        assertEquals(9, student.getCredits());
        assertEquals(2, student.getYear());
    }

    private Position shifted(Direction direction) {
        return new Position(4, 5).translate(direction.getDRow(), direction.getDCol());
    }
}
