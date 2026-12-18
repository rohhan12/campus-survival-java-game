package campussurvival.model;

import java.util.List;

public final class CourseCatalog {

        /** MACM 101 is assumed completed */
        public static final List<String> COMPLETED_AT_START = List.of("MACM 101");

        private CourseCatalog() {
        }

        /**
         * Creates fresh course results at the first three supplied cells.
         * 
         * @param positions map reward positions, including three distinct station cells
         * @return the three course definitions with unattempted results
         */

        public static List<Course> create(List<Position> positions) {
                boolean valid = positions != null && positions.size() >= 3;
                if (valid) {
                        for (int i = 0; i < 3; i++) {
                                Position cell = positions.get(i);
                                if (cell == null || positions.indexOf(cell) != i) {
                                        valid = false;
                                }
                        }
                }
                if (!valid) {
                        throw new IllegalArgumentException("Three distinct, non-null course positions are required.");
                }
                return List.of(
                                new Course("CMPT 120", "Introduction to Computing Science and Programming I", 3,
                                                positions.get(0),
                                                List.of(), intro()),
                                new Course("CMPT 125", "Introduction to Computing Science and Programming II", 3,
                                                positions.get(1),
                                                List.of("CMPT 120"), programming()),
                                new Course("CMPT 225", "Data Structures and Programming", 3, positions.get(2),
                                                List.of("CMPT 125", "MACM 101"), structures()));
        }

        /**
         * Creates a question with four answer options.
         *
         * @param text        the question text
         * @param answer      the index of the correct answer (0 to 3)
         * @param explanation the explanation for the correct answer
         * @param a           the first answer option
         * @param b           the second answer option
         * @param c           the third answer option
         * @param d           the fourth answer option
         * @return a new Question object
         */
        private static Question question(String text, int answer, String explanation,
                        String a, String b, String c, String d) {
                return new Question(text, List.of(a, b, c, d), answer, explanation);
        }

        /**
         * Creates the three questions for the CMPT 120 course.
         * 
         * @return a list of three questions
         */
        private static List<Question> intro() {
                return List.of(
                                question("What does a variable store?", 1,
                                                "A variable stores a value that the program can read or change.",
                                                "Only a program's name", "A value used by a program", "A keyboard key",
                                                "Only comments"),
                                question("Which construct repeats a block of instructions?", 2,
                                                "A loop repeats instructions, usually while a condition holds or for a set count.",
                                                "A comment", "A variable name", "A loop", "A file extension"),
                                question("An if statement runs its block when its condition is...", 0,
                                                "An if statement executes its block when its Boolean condition is true.",
                                                "True", "A comment", "Always false", "A file name"));
        }

        /**
         * Creates the three questions for the programming section.
         *
         * @return a list of three questions
         */
        private static List<Question> programming() {
                return List.of(
                                question("What is an object in object-oriented programming?", 2,
                                                "An object is an instance of a class, with the state and behaviour its class defines.",
                                                "A loop keyword", "Only a source file", "An instance of a class",
                                                "A compiler error"),
                                question("Why keep a field private and provide access methods?", 0,
                                                "Encapsulation lets the class control access to its internal data and enforce rules.",
                                                "To control access to the object's data", "To stop the class compiling",
                                                "To expose the field everywhere", "To remove the need for methods"),
                                question("For a Java array of length 5, which index is outside the array?", 3,
                                                "Java array indices start at zero, so a length-five array has indices 0 through 4.",
                                                "0", "2", "4", "5"));
        }

        /**
         * Creates the three questions for the structures section.
         *
         * @return a list of three questions
         */
        private static List<Question> structures() {
                return List.of(
                                question("Which structure follows last-in, first-out order?", 1,
                                                "A stack removes the most recently added item first, like the top plate in a pile.",
                                                "Queue", "Stack", "Sorted array", "Set"),
                                question("Which structure follows first-in, first-out order?", 3,
                                                "A queue removes items in the same order they were added.",
                                                "Stack", "Unordered set", "Tree", "Queue"),
                                question("Which search repeatedly halves a sorted search range?", 0,
                                                "Binary search compares the middle item and discards the half that cannot contain the target.",
                                                "Binary search", "Linear search", "Random guessing",
                                                "Breadth-first search"));
        }
}
