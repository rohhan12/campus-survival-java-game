package campussurvival.ui;

import campussurvival.model.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.swing.*;

/** One untimed multiple-choice question shown while the maze is paused. */
public class CourseDialog extends JDialog {
    private static final int COURSE_ICON_HEIGHT = 32;
    private Integer answer;

    /**
     * Creates a modal question with four answer choices.
     *
     * @param owner  game window
     * @param game   current run with an active question
     * @param course course being attempted
     */
    public CourseDialog(JFrame owner, Game game, Course course) {
        super(owner, course.getCode() + " - Course question", true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);

        Question question = game.getActiveQuestion();
        if (question == null) {
            throw new IllegalStateException("No course question is active.");
        }

        JPanel content = new JPanel(new BorderLayout(0, 16));
        content.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        content.setBackground(CampusBackdrop.PAPER);

        // Course heading.
        JPanel heading = new JPanel();
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        heading.setOpaque(false);

        JLabel title = label(course.getCode() + "  |  " + course.getCredits() + " credits");
        title.setName("course-title");
        title.setFont(CampusStyle.font(Font.BOLD, 23));
        title.setPreferredSize(new Dimension(570, COURSE_ICON_HEIGHT));
        title.setMinimumSize(new Dimension(0, COURSE_ICON_HEIGHT));
        title.setMaximumSize(new Dimension(Integer.MAX_VALUE, COURSE_ICON_HEIGHT));
        CampusBuilding campusBuilding = CampusBuilding.forCourse(course.getCode());
        if (campusBuilding != null) {
            var sprite = CampusScenePainter.buildingImage(campusBuilding);
            Image thumbnail = sprite.getScaledInstance(-1, COURSE_ICON_HEIGHT, Image.SCALE_REPLICATE);
            title.setIcon(new ImageIcon(thumbnail, campusBuilding.getDisplayName()));
        }
        title.setIconTextGap(12);
        heading.add(title);
        String building = game.getGameMap().getBuildingName(course.getCode());
        heading.add(Box.createVerticalStrut(6));
        heading.add(label(course.getTitle()));
        if (!building.isEmpty()) {
            heading.add(label(building));
        }
        content.add(heading, BorderLayout.NORTH);

        // Question and passing requirement.
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);

        JLabel goal = label("Correct answer: pass this course and earn " + course.getCredits() + " credits.");
        goal.setName("course-goal");
        goal.setFont(CampusStyle.font(Font.BOLD, 14));
        body.add(goal);
        body.add(Box.createVerticalStrut(12));

        JTextArea prompt = new JTextArea(question.getText());
        prompt.setEditable(false);
        prompt.setFocusable(false);
        prompt.setLineWrap(true);
        prompt.setWrapStyleWord(true);
        prompt.setOpaque(false);
        prompt.setFont(CampusStyle.font(Font.BOLD, 16));
        prompt.setForeground(CampusBackdrop.INK);
        prompt.setAlignmentX(LEFT_ALIGNMENT);
        prompt.setPreferredSize(new Dimension(550, 48));
        prompt.setMinimumSize(new Dimension(0, 48));
        prompt.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        body.add(prompt);

        // Answer choices and Submit button.
        ButtonGroup choices = new ButtonGroup();
        JButton submit = button("Submit answer", true);
        submit.setName("course-submit");
        submit.setEnabled(false);
        submit.setBackground(new Color(231, 222, 201));

        // Shuffle positions while keeping the original indexes for grading.
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < question.getOptions().size(); i++) {
            order.add(i);
        }
        Collections.shuffle(order);

        for (int index : order) {
            JRadioButton option = new JRadioButton(question.getOptions().get(index));
            option.setName("answer-" + index);
            option.setActionCommand(Integer.toString(index));
            option.setOpaque(false);
            option.setFont(CampusStyle.font(Font.BOLD, 15));
            option.setAlignmentX(LEFT_ALIGNMENT);
            option.setMinimumSize(new Dimension(0, 28));
            option.setPreferredSize(new Dimension(550, 28));
            option.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));

            option.addActionListener(e -> {
                submit.setEnabled(true);
                submit.setBackground(CampusBackdrop.RED);
            });

            choices.add(option);
            body.add(option);
        }
        content.add(body, BorderLayout.CENTER);

        // Retry guidance and action buttons.
        JPanel footer = new JPanel(new BorderLayout(0, 10));
        footer.setOpaque(false);
        footer.add(label("If you miss the answer, leave the course tile and return to retry."), BorderLayout.NORTH);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 9, 0));
        actions.setOpaque(false);

        JButton back = button("Back to maze", false);
        back.setName("course-cancel");
        back.addActionListener(e -> dispose());

        submit.addActionListener(e -> {
            if (choices.getSelection() == null) {
                return;
            }

            String selected = choices.getSelection().getActionCommand();
            answer = Integer.parseInt(selected);
            dispose();
        });

        actions.add(back);
        actions.add(submit);
        footer.add(actions, BorderLayout.SOUTH);
        content.add(footer, BorderLayout.SOUTH);
        content.setPreferredSize(new Dimension(620, building.isEmpty() ? 435 : 456));
        setContentPane(content);
        pack();

        Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.min(getWidth(), screen.width), Math.min(getHeight(), screen.height));
        setLocationRelativeTo(owner);

        // Escape cancels the question, just like Back to maze.
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("ESCAPE"), "back");
        getRootPane().getActionMap().put("back", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                dispose();
            }
        });
    }

    /**
     * Returns the selected original option index.
     *
     * @return answer index, or null if the player cancelled
     */
    public Integer getAnswer() {
        return answer;
    }

    private JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setFont(CampusStyle.font(Font.BOLD, 14));
        label.setForeground(CampusBackdrop.INK);
        label.setAlignmentX(LEFT_ALIGNMENT);
        label.setPreferredSize(new Dimension(570, 22));
        label.setMinimumSize(new Dimension(0, 22));
        label.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
        return label;
    }

    private JButton button(String text, boolean primary) {
        JButton button = new JButton(text);
        CampusStyle.useReadableButtonLabel(button);
        button.setOpaque(true);

        if (primary) {
            button.setBackground(CampusBackdrop.RED);
            button.setForeground(Color.WHITE);
        } else {
            button.setBackground(new Color(231, 222, 201));
            button.setForeground(CampusBackdrop.INK);
        }

        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(165, 150, 123)),
                BorderFactory.createEmptyBorder(9, 12, 9, 12)));
        button.setPreferredSize(new Dimension(CampusStyle.buttonWidth(button, text), 38));
        return button;
    }
}
