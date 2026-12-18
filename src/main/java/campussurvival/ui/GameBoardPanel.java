package campussurvival.ui;

import campussurvival.model.BonusReward;
import campussurvival.model.CampusBuilding;
import campussurvival.model.Course;
import campussurvival.model.Direction;
import campussurvival.model.Game;
import campussurvival.model.GameMap;
import campussurvival.model.GameStatus;
import campussurvival.model.Penalty;
import campussurvival.model.PenaltyType;
import campussurvival.model.Position;
import campussurvival.model.Professor;
import campussurvival.model.Reward;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.KeyStroke;
import java.awt.event.HierarchyEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.swing.JPanel;
import javax.swing.Timer;

/** Paints the outdoor campus, animated characters and immediate gameplay feedback. */
public class GameBoardPanel extends JPanel {
    static final int CELL = CampusScenePainter.CELL;
    static final int MARGIN = 12;
    /** Room above the grid for the landmark building and the tops of the first row of trees. */
    static final int MARGIN_TOP = CampusScenePainter.OVERHANG;
    private static final int GUIDE_WIDTH = 244;
    private static final int GUIDE_HEIGHT = 360;
    private static final int GUIDE_GAP = 28;
    private static final int OVERVIEW_PADDING = 16;
    private static final Color INK = new Color(34, 36, 66);
    private static final Color PAPER = new Color(255, 246, 220);
    private static final Color GREEN = new Color(24, 160, 96);
    private static final Color RED = new Color(226, 48, 66);
    private final Game game;
    private final CampusSprites sprites = new CampusSprites();
    private final CampusAtlas atlas = CampusAtlas.shared();
    private final Timer animation;
    private final Map<campussurvival.model.Character, Walker> walkers = new IdentityHashMap<>();
    private final List<CreditFloat> creditFloats = new ArrayList<>();
    private GameMap map;
    private BufferedImage scene;
    private int lastCredits;
    private long lastFrame;
    private double animationMillis;
    private boolean fullMap = true;
    private boolean viewKeyDown;
    private BufferedImage miniTerrain;

    private final JPanel pauseCard;
    private final JLabel pauseSummary = CampusStyle.label(" ", 14, Font.BOLD, GameInfoPanel.MUTED);
    private final JLabel pauseLocation = CampusStyle.label(" ", 13, Font.PLAIN, GameInfoPanel.MUTED);
    private final JButton resumeButton = CampusStyle.button("Resume (P)", true, null);
    private final JButton recordButton = CampusStyle.button("Course Record (C)", false, null);
    private final JButton menuButton = CampusStyle.button("Main Menu", false, null);
    private boolean paused;
    private boolean suspended;

    /** Creates the campus view without starting a second gameplay clock. */
    public GameBoardPanel(Game game) {
        this.game = game;
        setBackground(new Color(0x202630));
        setFocusable(true);
        setLayout(new GridBagLayout());
        pauseCard = buildPauseCard();
        pauseCard.setVisible(false);
        add(pauseCard);
        animation = new Timer(16, event -> animate());
        addHierarchyListener(event -> {
            if ((event.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0) {
                refreshAnimation();
            }
        });
        getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke("V"), "view-map");
        getActionMap().put("view-map", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent event) {
                if (!viewKeyDown) { viewKeyDown = true; setFullMap(!fullMap); }
            }
        });
        getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke("released V"), "view-map-release");
        getActionMap().put("view-map-release", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent event) { viewKeyDown = false; }
        });
        addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusLost(java.awt.event.FocusEvent event) { viewKeyDown = false; }
        });
        modelUpdated();
    }

    @Override
    public Dimension getPreferredSize() {
        return campusSize();
    }

    private Dimension campusSize() {
        int cols = map == null ? 29 : map.getCols();
        int rows = map == null ? 19 : map.getRows();
        return new Dimension(cols * CELL + MARGIN * 2,
                MARGIN_TOP + rows * CELL + CampusScenePainter.BOTTOM_BLEED + MARGIN);
    }

    /** Captures every model step, including several quick taps between painted frames. */
    public void modelUpdated() {
        if (game == null || game.getGameMap() == null || game.getStudent() == null) {
            refreshAnimation();
            repaint();
            return;
        }
        boolean newMap = map != game.getGameMap();
        if (newMap) {
            map = game.getGameMap();
            walkers.clear();
            creditFloats.clear();
            scene = null;
            animationMillis = 0;
            lastCredits = game.getStudent().getCredits();
            revalidate();
        }
        remember(game.getStudent(), false);
        for (Professor professor : game.getProfessors()) remember(professor, true);
        walkers.keySet().removeIf(person -> person != game.getStudent() && !game.getProfessors().contains(person));
        if (!newMap) {
            int credits = game.getStudent().getCredits();
            int change = credits - lastCredits;
            if (change != 0) {
                Position pickup = game.getStudent().getPosition();
                creditFloats.add(new CreditFloat(pickup.getRow(), pickup.getCol(), change, animationMillis));
                if (creditFloats.size() > 5) creditFloats.remove(0);
            }
            lastCredits = credits;
        }
        if (game.getStatus() == GameStatus.WIN || game.getStatus() == GameStatus.LOSE) {
            for (var person : walkers.entrySet()) person.getValue().snap(person.getKey().getPosition());
        }
        refreshAnimation();
        repaint();
    }

    private void remember(campussurvival.model.Character person, boolean enemy) {
        if (person.getPosition() == null) return;
        Walker actor = walkers.get(person);
        if (actor == null) walkers.put(person, new Walker(person.getPosition(), enemy));
        else actor.observe(person.getPosition());
    }

    /** Freezes the campus animation for the manual pause overlay. */
    public void setPaused(boolean paused) {
        this.paused = paused;
        pauseCard.setVisible(paused);
        if (paused && game != null && game.getStudent() != null) {
            Course course = objectiveCourse();
            pauseSummary.setText(pausedObjective(course));
            pauseLocation.setText(course == null ? "" : where(course));
            pauseLocation.setVisible(course != null);
        }
        revalidate();
        refreshAnimation();
        repaint();
    }

    private String pausedObjective(Course course) {
        if (course != null) {
            return switch (objectiveLabel(course)) {
                case "START HERE" -> "Start with " + course.getCode();
                case "RETRY" -> "Retry " + course.getCode();
                default -> "Next course: " + course.getCode();
            };
        }
        if (game.canGraduate()) {
            return "Head to Graduation Hall";
        }
        return "Credits still needed: " + (Game.GRADUATION_CREDITS - game.getStudent().getCredits());
    }

    private String where(Course course) {
        return map.getBuildingName(course.getCode());
    }

    /** Freezes visual time while a course, feedback or record dialog is open. */
    public void setSuspended(boolean suspended) {
        this.suspended = suspended;
        refreshAnimation();
        repaint();
    }

    private void refreshAnimation() {
        boolean running = isShowing() && game != null && game.getStatus() == GameStatus.PLAYING
                && !paused && !suspended;
        if (running && !animation.isRunning()) {
            lastFrame = System.nanoTime();
            animation.start();
        } else if (!running) {
            animation.stop();
            lastFrame = 0;
        }
    }

    private void animate() {
        if (!isShowing() || game.getStatus() != GameStatus.PLAYING || paused || suspended) {
            refreshAnimation();
            return;
        }
        long now = System.nanoTime();
        double elapsed = Math.min(80, (now - lastFrame) / 1_000_000.0);
        lastFrame = now;
        animationMillis += elapsed;
        for (Walker actor : walkers.values()) actor.advance(elapsed);
        creditFloats.removeIf(feedback -> animationMillis - feedback.began > 1100);
        repaint();
    }

    @Override
    public void removeNotify() {
        animation.stop();
        lastFrame = 0;
        super.removeNotify();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        if (map == null || game.getStudent() == null) return;
        OverviewLayout overview = fullMap ? overviewLayout() : null;
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            if (overview != null) {
                Rectangle frame = fullViewBounds();
                g.translate(overview.left(), overview.top());
                g.scale(overview.scale(), overview.scale());
                g.translate(-frame.x, -frame.y);
            } else {
                Rectangle camera = cameraBounds();
                double scale = closeViewScale();
                g.scale(scale, scale);
                g.translate(-camera.x, -camera.y);
            }
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            paintScene(g);
            drawExit(g);
            drawCourses(g);
            drawItems(g);
            drawPeople(g);
            drawCourseObjective(g);
            drawCreditFeedback(g);
            drawInteraction(g);

        } finally {
            g.dispose();
        }
        Graphics2D overlay = (Graphics2D) graphics.create();
        try {
            if (overview == null) {
                drawOverview(overlay);
            } else if (overview.hasGuide()) {
                drawFieldGuide(overlay, overview.guideLeft());
            } else if (overview.top() >= 23) {
                pill(overlay, "V: zoom in", getWidth() / 2, getHeight() - 9, INK, 12);
            }
            if (paused) drawPause(overlay);
        } finally { overlay.dispose(); }
    }

    private void drawFieldGuide(Graphics2D g, int left) {
        int top = (getHeight() - GUIDE_HEIGHT) / 2;
        int textX = left + 16;
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(GameInfoPanel.RULE);
        g.drawLine(left, top, left, top + GUIDE_HEIGHT);
        g.setColor(GameInfoPanel.TEXT);
        g.setFont(CampusStyle.font(Font.BOLD, 16));
        g.drawString("Campus guide", textX, top + 17);

        g.setFont(CampusStyle.font(Font.PLAIN, 14));
        g.drawString("Earn " + Game.GRADUATION_CREDITS + " credits and pass", textX, top + 44);
        g.drawString("all 3 core courses.", textX, top + 63);
        g.drawString("Enter Graduation Hall to finish.", textX, top + 82);

        g.setFont(CampusStyle.font(Font.BOLD, 14));
        g.setColor(GameInfoPanel.MUTED);
        guideKey(g, "Arrows / WASD", "Move", textX, top + 112);
        guideKey(g, "E", "Attempt a course", textX, top + 132);
        guideKey(g, "C", "Course record", textX, top + 152);
        guideKey(g, "P", "Pause", textX, top + 172);
        guideKey(g, "V", "Zoom in", textX, top + 192);
        g.setColor(GameInfoPanel.RULE);
        g.drawLine(textX, top + 208, left + GUIDE_WIDTH, top + 208);

        guideItem(g, atlas.get("token_credit"), "Credit pickup", textX, top + 218);
        guideItem(g, atlas.get("token_exam"), "Failed exam  " + PenaltyType.FAILED_EXAM.getDeduction(), textX, top + 253);
        guideItem(g, atlas.get("token_deadline"), "Missed deadline  " + PenaltyType.MISSED_DEADLINE.getDeduction(), textX, top + 288);
        BufferedImage exitIcon = CampusAtlas.landmarks().get("hall_door_locked");
        guideItem(g, exitIcon, "Graduation exit", textX, top + 323);
    }

    private void guideKey(Graphics2D g, String key, String action, int x, int y) {
        g.drawString(key, x, y);
        g.drawString(action, x + 112, y);
    }

    private void guideItem(Graphics2D g, BufferedImage sprite, String label, int x, int y) {
        g.drawImage(sprite, x - 5, y, null);
        g.setColor(GameInfoPanel.TEXT);
        g.drawString(label, x + 33, y + 20);
    }

    /** Switches between the close play camera and a view of the complete campus. */
    public void setFullMap(boolean fullMap) { this.fullMap = fullMap; repaint(); }
    public boolean isFullMap() { return fullMap; }

    /** Fits the complete campus at its natural aspect ratio. */
    double fullViewScale() {
        Rectangle frame = fullViewBounds();
        return Math.min(getWidth() / (double) frame.width, getHeight() / (double) frame.height);
    }

    OverviewLayout overviewLayout() {
        Rectangle frame = fullViewBounds();
        double scale = fullViewScale();
        int guideSpace = GUIDE_GAP + GUIDE_WIDTH;
        boolean showGuide = getHeight() >= GUIDE_HEIGHT + 2 * OVERVIEW_PADDING
                && getWidth() - frame.width * scale >= guideSpace + 2 * OVERVIEW_PADDING;
        if (showGuide) {
            scale = Math.min(scale, (getHeight() - 2.0 * OVERVIEW_PADDING) / frame.height);
        }
        double mapWidth = frame.width * scale;
        double left = (getWidth() - mapWidth - (showGuide ? guideSpace : 0)) / 2;
        double top = (getHeight() - frame.height * scale) / 2;
        int guideLeft = showGuide ? (int) Math.round(left + mapWidth + GUIDE_GAP) : -1;
        return new OverviewLayout(scale, left, top, guideLeft);
    }

    record OverviewLayout(double scale, double left, double top, int guideLeft) {
        boolean hasGuide() {
            return guideLeft >= 0;
        }
    }

    /** The artwork bounds, including the overhanging tree sprites. */
    Rectangle fullViewBounds() {
        Dimension size = campusSize();
        int side = MARGIN - CampusScenePainter.SIDE;
        int top = MARGIN_TOP - CampusDecorator.TREE_OVERHANG;
        return new Rectangle(side, top, size.width - side * 2, size.height - top - MARGIN);
    }

    private double closeViewScale() {
        return 2 * Math.max(1, fullViewScale());
    }

    /** Camera follows the animated position and stops at the campus boundary. */
    Rectangle cameraBounds() {
        Dimension size = campusSize();
        double scale = closeViewScale();
        int width = Math.min(size.width, (int) Math.ceil(getWidth() / scale));
        int height = Math.min(size.height, (int) Math.ceil(getHeight() / scale));
        Walker player = game == null ? null : walkers.get(game.getStudent());
        int cx = player == null ? 0 : actorCenterX(player);
        int cy = player == null ? 0 : y(player.row) + CELL / 2;
        return new Rectangle(Math.max(0, Math.min(size.width - width, cx - width / 2)),
                Math.max(0, Math.min(size.height - height, cy - height / 2)), width, height);
    }

    private void drawOverview(Graphics2D g) {
        if (map == null || game.getStudent() == null) return;
        int step = getWidth() < 700 ? 4 : 6;
        int width = map.getCols() * step;
        int height = map.getRows() * step;
        int left = getWidth() - width - 20, top = 36;
        g.setFont(CampusStyle.font(Font.BOLD, 12));
        String legend = "Blue: you   Red: professors";
        boolean splitLegend = g.getFontMetrics().stringWidth(legend) > width;
        g.setColor(INK);
        g.fillRect(left - 7, top - 25, width + 14, height + (splitLegend ? 76 : 62));
        g.setColor(PAPER);
        g.drawString(step == 4 ? "V: full campus" : "Campus map  /  V: full view", left, top - 9);
        if (miniTerrain != null) g.drawImage(miniTerrain, left, top, width, height, null);
        Rectangle camera = cameraBounds();
        java.awt.Shape clip = g.getClip();
        g.clipRect(left, top, width, height);
        g.setColor(Color.WHITE);
        g.drawRect(left + (camera.x - MARGIN) * step / CELL,
                top + (camera.y - MARGIN_TOP) * step / CELL,
                camera.width * step / CELL, camera.height * step / CELL);
        for (Professor professor : game.getProfessors()) miniDot(g, professor.getPosition(), left, top, step, new Color(255, 97, 97));
        for (Course course : game.getCourses()) miniDot(g, course.getPosition(), left, top, step, course.isPassed() ? GREEN : new Color(255, 216, 70));
        miniDot(g, map.getExitPosition(), left, top, step, map.isExitUnlocked() ? Color.WHITE : new Color(220, 160, 105));
        miniDot(g, game.getStudent().getPosition(), left, top, step, new Color(75, 174, 255));
        g.setClip(clip);
        g.setColor(PAPER);
        int legendY = top + height + 16;
        g.drawString(splitLegend ? "Blue: you" : legend, left, legendY);
        if (splitLegend) {
            legendY += 14;
            g.drawString("Red: professors", left, legendY);
        }
        Course next = objectiveCourse();
        g.setColor(new Color(255, 216, 70));
        String label = next == null ? "Courses complete" : objectiveLabel(next) + ": " + next.getCode();
        if (next != null && g.getFontMetrics().stringWidth(label) > width) {
            label = next.getCode() + "  " + (next.getAttempts() > 0 ? "RETRY" : "READY");
        }
        g.drawString(label, left, legendY + 15);
    }

    private void miniDot(Graphics2D g, Position p, int left, int top, int step, Color color) {
        g.setColor(INK); g.fillRect(left + p.getCol() * step - 1, top + p.getRow() * step - 1, step + 2, step + 2);
        g.setColor(color); g.fillRect(left + p.getCol() * step, top + p.getRow() * step, step, step);
    }

    private void paintScene(Graphics2D g) {
        if (scene == null) {
            scene = CampusScenePainter.paint(CampusDecorator.decorate(map), atlas, getBackground());
            miniTerrain = new BufferedImage(map.getCols(), map.getRows(), BufferedImage.TYPE_INT_RGB);
            for (int row = 0; row < map.getRows(); row++) for (int col = 0; col < map.getCols(); col++) {
                boolean path = map.getPlan().isWalkable(row, col);
                miniTerrain.setRGB(col, row, (path ? new Color(238, 210, 152) : new Color(60, 160, 70)).getRGB());
            }
        }
        g.drawImage(scene, MARGIN - CampusScenePainter.SIDE, MARGIN_TOP - CampusScenePainter.OVERHANG, null);
    }

    private void drawExit(Graphics2D g) {
        Position exit = map.getExitPosition();
        int x = x(exit.getCol());
        int y = y(exit.getRow());
        if (map.isExitUnlocked()) {
            g.drawImage(CampusAtlas.landmarks().get("hall_door_open"), x, y, null);
            g.setColor(CampusStyle.GREEN);
            g.fillRect(x + 4, y + CELL - 3, CELL - 8, 2);
            pill(g, "Gate open", x + CELL / 2, y - 3, CampusStyle.POSITIVE_TEXT, 10);
        } else {
            g.drawImage(CampusAtlas.landmarks().get("hall_door_locked"), x, y, null);
        }
    }

    private void drawCourses(Graphics2D g) {
        for (Course course : game.getCourses()) {
            String state = "ready";
            if (course.isPassed()) state = "passed";
            else if (game.isPrerequisiteLocked(course)) state = "locked";
            else if (course.getAttempts() > 0) state = "retry";
            Position position = course.getPosition();
            int center = courseMarkerCenter(course);
            int labelX = center - CELL / 2;
            int labelY = y(position.getRow());
            g.drawImage(atlas.get("door_" + state), labelX, labelY, null);
            g.setColor(switch (state) {
                case "passed" -> CampusStyle.POSITIVE_TEXT;
                case "locked" -> CampusStyle.NEGATIVE_TEXT;
                default -> INK;
            });
            g.fillRect(labelX + 1, labelY + 1, CELL - 2, 15);
            centered(g, course.getCode().replace("CMPT ", ""), center, labelY + 13, 13, PAPER);
            if (course.isPassed()) {
                drawCourseCheck(g, labelX + 15, labelY + 15);
            }
        }
    }

    private int courseMarkerCenter(Course course) {
        CampusBuilding building = CampusBuilding.forCourse(course.getCode());
        int offset = building == CampusBuilding.COMPUTING_SCIENCE ? CampusScenePainter.SCIENCE_DOOR_SHIFT : 0;
        return x(course.getPosition().getCol()) + CELL / 2 + offset;
    }

    private void drawCourseCheck(Graphics2D g, int x, int y) {
        g.setColor(CampusStyle.POSITIVE_TEXT);
        g.fillRect(x, y, 16, 16);
        g.setColor(PAPER);
        g.fillPolygon(new int[] {x + 2, x + 4, x + 7, x + 12, x + 14, x + 7},
                new int[] {y + 8, y + 6, y + 9, y + 3, y + 5, y + 13}, 6);
    }

    private void drawItems(Graphics2D g) {
        for (Reward reward : game.getRewards()) {
            drawPickup(g, "token_credit", reward.getPosition());
        }
        for (Penalty penalty : game.getPenalties()) {
            String sprite = penalty.getType() == PenaltyType.FAILED_EXAM ? "token_exam" : "token_deadline";
            drawPickup(g, sprite, penalty.getPosition());
        }
        for (BonusReward bonus : game.getBonusRewards()) {
            if (bonus.getDuration() <= 3 && (int) (animationMillis / 160) % 2 == 1) continue;
            drawPickup(g, "bonus_" + bonus.getType().name().toLowerCase(Locale.ROOT), bonus.getPosition());
        }
    }

    /** The course chain is ordered; the first unfinished course remains the objective after a failed attempt. */
    Course objectiveCourse() {
        for (Course course : game.getCourses()) {
            if (!course.isPassed()) return course;
        }
        return null;
    }

    String objectiveLabel(Course course) {
        if (course.getAttempts() > 0) {
            return "RETRY";
        }
        return course == game.getCourses().get(0) ? "START HERE" : "NEXT";
    }

    private void drawCourseObjective(Graphics2D g) {
        Course course = objectiveCourse();
        if (course == null) return;
        int y = y(course.getPosition().getRow());
        int center = courseMarkerCenter(course);
        int bounce = (int) Math.round(Math.sin(animationMillis / 220) * 2);
        g.setColor(new Color(255, 218, 70));
        g.setStroke(new BasicStroke(2));
        g.drawRect(center - CELL / 2 + 1, y + 1, CELL - 2, CELL - 2);
        int[] xs = { center - 7, center + 7, center };
        int[] ys = { y - 13 + bounce, y - 13 + bounce, y - 3 + bounce };
        g.fillPolygon(xs, ys, 3);
        g.setColor(INK);
        g.drawPolygon(xs, ys, 3);
        g.setStroke(new BasicStroke(1));
        pill(g, objectiveLabel(course), center, y - 23 + bounce, INK, 10);
    }

    /** Pickups hop one pixel now and then so the campus never looks frozen; the clock stops while paused. */
    private void drawPickup(Graphics2D g, String sprite, Position cell) {
        double wave = Math.sin(animationMillis / 240 + cell.getRow() * 1.7 + cell.getCol() * 2.3);
        int left = x(cell.getCol());
        int top = y(cell.getRow()) + (wave > 0.35 ? -1 : 0);
        g.drawImage(atlas.get(sprite), left, top, CELL, CELL, null);
    }

    private void drawPeople(Graphics2D g) {
        List<Walker> ordered = new ArrayList<>(walkers.values());
        ordered.sort(java.util.Comparator.comparingDouble(actor -> actor.row));
        for (Walker actor : ordered) {
            int x = actorCenterX(actor) - CELL / 2;
            int y = y(actor.row);
            int frame = actor.frame();
            g.drawImage(sprites.person(actor.enemy, actor.facing, frame), x, y, CELL, CELL, null);
        }
    }

    private int actorCenterX(Walker actor) {
        Position door = map.getPlan().building(CampusBuilding.COMPUTING_SCIENCE).door();
        double distance = Math.abs(actor.row - door.getRow()) + Math.abs(actor.col - door.getCol());
        int offset = (int) Math.round(CampusScenePainter.SCIENCE_DOOR_SHIFT * Math.max(0, 1 - distance));
        return x(actor.col) + CELL / 2 + offset;
    }

    private void drawCreditFeedback(Graphics2D g) {
        for (CreditFloat feedback : creditFloats) {
            double age = animationMillis - feedback.began;
            int lift = (int) Math.min(20, age / 45);
            String label = (feedback.amount > 0 ? "+" : "") + feedback.amount;
            int center = Math.max(MARGIN + 28, Math.min(x(feedback.col) + CELL / 2,
                    MARGIN + map.getCols() * CELL - 28));
            pill(g, label, center, Math.max(MARGIN_TOP + 17, y(feedback.row) - 6 - lift),
                    feedback.amount > 0 ? GREEN : RED, 13);
        }
    }

    private void drawInteraction(Graphics2D g) {
        if (paused || suspended) return;
        Course course = game.getCourseAt(game.getStudent().getPosition());
        if (course != null && game.canAttempt(course)) {
            Walker actor = walkers.get(game.getStudent());
            pill(g, "E", actorCenterX(actor), Math.max(MARGIN_TOP + 14, y(actor.row) - 7), INK, 12);
        }
    }

    private void drawPause(Graphics2D g) {
        int width = getWidth();
        int height = getHeight();
        g.setColor(new Color(30, 32, 70, 190));
        g.fillRect(0, 0, width, height);
    }

    private JPanel buildPauseCard() {
        JPanel heading = new JPanel(new BorderLayout(0, 3));
        heading.setOpaque(false);
        heading.add(CampusStyle.label("Paused", 30, Font.BOLD, CampusStyle.PAPER), BorderLayout.NORTH);
        heading.add(pauseSummary, BorderLayout.CENTER);
        heading.add(pauseLocation, BorderLayout.SOUTH);

        JPanel body = new JPanel(new BorderLayout(0, 18));
        body.setBackground(CampusStyle.INK);
        body.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(2, 1, 1, 1, new Color(96, 104, 190)),
                BorderFactory.createEmptyBorder(14, 18, 18, 18)));
        body.add(heading, BorderLayout.NORTH);
        JPanel actions = new JPanel(new BorderLayout(0, 7));
        actions.setOpaque(false);
        for (JButton button : new JButton[] {resumeButton, recordButton, menuButton}) {
            button.setFocusable(false);
            button.setEnabled(false);
        }
        actions.add(resumeButton, BorderLayout.NORTH);
        actions.add(CampusStyle.row(8, recordButton, menuButton), BorderLayout.CENTER);
        body.add(actions, BorderLayout.CENTER);
        body.setPreferredSize(new Dimension(Math.max(384, body.getPreferredSize().width), body.getPreferredSize().height));
        return body;
    }

    /** Connects the pause notice to the same controller actions used by the toolbar. */
    public void setPauseActions(java.awt.event.ActionListener resume, java.awt.event.ActionListener record,
            java.awt.event.ActionListener menu) {
        resumeButton.addActionListener(resume); recordButton.addActionListener(record); menuButton.addActionListener(menu);
        resumeButton.setEnabled(true); recordButton.setEnabled(true); menuButton.setEnabled(true);
    }

    private void pill(Graphics2D g, String text, int center, int baseline, Color fill, int fontSize) {
        g.setFont(new Font("SansSerif", Font.BOLD, fontSize));
        FontMetrics font = g.getFontMetrics();
        int width = font.stringWidth(text) + 14;
        g.setColor(new Color(12, 31, 25, 65));
        g.fillRoundRect(center - width / 2 + 1, baseline - font.getAscent() - 3, width, font.getHeight() + 6, 7, 7);
        g.setColor(fill);
        g.fillRoundRect(center - width / 2, baseline - font.getAscent() - 4, width, font.getHeight() + 6, 7, 7);
        g.setColor(Color.WHITE);
        g.drawString(text, center - font.stringWidth(text) / 2, baseline);
    }

    private void centered(Graphics2D g, String text, int center, int baseline, int size, Color color) {
        g.setFont(new Font("SansSerif", Font.BOLD, size));
        g.setColor(color);
        g.drawString(text, center - g.getFontMetrics().stringWidth(text) / 2, baseline);
    }

    private int x(double col) { return MARGIN + (int) Math.round(col * CELL); }
    private int y(double row) { return MARGIN_TOP + (int) Math.round(row * CELL); }

    private record CreditFloat(double row, double col, int amount, double began) { }

    /** Keeps each cardinal model step so a rapid turn never cuts across a wall. */
    private static final class Walker {
        private final boolean enemy;
        private final ArrayDeque<Position> steps = new ArrayDeque<>();
        private Position observed;
        private Position target;
        private double row;
        private double col;
        private double fromRow;
        private double fromCol;
        private double progress;
        private double duration;
        private double walkedTiles;
        private double restingMillis = 100;
        private Direction facing = Direction.DOWN;

        Walker(Position position, boolean enemy) {
            this.enemy = enemy;
            snap(position);
        }

        void observe(Position position) {
            int dr = position.getRow() - observed.getRow();
            int dc = position.getCol() - observed.getCol();
            if (dr == 0 && dc == 0) return;
            if (Math.abs(dr) + Math.abs(dc) == 1) {
                steps.add(copy(position));
                restingMillis = 0;
            }
            else snap(position);
            observed = copy(position);
        }

        void snap(Position position) {
            observed = copy(position);
            row = position.getRow();
            col = position.getCol();
            steps.clear();
            target = null;
            progress = 0;
            walkedTiles = 0;
            restingMillis = 100;
        }

        boolean moving() { return target != null || !steps.isEmpty(); }

        // A complete four-pose walking cycle covers two tiles, regardless of frame rate.
        int frame() { return moving() || restingMillis < 80 ? (int) Math.floor(walkedTiles * 2 + 1e-9) % 4 : 0; }

        void advance(double milliseconds) {
            if (!moving()) {
                restingMillis += milliseconds;
                return;
            }
            while (milliseconds > 0 && moving()) {
                if (target == null) {
                    target = steps.remove();
                    fromRow = row;
                    fromCol = col;
                    progress = 0;
                    duration = enemy ? 240 : 160;
                    facing = target.getRow() < row ? Direction.UP : target.getRow() > row ? Direction.DOWN
                            : target.getCol() < col ? Direction.LEFT : Direction.RIGHT;
                }
                double consumed = Math.min(milliseconds, duration - progress);
                progress += consumed;
                milliseconds -= consumed;
                walkedTiles += consumed / duration;
                double fraction = progress / duration;
                row = fromRow + (target.getRow() - fromRow) * fraction;
                col = fromCol + (target.getCol() - fromCol) * fraction;
                if (progress >= duration) {
                    row = target.getRow();
                    col = target.getCol();
                    target = null;
                }
            }
        }

        private Position copy(Position position) {
            return new Position(position.getRow(), position.getCol());
        }
    }
}
