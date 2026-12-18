package campussurvival.model;

import java.util.Objects;

/**
 * Represents a coordinate position on the game grid.
 * A position stores a row and column value.
 */
public class Position {
    private int row;
    private int col;

    /**
     * Creates a grid position.
     *
     * @param row row coordinate
     * @param col column coordinate
     */
    public Position(int row, int col) {
        this.row = row;
        this.col = col;
    }

    /**
     * Returns the row coordinate.
     *
     * @return row coordinate
     */
    public int getRow() {
        return row;
    }

    /**
     * Returns the column coordinate.
     *
     * @return column coordinate
     */
    public int getCol() {
        return col;
    }

    /**
     * Changes the row coordinate.
     *
     * @param row new row coordinate
     */
    public void setRow(int row) {
        this.row = row;
    }

    /**
     * Changes the column coordinate.
     *
     * @param col new column coordinate
     */
    public void setCol(int col) {
        this.col = col;
    }

    /**
     * Creates a new position offset from this position.
     *
     * @param dRow row offset
     * @param dCol column offset
     * @return translated position
     */
    public Position translate(int dRow, int dCol) {
        return new Position(this.row + dRow, this.col + dCol);
    }

    /**
     * Compares this position with another object by row and column.
     *
     * @param o object to compare
     * @return true when both positions have identical coordinates
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;

        Position position = (Position) o;

        return row == position.row
                && col == position.col;
    }

    /**
     * Returns a hash code based on the row and column coordinates.
     *
     * @return position hash code
     */
    @Override
    public int hashCode() {
        return Objects.hash(row, col);
    }

    /**
     * Returns this position in "(row, col)" form.
     *
     * @return formatted coordinate string
     */
    @Override
    public String toString() {
        return "(" + row + ", " + col + ")";
    }
}

