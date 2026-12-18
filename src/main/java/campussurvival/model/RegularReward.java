package campussurvival.model;

/**
 * Represents a standard course-credit reward worth three or four credits.
 */
public class RegularReward extends Reward {

    /**
     * Creates a regular reward.
     *
     * @param position board position of the reward
     * @param amount number of credits awarded
     */
    public RegularReward(Position position, int amount) {
        super(position, amount);
    }

    /**
     * Applies this reward's credit value to the supplied student.
     *
     * @param student student receiving the reward; ignored when null
     */
    @Override
    public void apply(Student student) {
        if (student != null) {
            student.addCredits(this.amount);
        }
    }
}

