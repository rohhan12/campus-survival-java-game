package campussurvival.model;

import java.util.List;

/** Stores one course and its pass/fail progress. */
public class Course {
    private final String code;
    private final String title;
    private final int credits;
    private final Position position;
    private final List<String> prerequisites;
    private final List<Question> questions;
    private boolean passed;
    private int attempts;
    private boolean creditsAwarded;

    /**
     * Creates a course with no attempts or awarded credits.
     *
     * @param code          unique course code
     * @param title         course title
     * @param credits       credits earned on the first pass
     * @param position      course location on the map
     * @param prerequisites course codes that must be passed first
     * @param questions     questions used for attempts
     */
    public Course(String code, String title, int credits, Position position,
            List<String> prerequisites, List<Question> questions) {
        if (code == null || code.isBlank() || title == null || title.isBlank()) {
            throw new IllegalArgumentException("Course code and title are required.");
        }
        if (credits <= 0 || position == null || position.getRow() < 0 || position.getCol() < 0) {
            throw new IllegalArgumentException("Course needs positive credits and a valid position.");
        }
        if (prerequisites == null) {
            throw new IllegalArgumentException("Prerequisites must be distinct other courses.");
        }
        for (int i = 0; i < prerequisites.size(); i++) {
            String required = prerequisites.get(i);
            if (required == null || required.isBlank() || required.equals(code)) {
                throw new IllegalArgumentException("Prerequisites must be distinct other courses.");
            }
            for (int j = 0; j < i; j++) {
                if (required.equals(prerequisites.get(j))) {
                    throw new IllegalArgumentException("Prerequisites must be distinct other courses.");
                }
            }
        }
        if (questions == null || questions.isEmpty()) {
            throw new IllegalArgumentException("A course needs at least one question.");
        }
        for (Question question : questions) {
            if (question == null) {
                throw new IllegalArgumentException("A course needs at least one question.");
            }
        }

        this.code = code;
        this.title = title;
        this.credits = credits;
        this.position = new Position(position.getRow(), position.getCol());
        this.prerequisites = List.copyOf(prerequisites);
        this.questions = List.copyOf(questions);
    }

    /**
     * @return the unique course code
     */
    public String getCode() {
        return code;
    }

    /**
     * @return the course title
     */
    public String getTitle() {
        return title;
    }

    /**
     * @return the credits earned on the first pass
     */
    public int getCredits() {
        return credits;
    }

    /**
     * @return the course location on the map
     */
    public Position getPosition() {
        return new Position(position.getRow(), position.getCol());
    }

    /**
     * @return the list of prerequisite courses
     */
    public List<String> getPrerequisites() {
        return prerequisites;
    }

    /**
     * @return the list of questions for the course
     */
    public List<Question> getQuestions() {
        return questions;
    }

    /**
     * @return the number of attempts made for the course
     */
    public int getAttempts() {
        return attempts;
    }

    /**
     * @return true if the course has been passed
     */
    public boolean isPassed() {
        return passed;
    }

    /**
     * @return the status of the course
     */
    public String getStatus() {
        if (passed) {
            return "Passed";
        }
        if (attempts == 0) {
            return "Not attempted";
        }
        return "Failed";
    }

    /** Records an attempt without removing a previous pass. */
    void recordResult(boolean correct) {
        attempts++;
        if (correct) {
            passed = true;
        }
    }

    /** Returns true only when course credits can be awarded for the first time. */
    boolean awardCredits() {
        if (!isPassed() || creditsAwarded) {
            return false;
        }
        creditsAwarded = true;
        return true;
    }
}