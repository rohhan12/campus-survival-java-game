package campussurvival.model;

/**
 * Represents the player-controlled university student.
 * The student tracks a board position, accumulated credits, and academic year.
 */
public class Student extends Character {
    private int credits;
    private int year;

    /**
     * Creates a student at the supplied starting position with zero credits
     * and an initial year value of one.
     *
     * @param startPosition initial board position
     */
    public Student(Position startPosition) {
        super(startPosition);
        this.credits = 0;
        this.year = 1;
    }

    /**
     * Returns the student's current credit total.
     *
     * @return current credits
     */
    public int getCredits() {
        return credits;
    }

    /**
     * Sets the student's credit total.
     *
     * @param credits new credit total
     */
    public void setCredits(int credits) {
        this.credits = credits;
    }

    /**
     * Returns the student's current academic year value.
     *
     * @return academic year
     */
    public int getYear() {
        return year;
    }

    /**
     * Sets the student's academic year value.
     *
     * @param year new academic year
     */
    public void setYear(int year) {
        this.year = year;
    }

    /**
     * Adjusts the student's credits by the supplied amount.
     * Positive values add credits and negative values deduct credits.
     *
     * @param amount credit adjustment
     */
    public void addCredits(int amount) {
        this.credits += amount;
    }
}

