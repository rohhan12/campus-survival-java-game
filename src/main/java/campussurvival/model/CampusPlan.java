package campussurvival.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A generated campus: one character per tile plus the buildings placed on it.
 *
 * <p>The plan is the single source of truth. {@link GameMap} reads it for
 * collisions and the renderer reads the same characters to draw, so a tile that
 * looks like paving is walkable and a tile that looks like a wall is not.</p>
 *
 * <p>Walkable characters: {@code .} main paving, {@code ,} secondary paving,
 * {@code c} concrete plaza, {@code S} entrance gate,
 * {@code X} Graduation Hall door (open only after the exit unlocks) and
 * {@code 1 2 3} the course doors. Everything else blocks movement: building
 * letters ({@code C L Q G K}), {@code #} lawn, {@code h} hedge, {@code w} low
 * concrete wall, {@code p} raised planter, {@code W} pool, and the scenery
 * {@code T N s b l k f i} drawn over lawn.</p>
 */
public final class CampusPlan {
    /** Main paving. */
    public static final char MAIN = '.';
    /** Secondary paving: shortcuts and side routes. */
    public static final char SIDE = ',';
    /** Concrete plaza of the quad. */
    public static final char PLAZA = 'c';
    /** Entrance gate on the left edge. */
    public static final char GATE = 'S';
    /** Graduation Hall door. */
    public static final char EXIT = 'X';
    /** Lawn. */
    public static final char LAWN = '#';
    /** Connected hedge. */
    public static final char HEDGE = 'h';
    /** Low concrete wall. */
    public static final char WALL = 'w';
    /** Raised planter. */
    public static final char PLANTER = 'p';
    /** Pool of the Academic Quadrangle courtyard. */
    public static final char POOL = 'W';

    /**
     * An axis-aligned block of tiles.
     *
     * @param row first row
     * @param col first column
     * @param rows height in tiles
     * @param cols width in tiles
     */
    public record Rect(int row, int col, int rows, int cols) {
        /**
         * @param r row to test
         * @param c column to test
         * @return whether the tile lies inside the rectangle
         */
        public boolean contains(int r, int c) {
            return r >= row && r < row + rows && c >= col && c < col + cols;
        }
    }

    /**
     * A building placed on the campus.
     *
     * @param type which building
     * @param bounds footprint in tiles
     * @param door door tile, or null for the bookstore
     */
    public record Placed(CampusBuilding type, Rect bounds, Position door) {
        /** @return the tile in front of the door, or null when there is no door */
        public Position approach() {
            return door == null ? null : door.translate(1, 0);
        }
    }

    private final long seed;
    private final char[][] tiles;
    private final List<Placed> buildings;
    private final Position entrance;
    private final Rect pool;
    private final Rect quad;

    CampusPlan(long seed, char[][] tiles, List<Placed> buildings, Position entrance,
            Rect quad, Rect pool) {
        this.seed = seed;
        this.tiles = tiles;
        this.buildings = List.copyOf(buildings);
        this.entrance = entrance;
        this.quad = quad;
        this.pool = pool;
    }

    /** @return seed that reproduces this campus */
    public long getSeed() { return seed; }

    /** @return number of tile rows */
    public int getRows() { return tiles.length; }

    /** @return number of tile columns */
    public int getCols() { return tiles[0].length; }

    /**
     * @param row tile row
     * @param col tile column
     * @return the plan character, or a lawn character outside the plan
     */
    public char tile(int row, int col) {
        if (row < 0 || row >= tiles.length || col < 0 || col >= tiles[0].length) {
            return LAWN;
        }
        return tiles[row][col];
    }

    /** @return a copy of the tiles, rows by columns */
    public char[][] tiles() {
        char[][] copy = new char[tiles.length][];
        for (int row = 0; row < tiles.length; row++) {
            copy[row] = tiles[row].clone();
        }
        return copy;
    }

    /** @return the buildings in drawing order */
    public List<Placed> getBuildings() { return Collections.unmodifiableList(buildings); }

    /**
     * @param type building to find
     * @return the placed building, or null if this campus has none
     */
    public Placed building(CampusBuilding type) {
        for (Placed placed : buildings) {
            if (placed.type() == type) {
                return placed;
            }
        }
        return null;
    }

    /** @return the entrance gate on the left edge */
    public Position getEntrance() { return entrance; }

    /** @return the Graduation Hall door tile */
    public Position getExit() { return building(CampusBuilding.GRADUATION_HALL).door(); }

    /** @return the tile in front of the Graduation Hall door */
    public Position getExitApproach() { return building(CampusBuilding.GRADUATION_HALL).approach(); }

    /** @return the doors of CMPT 120, CMPT 125 and CMPT 225, in that order */
    public List<Position> getCourseDoors() {
        List<Position> doors = new ArrayList<>();
        doors.add(building(CampusBuilding.COMPUTING_SCIENCE).door());
        doors.add(building(CampusBuilding.COMPUTING_LAB).door());
        doors.add(building(CampusBuilding.ACADEMIC_QUADRANGLE).door());
        return doors;
    }

    /** @return the tiles in front of the three course doors */
    public List<Position> getCourseApproaches() {
        List<Position> approaches = new ArrayList<>();
        for (Position door : getCourseDoors()) {
            approaches.add(door.translate(1, 0));
        }
        return approaches;
    }

    /** @return the Academic Quadrangle courtyard, including its walkway */
    public Rect getQuad() { return quad; }

    /** @return the courtyard pool (drawn as one picture) */
    public Rect getPool() { return pool; }

    /**
     * @param symbol plan character
     * @return whether a character can ever be walked on
     */
    public static boolean isPath(char symbol) {
        return symbol == MAIN || symbol == SIDE || symbol == PLAZA
                || symbol == GATE || symbol == EXIT || (symbol >= '1' && symbol <= '3');
    }

    /**
     * @param symbol plan character
     * @return whether the character is one of the three course doors
     */
    public static boolean isCourseDoor(char symbol) {
        return symbol >= '1' && symbol <= '3';
    }

    /**
     * @param row tile row
     * @param col tile column
     * @return whether the tile is walkable (the exit door counts as walkable here)
     */
    public boolean isWalkable(int row, int col) {
        return isPath(tile(row, col));
    }

    /** @return the plan as text, one line per row, for logs and bug reports */
    public String toAscii() {
        StringBuilder text = new StringBuilder();
        for (char[] row : tiles) {
            text.append(row).append('\n');
        }
        return text.toString();
    }
}
