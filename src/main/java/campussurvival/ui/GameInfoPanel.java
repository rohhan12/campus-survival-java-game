package campussurvival.ui;

import campussurvival.model.Course;
import campussurvival.model.Game;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.font.TextAttribute;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.SwingConstants;
import javax.swing.plaf.basic.BasicProgressBarUI;

/** Shows credit progress, the three core courses, and the run clock. */
public class GameInfoPanel extends JPanel {
    static final Color RULE = new Color(0x495563);
    static final Color TEXT = new Color(0xF5F2E8);
    static final Color MUTED = new Color(0xBBC4CE);
    private static final Color AMBER = new Color(0x805414);
    private static final Color CAPTION = new Color(0x595366);
    private static final int SIDEBAR_WIDTH = 166;

    private final JLabel credits = CampusStyle.label("0 / " + Game.GRADUATION_CREDITS, 20, Font.BOLD, CampusStyle.INK);
    private final JLabel change = CampusStyle.label("", CampusStyle.GAME_LABEL_SIZE, Font.BOLD, CampusStyle.POSITIVE_TEXT);
    private final JProgressBar progress = new JProgressBar(0, Game.GRADUATION_CREDITS);
    private final JLabel[] codes = new JLabel[3];
    private final JLabel[] statuses = new JLabel[3];
    private final JLabel time = CampusStyle.label("00:00", 20, Font.BOLD, CampusStyle.INK);
    private final JLabel difficulty = CampusStyle.label("", CampusStyle.GAME_LABEL_SIZE, Font.PLAIN, CAPTION);

    public GameInfoPanel() {
        super(new BorderLayout(20, 0));
        setBackground(CampusStyle.PAPER);
        setBorder(CampusStyle.gameBarBorder(true));
        add(creditMeter(), BorderLayout.WEST);

        JPanel courses = new JPanel(new GridLayout(1, codes.length));
        courses.setOpaque(false);
        for (int i = 0; i < codes.length; i++) {
            codes[i] = centeredLabel(CampusStyle.GAME_LABEL_SIZE, Font.BOLD, CampusStyle.INK);
            statuses[i] = centeredLabel(12, Font.PLAIN, CampusStyle.MUTED);
            JPanel course = column(codes[i], statuses[i]);
            if (i > 0) {
                course.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, CampusStyle.RULE));
            }
            courses.add(course);
        }
        JLabel courseHeading = heading("Core courses");
        courseHeading.setHorizontalAlignment(SwingConstants.CENTER);
        JPanel courseStrip = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        courseStrip.setOpaque(false);
        JPanel courseGroup = column(courseHeading, courses);
        courseGroup.setPreferredSize(new Dimension(330, CampusStyle.GAME_BAR_CONTENT_HEIGHT));
        courseStrip.add(courseGroup);
        add(courseStrip, BorderLayout.CENTER);

        time.setHorizontalAlignment(SwingConstants.RIGHT);
        difficulty.setHorizontalAlignment(SwingConstants.RIGHT);
        JLabel clockHeading = heading("Active time");
        clockHeading.setHorizontalAlignment(SwingConstants.RIGHT);
        JPanel clockValues = new JPanel(new BorderLayout(9, 0));
        clockValues.setOpaque(false);
        clockValues.add(difficulty, BorderLayout.CENTER);
        clockValues.add(time, BorderLayout.EAST);
        JPanel clock = column(clockHeading, clockValues);
        clock.setPreferredSize(new Dimension(SIDEBAR_WIDTH, CampusStyle.GAME_BAR_CONTENT_HEIGHT));
        add(clock, BorderLayout.EAST);
    }

    private JPanel creditMeter() {
        JPanel value = new JPanel(new BorderLayout(8, 0));
        value.setOpaque(false);
        value.add(credits, BorderLayout.WEST);
        value.add(change, BorderLayout.CENTER);

        progress.setUI(new BasicProgressBarUI() {
            @Override
            protected int getCellSpacing() { return 0; }
        });
        progress.setBorder(BorderFactory.createEmptyBorder());
        progress.setBorderPainted(false);
        progress.setForeground(CampusStyle.RED);
        progress.setBackground(CampusStyle.RULE);
        progress.setPreferredSize(new Dimension(130, 4));
        progress.getAccessibleContext().setAccessibleName("Graduation credit progress");

        JPanel meter = column(heading("Graduation credits"), value);
        meter.add(progress, BorderLayout.SOUTH);
        meter.setPreferredSize(new Dimension(SIDEBAR_WIDTH, CampusStyle.GAME_BAR_CONTENT_HEIGHT));
        return meter;
    }

    private static JPanel column(JLabel top, Component bottom) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);
        panel.add(top, BorderLayout.NORTH);
        panel.add(bottom, BorderLayout.CENTER);
        return panel;
    }

    private static JLabel heading(String text) {
        JLabel label = CampusStyle.label(text, 12, Font.BOLD, CAPTION);
        label.setFont(label.getFont().deriveFont(Map.of(TextAttribute.TRACKING, 0.045f)));
        return label;
    }

    private static JLabel centeredLabel(int size, int weight, Color color) {
        JLabel label = CampusStyle.label("", size, weight, color);
        label.setHorizontalAlignment(SwingConstants.CENTER);
        return label;
    }

    /** Updates the scoreboard from the current run. */
    public void update(Game game) {
        if (game == null || game.getStudent() == null) {
            return;
        }
        int total = game.getStudent().getCredits();
        int creditChange = game.getRecentEventAmount();
        credits.setText(total + " / " + Game.GRADUATION_CREDITS);
        credits.setForeground(total >= Game.GRADUATION_CREDITS ? CampusStyle.POSITIVE_TEXT : CampusStyle.INK);
        String delta = "";
        if (creditChange != 0) {
            delta = (creditChange > 0 ? "+" : "") + creditChange;
        }
        change.setText(delta);
        change.setForeground(creditChange < 0 ? CampusStyle.NEGATIVE_TEXT : CampusStyle.POSITIVE_TEXT);
        progress.setValue(total);
        progress.setForeground(total >= Game.GRADUATION_CREDITS ? CampusStyle.POSITIVE_TEXT : CampusStyle.RED);
        var courses = game.getCourses();
        for (int i = 0; i < codes.length && i < courses.size(); i++) {
            Course course = courses.get(i);
            CourseState state = CourseState.of(game, course);
            codes[i].setText(course.getCode());
            statuses[i].setText(state.text);
            statuses[i].setForeground(state.color);
        }
        time.setText(game.getFormattedElapsedTime());
        difficulty.setText(game.getDifficulty().getDisplayName());
    }

    enum CourseState {
        PASSED("Passed", CampusStyle.POSITIVE_TEXT),
        LOCKED("Locked", CampusStyle.MUTED),
        READY("Ready", AMBER),
        RETRY("Retry", CampusStyle.NEGATIVE_TEXT);

        final String text;
        final Color color;

        CourseState(String text, Color color) {
            this.text = text;
            this.color = color;
        }

        static CourseState of(Game game, Course course) {
            if (course.isPassed()) {
                return PASSED;
            }
            if (game.isPrerequisiteLocked(course)) {
                return LOCKED;
            }
            return course.getAttempts() == 0 ? READY : RETRY;
        }
    }
}
