package campussurvival.model;

/**
 * Represents a single cell on the campus game board.
 * A cell stores its type and whether characters may currently enter it.
 */
public class Cell {
    private CellType type;
    private boolean isWalkable;

    /**
     * Creates a board cell.
     *
     * @param type type of cell
     * @param isWalkable whether characters may enter the cell
     */
    public Cell(CellType type, boolean isWalkable) {
        this.type = type;
        this.isWalkable = isWalkable;
    }

    /**
     * Returns the type of this cell.
     *
     * @return current cell type
     */
    public CellType getType() {
        return type;
    }

    /**
     * Changes the type of this cell.
     *
     * @param type new cell type
     */
    public void setType(CellType type) {
        this.type = type;
    }

    /**
     * Reports whether this cell may currently be entered.
     *
     * @return true when the cell is walkable
     */
    public boolean isWalkable() {
        return isWalkable;
    }

    /**
     * Changes whether this cell may be entered.
     *
     * @param walkable new walkability state
     */
    public void setWalkable(boolean walkable) {
        isWalkable = walkable;
    }
}

