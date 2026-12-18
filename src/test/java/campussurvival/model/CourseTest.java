package campussurvival.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Unit tests for course progress, question definitions and the course catalogue. */
class CourseTest {
    private static final List<String> OPTIONS = List.of("A", "B", "C", "D");

    private Question question() {
        return new Question("Choose B", OPTIONS, 1, "B is the correct answer.");
    }

    private Course course() {
        return new Course("CMPT 125", "Programming II", 3, new Position(2, 3),
                List.of("CMPT 120"), List.of(question()));
    }

    @Test
    void startsWithoutAttemptsOrCredits() {
        Course course = course();
        assertAll(
                () -> assertEquals("CMPT 125", course.getCode()),
                () -> assertEquals("Programming II", course.getTitle()),
                () -> assertEquals(3, course.getCredits()),
                () -> assertEquals(new Position(2, 3), course.getPosition()),
                () -> assertEquals(List.of("CMPT 120"), course.getPrerequisites()),
                () -> assertEquals(1, course.getQuestions().size()),
                () -> assertEquals(0, course.getAttempts()),
                () -> assertFalse(course.isPassed()),
                () -> assertEquals("Not attempted", course.getStatus()),
                () -> assertFalse(course.awardCredits()));
    }

    @Test
    void failureCanBeFollowedByAPass() {
        Course course = course();
        course.recordResult(false);
        assertEquals(1, course.getAttempts());
        assertFalse(course.isPassed());
        assertEquals("Failed", course.getStatus());
        assertFalse(course.awardCredits());

        course.recordResult(true);
        assertEquals(2, course.getAttempts());
        assertTrue(course.isPassed());
        assertEquals("Passed", course.getStatus());
        assertTrue(course.awardCredits());
        assertFalse(course.awardCredits());
    }

    @Test
    void laterFailureKeepsAnEarnedPass() {
        Course course = course();
        course.recordResult(true);
        assertTrue(course.awardCredits());
        course.recordResult(false);
        assertTrue(course.isPassed());
        assertEquals("Passed", course.getStatus());
        assertEquals(2, course.getAttempts());
        assertFalse(course.awardCredits());
    }

    @Test
    void protectsPositionAndDefinitionLists() {
        Position position = new Position(2, 3);
        List<String> prerequisites = new ArrayList<>(List.of("CMPT 120"));
        List<Question> questions = new ArrayList<>(List.of(question()));
        Course course = new Course("CMPT 125", "Programming II", 3,
                position, prerequisites, questions);
        position.setRow(99);
        prerequisites.clear();
        questions.clear();
        course.getPosition().setCol(99);

        assertEquals(new Position(2, 3), course.getPosition());
        assertEquals(List.of("CMPT 120"), course.getPrerequisites());
        assertEquals(1, course.getQuestions().size());
        assertThrows(UnsupportedOperationException.class,
                () -> course.getPrerequisites().add("MACM 101"));
        assertThrows(UnsupportedOperationException.class,
                () -> course.getQuestions().clear());
    }

    @Test
    void rejectsMissingCourseText() {
        for (String invalid : Arrays.asList(null, "", "  ")) {
            assertThrows(IllegalArgumentException.class, () -> new Course(invalid,
                    "Title", 3, new Position(1, 1), List.of(), List.of(question())));
            assertThrows(IllegalArgumentException.class, () -> new Course("CODE",
                    invalid, 3, new Position(1, 1), List.of(), List.of(question())));
        }
    }

    @Test
    void rejectsInvalidCreditOrPositionDefinitions() {
        for (int credits : new int[] {0, -1}) {
            assertThrows(IllegalArgumentException.class, () -> new Course("CODE",
                    "Title", credits, new Position(1, 1), List.of(), List.of(question())));
        }
        for (Position position : Arrays.asList(null, new Position(-1, 1), new Position(1, -1))) {
            assertThrows(IllegalArgumentException.class, () -> new Course("CODE",
                    "Title", 3, position, List.of(), List.of(question())));
        }
    }

    @Test
    void rejectsInvalidPrerequisites() {
        List<List<String>> invalidLists = Arrays.asList(null, Arrays.asList((String) null),
                List.of(" "), List.of("CODE"), List.of("OTHER", "OTHER"));
        for (List<String> prerequisites : invalidLists) {
            assertThrows(IllegalArgumentException.class, () -> new Course("CODE",
                    "Title", 3, new Position(1, 1), prerequisites, List.of(question())));
        }
    }

    @Test
    void rejectsMissingQuestionBanks() {
        List<List<Question>> invalidBanks = Arrays.asList(null, List.of(), Arrays.asList((Question) null));
        for (List<Question> questions : invalidBanks) {
            assertThrows(IllegalArgumentException.class, () -> new Course("CODE",
                    "Title", 3, new Position(1, 1), List.of(), questions));
        }
    }

    @Test
    void questionRecognizesOnlyItsCorrectChoice() {
        Question question = question();
        assertEquals("Choose B", question.getText());
        assertEquals(OPTIONS, question.getOptions());
        assertEquals(1, question.getAnswerIndex());
        assertEquals("B is the correct answer.", question.getExplanation());
        for (int answer = -1; answer <= 4; answer++) {
            assertEquals(answer == 1, question.isCorrect(answer));
        }
    }

    @Test
    void questionCopiesItsOptions() {
        List<String> choices = new ArrayList<>(OPTIONS);
        Question question = new Question("Choose B", choices, 1, "Explanation");
        choices.set(1, "Changed");
        assertEquals("B", question.getOptions().get(1));
        assertThrows(UnsupportedOperationException.class,
                () -> question.getOptions().set(1, "Changed"));
    }

    @Test
    void rejectsMissingQuestionTextAndFeedback() {
        for (String invalid : Arrays.asList(null, "", "  ")) {
            assertThrows(IllegalArgumentException.class,
                    () -> new Question(invalid, OPTIONS, 1, "Explanation"));
            assertThrows(IllegalArgumentException.class,
                    () -> new Question("Question", OPTIONS, 1, invalid));
        }
    }

    @Test
    void rejectsIncompleteOrRepeatedChoices() {
        List<List<String>> invalidOptions = Arrays.asList(null, List.of("A", "B", "C"),
                List.of("A", "B", "C", "D", "E"), List.of("A", "B", "B", "D"),
                List.of("A", "B", " ", "D"), Arrays.asList("A", "B", null, "D"));
        for (List<String> options : invalidOptions) {
            assertThrows(IllegalArgumentException.class,
                    () -> new Question("Question", options, 1, "Explanation"));
        }
    }

    @Test
    void rejectsAnswerIndicesOutsideTheChoices() {
        assertThrows(IllegalArgumentException.class,
                () -> new Question("Question", OPTIONS, -1, "Explanation"));
        assertThrows(IllegalArgumentException.class,
                () -> new Question("Question", OPTIONS, 4, "Explanation"));
    }

    @Test
    void catalogueCreatesTheThreeCourseChain() {
        List<Position> cells = List.of(new Position(1, 1), new Position(1, 2), new Position(1, 3));
        List<Course> courses = CourseCatalog.create(cells);
        assertEquals(List.of("CMPT 120", "CMPT 125", "CMPT 225"),
                courses.stream().map(Course::getCode).toList());
        assertEquals(List.of(), courses.get(0).getPrerequisites());
        assertEquals(List.of("CMPT 120"), courses.get(1).getPrerequisites());
        assertEquals(List.of("CMPT 125", "MACM 101"), courses.get(2).getPrerequisites());
        assertEquals(List.of("MACM 101"), CourseCatalog.COMPLETED_AT_START);
        for (int i = 0; i < courses.size(); i++) {
            Course course = courses.get(i);
            assertEquals(cells.get(i), course.getPosition());
            assertEquals(3, course.getCredits());
            assertEquals(3, course.getQuestions().size());
            assertFalse(course.isPassed());
        }
        courses.get(0).recordResult(true);
        assertFalse(CourseCatalog.create(cells).get(0).isPassed());
    }

    @Test
    void catalogueRejectsInsufficientOrOverlappingPositions() {
        List<List<Position>> invalidCells = Arrays.asList(null, List.of(new Position(1, 1)),
                List.of(new Position(1, 1), new Position(1, 1), new Position(1, 3)),
                Arrays.asList(new Position(1, 1), null, new Position(1, 3)));
        for (List<Position> cells : invalidCells) {
            assertThrows(IllegalArgumentException.class, () -> CourseCatalog.create(cells));
        }
    }
}
