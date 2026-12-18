package campussurvival.model;

/**
 * Enumerates movement directions on the game grid.
 * Each direction stores its row and column offset.
 */
public enum Direction {

    /** Moves one row upward. */
    UP(-1, 0),

    /** Moves one row downward. */
    DOWN(1, 0),

    /** Moves one column to the left. */
    LEFT(0, -1),

    /** Moves one column to the right. */
    RIGHT(0, 1),

    /** Represents no movement. */
    NONE(0, 0);

    private final int dRow;
    private final int dCol;

    /**
     * Creates a direction from row and column offsets.
     *
     * @param dRow change in row for one movement step
     * @param dCol change in column for one movement step
     */
    Direction(int dRow, int dCol) {
        this.dRow = dRow;
        this.dCol = dCol;
    }

    /**
     * Returns the row offset for this direction.
     *
     * @return row offset
     */
    public int getDRow() {
        return dRow;
    }

    /**
     * Returns the column offset for this direction.
     *
     * @return column offset
     */
    public int getDCol() {
        return dCol;
    }
}

