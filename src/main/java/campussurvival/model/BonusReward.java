package campussurvival.model;

/**
 * Represents a temporary bonus reward that awards credits and expires after
 * a fixed number of world ticks.
 */
public class BonusReward extends Reward {
    private BonusType type;
    private int duration;

    /**
     * Creates a bonus reward with a custom lifetime.
     *
     * @param position board position of the bonus
     * @param type type of bonus reward
     * @param duration number of ticks before the bonus expires
     */
    public BonusReward(Position position, BonusType type, int duration) {
        super(position, type.getCreditBonus());
        this.type = type;
        this.duration = duration;
    }

    /**
     * Creates a bonus reward with the default lifetime of eight ticks.
     *
     * @param position board position of the bonus
     * @param type type of bonus reward
     */
    public BonusReward(Position position, BonusType type) {
        this(position, type, 8);
    }

    /**
     * Returns the type of this bonus reward.
     *
     * @return bonus type
     */
    public BonusType getType() {
        return type;
    }

    /**
     * Returns the number of ticks remaining before expiration.
     *
     * @return remaining lifetime in ticks
     */
    public int getDuration() {
        return duration;
    }

    /**
     * Advances the bonus lifetime by one world tick.
     */
    public void tick() {
        if (duration > 0) {
            duration--;
        }
    }

    /**
     * Reports whether the bonus has expired.
     *
     * @return true when no duration remains
     */
    public boolean isExpired() {
        return duration <= 0;
    }

    /**
     * Applies the bonus credit value to the supplied student.
     *
     * @param student student receiving the bonus; ignored when null
     */
    @Override
    public void apply(Student student) {
        if (student != null) {
            student.addCredits(this.amount);
        }
    }
}

