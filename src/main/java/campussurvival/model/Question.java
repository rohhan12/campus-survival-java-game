package campussurvival.model;

import java.util.List;

/**
 * One multiple-choice question with feedback shown after an answer.
 */
public class Question {
    private final String text;
    private final List<String> options;
    private final int answerIndex;
    private final String explanation;

    /**
     * Creates a question with exactly four distinct choices.
     *
     * @param text        question prompt
     * @param options     four displayed answer choices
     * @param answerIndex zero-based index of the correct choice
     * @param explanation feedback shown after submission
     * @throws IllegalArgumentException if the question is incomplete or invalid
     */
    public Question(String text, List<String> options, int answerIndex, String explanation) {
        if (text == null || text.isBlank() || explanation == null || explanation.isBlank()) {
            throw new IllegalArgumentException("Question text and explanation are required.");
        }
        if (options == null || options.size() != 4
                || options.stream().anyMatch(option -> option == null || option.isBlank())
                || options.stream().distinct().count() != options.size()) {
            throw new IllegalArgumentException("A question needs four distinct, non-empty options.");
        }
        if (answerIndex < 0 || answerIndex >= options.size()) {
            throw new IllegalArgumentException("Correct answer is outside the option list.");
        }
        this.text = text;
        this.options = List.copyOf(options);
        this.answerIndex = answerIndex;
        this.explanation = explanation;
    }

    /**
     * the question prompt shown to the player
     * 
     */
    public String getText() {
        return text;
    }

    /**
     * the immutable answer choices in displayed order
     */
    public List<String> getOptions() {
        return options;
    }

    /**
     * the zero-based correct choice index
     */
    public int getAnswerIndex() {
        return answerIndex;
    }

    /**
     * feedback explaining the answer
     */
    public String getExplanation() {
        return explanation;
    }

    /**
     * Checks the submitted choice without changing the question.
     * 
     * @param answer zero-based choice index
     * @return whether the submitted index is correct
     */
    public boolean isCorrect(int answer) {
        return answer == answerIndex;
    }
}
