package campussurvival.model;

/**
 * Base class for movable characters on the campus board.
 * Each character has a current grid position.
 */
public abstract class Character {

    /** Current grid position of the character. */
    protected Position position;

    /**
     * Creates a character at the supplied position.
     *
     * @param position initial board position
     */
    public Character(Position position) {
        this.position = position;
    }

    /**
     * Returns the character's current board position.
     *
     * @return current position
     */
    public Position getPosition() {
        return position;
    }

    /**
     * Sets the character's current board position.
     *
     * @param position new position
     */
    public void setPosition(Position position) {
        this.position = position;
    }

    /**
     * Moves the character one cell in the supplied direction.
     * This method updates coordinates only and does not perform
     * map collision validation.
     *
     * @param direction direction of movement
     */
    public void move(Direction direction) {
        if (direction != Direction.NONE && position != null) {
            position = position.translate(
                    direction.getDRow(),
                    direction.getDCol()
            );
        }
    }
}

