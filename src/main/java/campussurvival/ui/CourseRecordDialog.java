package campussurvival.ui;

import campussurvival.model.Course;
import campussurvival.model.CourseCatalog;
import campussurvival.model.Game;
import java.awt.BorderLayout;
import campussurvival.ui.GameInfoPanel.CourseState;
import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsConfiguration;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.Toolkit;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

/** Read-only campus course record. The controller pauses the run while it is open. */
final class CourseRecordDialog extends JDialog {
    private static final Color BACKGROUND = CampusStyle.PAPER;
    private static final Color TEXT = CampusStyle.INK;
    private static final Color MUTED = CampusStyle.MUTED;
    private static final Color RULE = CampusStyle.RULE;

    CourseRecordDialog(JFrame owner, Game game) {
        super(owner, "Course Record", true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JButton back = new JButton("Back to campus");
        back.addActionListener(event -> dispose());
        setContentPane(createContent(game, back));
        getRootPane().setDefaultButton(back);
        CampusStyle.bind(getRootPane(), JComponent.WHEN_IN_FOCUSED_WINDOW,
                "ESCAPE", "close-course-record", this::dispose);
        pack();

        GraphicsConfiguration display = owner.getGraphicsConfiguration();
        Rectangle screen = display.getBounds();
        Insets insets = Toolkit.getDefaultToolkit().getScreenInsets(display);
        setSize(Math.min(getWidth(), screen.width - insets.left - insets.right),
                Math.min(getHeight(), screen.height - insets.top - insets.bottom));
        setLocationRelativeTo(owner);
    }

    /** Builds the same Swing content used in the dialog, without requiring a native window. */
    static JPanel createContent(Game game, JButton back) {
        JPanel content = new JPanel(new BorderLayout(0, 14));
        content.setBackground(BACKGROUND);
        content.setBorder(BorderFactory.createEmptyBorder(19, 22, 19, 22));
        int passed = game.getPassedCourseCount();
        content.add(line(
                CampusStyle.label("Core courses", 20, Font.BOLD, TEXT),
                CampusStyle.label(passed + " of " + game.getCourses().size() + " passed", 13, Font.BOLD, MUTED)),
                BorderLayout.NORTH);

        JPanel list = new JPanel();
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        list.setBackground(BACKGROUND);
        for (Course course : game.getCourses()) {
            list.add(courseRow(game, course));
        }
        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, RULE));
        scroll.getViewport().setBackground(BACKGROUND);
        scroll.getVerticalScrollBar().setUnitIncrement(20);
        content.add(scroll, BorderLayout.CENTER);

        JPanel progress = new JPanel(new BorderLayout(0, 3));
        progress.setOpaque(false);
        progress.add(CampusStyle.label(game.getGraduationMessage(), 13, Font.BOLD, TEXT), BorderLayout.NORTH);
        progress.add(CampusStyle.label("Completed before this run: " + String.join(", ", CourseCatalog.COMPLETED_AT_START),
                12, Font.PLAIN, MUTED), BorderLayout.SOUTH);
        CampusStyle.styleButton(back, true, CampusStyle.GAME_BUTTON_HEIGHT);
        content.add(line(progress, back), BorderLayout.SOUTH);
        return content;
    }

    private static JPanel courseRow(Game game, Course course) {
        String reason = game.getCourseLockReason(course);
        CourseState state = CourseState.of(game, course);

        JPanel row = new JPanel(new BorderLayout(0, 4));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, RULE),
                BorderFactory.createEmptyBorder(12, 0, 12, 0)));
        String building = game.getGameMap() == null ? "" : game.getGameMap().getBuildingName(course.getCode());
        String place = building.isEmpty() ? course.getCode() : course.getCode() + "  \u00b7  " + building;
        JPanel heading = line(CampusStyle.label(place, 15, Font.BOLD, TEXT),
                CampusStyle.label(state.text, 13, Font.BOLD, state.color));
        row.add(heading, BorderLayout.NORTH);

        String prerequisites = course.getPrerequisites().isEmpty() ? "None" : String.join(", ", course.getPrerequisites());
        JPanel detail = new JPanel(new BorderLayout(0, 4));
        detail.setOpaque(false);
        detail.add(CampusStyle.label(course.getTitle(), 13, Font.PLAIN, TEXT), BorderLayout.NORTH);
        int attempts = course.getAttempts();
        detail.add(line(
                CampusStyle.label("Prerequisites: " + prerequisites, 12, Font.PLAIN, MUTED),
                CampusStyle.label(course.getCredits() + " credits  |  " + attempts
                        + (attempts == 1 ? " attempt" : " attempts"), 12, Font.PLAIN, MUTED)), BorderLayout.CENTER);
        if (state == CourseState.RETRY && !reason.isEmpty()) {
            detail.add(CampusStyle.label(reason, 12, Font.PLAIN, state.color), BorderLayout.SOUTH);
        }
        row.add(detail, BorderLayout.CENTER);
        return row;
    }

    private static JPanel line(JComponent left, JComponent right) {
        JPanel line = new JPanel(new BorderLayout(24, 0));
        line.setOpaque(false);
        line.add(left, BorderLayout.CENTER);
        line.add(right, BorderLayout.EAST);
        return line;
    }
}
