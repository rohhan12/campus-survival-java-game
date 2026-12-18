package campussurvival.model;

/**
 * Base class for items that award credits to the student.
 */
public abstract class Reward {

    /** Board position of this reward. */
    protected Position position;

    /** Number of credits awarded by this reward. */
    protected int amount;

    /**
     * Creates a reward.
     *
     * @param position board position of the reward
     * @param amount credit value awarded by the reward
     */
    public Reward(Position position, int amount) {
        this.position = position;
        this.amount = amount;
    }

    /**
     * Returns the board position of this reward.
     *
     * @return reward position
     */
    public Position getPosition() {
        return position;
    }

    /**
     * Returns the credit value of this reward.
     *
     * @return reward amount
     */
    public int getAmount() {
        return amount;
    }

    /**
     * Applies this reward to a student.
     *
     * @param student student receiving the reward
     */
    public abstract void apply(Student student);
}

