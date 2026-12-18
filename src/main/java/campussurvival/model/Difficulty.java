package campussurvival.model;

/**
 * Represents the available gameplay difficulty levels.
 * Difficulty controls when professors begin chasing and how frequently
 * they move during the game.
 */
public enum Difficulty {

    /** Easier mode with a longer start delay and less frequent movement. */
    EASY(
            "Easy",
            8,
            3,
            "Professors start later and move less often."
    ),

    /** Standard balanced gameplay difficulty. */
    NORMAL(
            "Normal",
            6,
            2,
            "Balanced professor movement."
    ),

    /** Harder mode with an earlier start and movement every tick. */
    HARD(
            "Hard",
            4,
            1,
            "Professors start earlier and move every tick."
    );

    private final String displayName;
    private final int professorStartDelayTicks;
    private final int professorMoveIntervalTicks;
    private final String description;

    /**
     * Creates a difficulty configuration.
     *
     * @param displayName name displayed in the user interface
     * @param professorStartDelayTicks tick when professors may begin moving
     * @param professorMoveIntervalTicks number of ticks between professor moves
     * @param description short player-facing description of the difficulty
     */
    Difficulty(
            String displayName,
            int professorStartDelayTicks,
            int professorMoveIntervalTicks,
            String description) {

        this.displayName = displayName;
        this.professorStartDelayTicks =
                professorStartDelayTicks;

        this.professorMoveIntervalTicks =
                professorMoveIntervalTicks;

        this.description = description;
    }

    /**
     * Returns the player-facing name of this difficulty.
     *
     * @return display name
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * Returns the number of ticks before professors begin chasing.
     *
     * @return professor starting delay in ticks
     */
    public int getProfessorStartDelayTicks() {
        return professorStartDelayTicks;
    }

    /**
     * Returns the number of ticks between professor movements.
     *
     * @return professor movement interval in ticks
     */
    public int getProfessorMoveIntervalTicks() {
        return professorMoveIntervalTicks;
    }

    /**
     * Returns the player-facing description of this difficulty.
     *
     * @return difficulty description
     */
    public String getDescription() {
        return description;
    }

    /**
     * Determines whether professors should move during a given world tick.
     *
     * @param tickCount current world tick
     * @return true when professors should move during the supplied tick
     */
    public boolean shouldProfessorsMove(int tickCount) {

        if (tickCount < professorStartDelayTicks) {
            return false;
        }

        return (tickCount - professorStartDelayTicks)
                % professorMoveIntervalTicks == 0;
    }

    /**
     * Returns the player-facing difficulty name.
     *
     * @return display name
     */
    @Override
    public String toString() {
        return displayName;
    }
}

