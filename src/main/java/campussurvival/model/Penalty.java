package campussurvival.model;

/**
 * Represents an academic penalty placed on the board that deducts credits
 * when collected by the student.
 */
public class Penalty {
    private Position position;
    private PenaltyType type;
    private int amount;

    /**
     * Creates a penalty at the supplied board position.
     *
     * @param position position of the penalty
     * @param type penalty type determining the credit deduction
     */
    public Penalty(Position position, PenaltyType type) {
        this.position = position;
        this.type = type;
        this.amount = type.getDeduction();
    }

    /**
     * Returns the board position of this penalty.
     *
     * @return penalty position
     */
    public Position getPosition() {
        return position;
    }

    /**
     * Returns the type of this penalty.
     *
     * @return penalty type
     */
    public PenaltyType getType() {
        return type;
    }

    /**
     * Returns the credit adjustment associated with this penalty.
     *
     * @return negative credit amount
     */
    public int getAmount() {
        return amount;
    }

    /**
     * Applies this penalty's credit deduction to a student.
     *
     * @param student student receiving the penalty; ignored when null
     */
    public void apply(Student student) {
        if (student != null) {
            student.addCredits(amount);
        }
    }
}

