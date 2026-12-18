package campussurvival.model;

/**
 * Enumerates the temporary bonus opportunities that can appear on the map.
 * Each bonus type has a display name, map symbol, and credit value.
 */
public enum BonusType {

    /** Internship bonus worth six credits. */
    INTERNSHIP("Internship", "I", 6),

    /** Scholarship bonus worth six credits. */
    SCHOLARSHIP("Scholarship", "$", 6),

    /** Research bonus worth six credits. */
    RESEARCH("Research", "R", 6);

    private final String displayName;
    private final String symbol;
    private final int creditBonus;

    /**
     * Creates a bonus type.
     *
     * @param displayName player-facing name
     * @param symbol symbol displayed on the game board
     * @param creditBonus credits awarded when collected
     */
    BonusType(String displayName, String symbol, int creditBonus) {
        this.displayName = displayName;
        this.symbol = symbol;
        this.creditBonus = creditBonus;
    }

    /**
     * Returns the player-facing bonus name.
     *
     * @return display name
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * Returns the map symbol used for this bonus.
     *
     * @return display symbol
     */
    public String getSymbol() {
        return symbol;
    }

    /**
     * Returns the number of credits awarded by this bonus.
     *
     * @return credit bonus
     */
    public int getCreditBonus() {
        return creditBonus;
    }
}

