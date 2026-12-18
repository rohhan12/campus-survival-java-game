package campussurvival.ui;

import campussurvival.model.Course;
import campussurvival.model.Game;
import campussurvival.model.PenaltyType;
import campussurvival.model.Position;
import java.awt.*;
import java.awt.event.ActionListener;
import javax.swing.*;

/** Contextual course and graduation guidance with the session controls. */
public class BottomBarPanel extends JPanel {
    private final JLabel event = CampusStyle.label("Collect credits and pass the three core courses.",
            CampusStyle.GAME_LABEL_SIZE, Font.PLAIN, CampusStyle.INK);
    private final JButton pause;

    /** Creates the bar with a menu action. */
    public BottomBarPanel(ActionListener quitListener) {
        this(quitListener, null, null);
    }

    /** Creates the objective message and course, pause and menu actions. */
    public BottomBarPanel(ActionListener quitListener, ActionListener coursesListener,
            ActionListener pauseListener) {
        setLayout(new BorderLayout(12, 0));
        setBackground(CampusStyle.PAPER);
        setBorder(CampusStyle.gameBarBorder(false));
        add(event, BorderLayout.CENTER);
        JPanel actions = new JPanel();
        actions.setLayout(new BoxLayout(actions, BoxLayout.X_AXIS));
        actions.setOpaque(false);
        JButton courses = button("Courses (C)", "Courses (C)", coursesListener, true);
        pause = button("Pause (P)", "Resume (P)", pauseListener, false);
        JButton menu = button("Menu", "Menu", quitListener, false);
        actions.add(courses);
        actions.add(Box.createHorizontalStrut(7));
        actions.add(pause);
        actions.add(Box.createHorizontalStrut(7));
        actions.add(menu);
        actions.setPreferredSize(new Dimension(actions.getPreferredSize().width, CampusStyle.GAME_BAR_CONTENT_HEIGHT));
        add(actions, BorderLayout.EAST);
    }

    /** Shows the most relevant station prompt, pickup feedback or graduation objective. */
    public void update(Game game) {
        if (game == null || game.getStudent() == null) return;
        Position student = game.getStudent().getPosition();
        Position exit = game.getGameMap().getExitPosition();
        boolean nearExit = Math.abs(student.getRow() - exit.getRow())
                + Math.abs(student.getCol() - exit.getCol()) <= 2;
        Course course = game.getNearbyCourse();
        String text;
        Color colour = CampusStyle.INK;
        if (nearExit) {
            text = "Graduation Hall - " + game.getGraduationMessage();
        } else if (course != null) {
            String reason = game.getCourseLockReason(course);
            String action = "Step onto the station, then press E.";
            if (game.getCourseAt(student) == course) {
                action = "Press E to answer one question.";
            }
            String building = game.getGameMap().getBuildingName(course.getCode());
            text = course.getCode() + " (" + building + ") - " + (reason.isEmpty() ? action : reason);
        } else if (!game.getRecentEvent().isEmpty()) {
            text = game.getRecentEvent();
            colour = game.isRecentEventGood() ? CampusStyle.POSITIVE_TEXT : CampusStyle.NEGATIVE_TEXT;
        } else {
            text = game.getGraduationMessage();
        }
        event.setText(text);
        event.setForeground(colour);
        event.setToolTipText(text + " | C: +3/+4 credits. F: " + PenaltyType.FAILED_EXAM.getDeduction()
                + ". D: " + PenaltyType.MISSED_DEADLINE.getDeduction()
                + ". Bonus items: +6, disappear after 4 seconds. V: close view / full campus.");
    }

    /** Keeps the visible pause action synchronized with the controller. */
    public void setPaused(boolean paused) {
        pause.setText(paused ? "Resume (P)" : "Pause (P)");
    }

    private JButton button(String text, String longestLabel, ActionListener listener, boolean primary) {
        JButton button = CampusStyle.button(text, primary, listener);
        int width = Math.max(80, CampusStyle.buttonWidth(button, longestLabel));
        button.setPreferredSize(new Dimension(width, CampusStyle.GAME_BUTTON_HEIGHT));
        button.setMaximumSize(button.getPreferredSize());
        button.setFocusable(false);
        button.setEnabled(listener != null);
        return button;
    }
}
