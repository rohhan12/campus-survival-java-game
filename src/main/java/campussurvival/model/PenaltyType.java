package campussurvival.model;

/**
 * Enumerates the academic penalty types that can appear in the game.
 * Each penalty type has a description and an associated credit deduction.
 */
public enum PenaltyType {

    /** Failed exam penalty that deducts four credits. */
    FAILED_EXAM("Failed Exam", -4),

    /** Missed assignment deadline penalty that deducts two credits. */
    MISSED_DEADLINE("Missed Assignment Deadline", -2);

    private final String description;
    private final int deduction;

    /**
     * Creates a penalty type.
     *
     * @param description player-facing description of the penalty
     * @param deduction credit adjustment applied when the penalty is collected
     */
    PenaltyType(String description, int deduction) {
        this.description = description;
        this.deduction = deduction;
    }

    /**
     * Returns the player-facing description of this penalty.
     *
     * @return penalty description
     */
    public String getDescription() {
        return description;
    }

    /**
     * Returns the credit deduction associated with this penalty.
     *
     * @return negative credit adjustment
     */
    public int getDeduction() {
        return deduction;
    }
}

