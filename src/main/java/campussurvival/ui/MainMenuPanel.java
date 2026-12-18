package campussurvival.ui;

import campussurvival.model.Difficulty;
import campussurvival.model.Game;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.event.ActionListener;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;

/**
 * Title screen: a campus entrance seen from the lawn, with the student arriving for the semester,
 * the title lettering above the hall, and the menu laid out on the forecourt.
 *
 * <p>The menu is one column of equal width on a single dark panel: the objective, Play, the difficulty
 * selector with its description, then the secondary actions. All of its text uses the bitmap font in two
 * weights: heavy for what you press, regular for what you read.
 */
public class MainMenuPanel extends SceneScreen {
    private static final String[][] HINTS = {
        {"Arrows / WASD", "Move"}, {"E", "Course question"}, {"C", "Course record"}, {"P", "Pause"}, {"V", "Zoom"}
    };
    private static final String GOAL = "Earn " + Game.GRADUATION_CREDITS + " credits and pass 3 core courses.";
    private static final String DESTINATION = "Reach Graduation Hall to finish.";

    // Virtual pixels; one virtual pixel is pixelScale screen pixels.
    private static final int PLAY_H = 22;
    private static final int TRACK_H = 15;
    private static final int ROW_H = 14;
    private static final int GAP = 3;
    private static final int PANEL_PAD = 5;
    private static final int TITLE_TOP = 15;
    private static final int RIBBON_H = 15;
    private static final Color PANEL_FILL = Pix.alpha(Art.INK_DEEP, 214);

    private Difficulty difficulty = Difficulty.NORMAL;
    private final PixelButtons.Button playButton;
    private final PixelButtons.Button scoresButton;
    private final PixelButtons.Button quitButton;
    private final PixelButtons.Toggle[] tabs;
    private final PixelLabel description = new PixelLabel(Difficulty.NORMAL.getDescription(), Art.CREAM, false, true);
    private final PixelLabel goal = new PixelLabel(GOAL, Art.CREAM, false, true);
    private final PixelLabel destination = new PixelLabel(DESTINATION, Art.CREAM, false, true);
    private final ShortcutBar footer = new ShortcutBar();
    private Geometry geometry;

    public MainMenuPanel(ActionListener playListener, ActionListener highScoreListener, ActionListener quitListener) {
        playButton = new PixelButtons.Button("Play", PixelButtons.Look.PLAY, playListener);
        scoresButton = new PixelButtons.Button("High Scores", PixelButtons.Look.PLATE, highScoreListener);
        quitButton = new PixelButtons.Button("Quit", PixelButtons.Look.PLATE, quitListener);

        Difficulty[] options = Difficulty.values();
        ButtonGroup group = new ButtonGroup();
        tabs = new PixelButtons.Toggle[options.length];
        for (int i = 0; i < options.length; i++) {
            Difficulty option = options[i];
            PixelButtons.Toggle tab = new PixelButtons.Toggle(option.getDisplayName());
            tabs[i] = tab;
            group.add(tab);
            tab.setSelected(option == difficulty);
            tab.addItemListener(event -> {
                if (tab.isSelected()) {
                    difficulty = option;
                    description.setText(option.getDescription());
                }
            });
            add(tab);
        }
        for (int i = 0; i < tabs.length; i++) {
            JToggleButton left = tabs[Math.floorMod(i - 1, tabs.length)];
            JToggleButton right = tabs[(i + 1) % tabs.length];
            CampusStyle.bind(tabs[i], JComponent.WHEN_FOCUSED, "LEFT", "previous-difficulty",
                    () -> selectDifficulty(left));
            CampusStyle.bind(tabs[i], JComponent.WHEN_FOCUSED, "RIGHT", "next-difficulty",
                    () -> selectDifficulty(right));
        }
        add(playButton);
        add(scoresButton);
        add(quitButton);

        add(goal);
        add(destination);
        add(description);
        for (String[] hint : HINTS) {
            JPanel shortcut = new JPanel(new BorderLayout());
            shortcut.setOpaque(false);
            shortcut.add(new PixelLabel(hint[0], Art.INK, true, false), BorderLayout.WEST);
            shortcut.add(new PixelLabel(hint[1], Art.CREAM, false, false), BorderLayout.CENTER);
            footer.add(shortcut);
        }
        add(footer);
    }

    private void selectDifficulty(JToggleButton button) {
        button.setSelected(true);
        button.requestFocusInWindow();
    }

    /** The selected difficulty is passed to the controller when Play is activated. */
    public Difficulty getSelectedDifficulty() {
        return difficulty;
    }

    void focusPlay() {
        playButton.requestFocusInWindow();
    }

    @Override
    int footerHeight() {
        return footer.getHeight();
    }

    @Override
    boolean showIdleStudent() {
        return false;
    }

    // ------------------------------------------------------------------ layout

    /**
     * Supporting text is drawn a little finer than the button grid (screen pixels per font pixel) so that whole
     * sentences fit the column. It never drops below two, which keeps every glyph stroke solid.
     */
    private static int textStep(int unit) {
        return Math.max(2, (3 * unit + 2) / 4);
    }

    private static int ceilDiv(int a, int b) {
        return (a + b - 1) / b;
    }

    private static int titleSize(int unit) {
        return unit == 2 ? 4 : 3;
    }

    /** First row below the title ribbon, in virtual pixels. */
    private static int titleBottom(int unit) {
        return TITLE_TOP + Art.gradCap(30).getHeight() - 6 + PixText.height(titleSize(unit)) * 2 + 12 + RIBBON_H;
    }

    /**
     * Width of the button column in virtual pixels: wide enough for the objective on one line, but never
     * much wider than the title above it, so the menu stays in proportion to the logo at every window size.
     */
    private static int columnWidth(int unit, int step, int virtualWidth) {
        int units = Math.max(PixelFont.labelWidth(GOAL, 1, false, 0), PixelFont.labelWidth(DESTINATION, 1, false, 0));
        int fit = ceilDiv(units * step, unit) + 4;
        int cap = PixText.titleWidth("Survival", titleSize(unit), 3) * 6 / 5 - 2 * PANEL_PAD;
        int width = Math.min(Math.min(fit, cap), virtualWidth - 2 * PANEL_PAD - 4);
        return width - (width & 1);
    }

    /** Vertical anchors, shared by the layout and the painting so the art always meets the controls. */
    private record Geometry(int cx, int columnW, int panelTop, int panelBottom, int goalY, int goalH, int playY,
            int tabsY, int captionY, int captionH, int rowY) {
        static Geometry of(int vw, int vh, int footerRows, int columnW, int goalH, int captionH) {
            int panelBottom = vh - footerRows - 3;
            int rowY = panelBottom - PANEL_PAD - ROW_H;
            int captionY = rowY - GAP - captionH;
            int tabsY = captionY - 2 - TRACK_H;
            int playY = tabsY - GAP - PLAY_H;
            int goalY = playY - GAP - 1 - goalH;
            return new Geometry(vw / 2, columnW, goalY - PANEL_PAD, panelBottom, goalY, goalH, playY, tabsY,
                    captionY, captionH, rowY);
        }
    }

    /** Everything {@link #layoutControls} needs to place the menu at one caption size. */
    private record Plan(int step, int footerPx, Geometry geometry, int goalLines, int destinationLines, int goalPx) {
    }

    @Override
    void layoutControls(int vw, int vh) {
        int unit = pixelScale();
        // Try the preferred caption size first and step down until the panel clears the title.
        int step = textStep(unit);
        Plan plan = plan(vw, vh, unit, step);
        while (step > 2 && plan.geometry.panelTop() < titleBottom(unit) + 3) {
            step--;
            plan = plan(vw, vh, unit, step);
        }
        footer.setBounds(0, getHeight() - plan.footerPx, getWidth(), plan.footerPx);
        geometry = plan.geometry;
        apply(plan, unit);
    }

    private Plan plan(int vw, int vh, int unit, int step) {
        footer.setMetrics(unit, step);
        int footerPx = footer.arrange(getWidth(), false);
        int footerRows = ceilDiv(footerPx, unit);
        int columnW = columnWidth(unit, step, vw);
        int measure = columnW * unit;
        int goalLines = PixelLabel.wrap(GOAL, step, false, measure).size();
        int destinationLines = PixelLabel.wrap(DESTINATION, step, false, measure).size();
        int goalPx = PixelLabel.blockHeight(goalLines, step) + 2 * step
                + PixelLabel.blockHeight(destinationLines, step);
        int captionLines = 1;
        for (Difficulty option : Difficulty.values()) {
            captionLines = Math.max(captionLines, PixelLabel.wrap(option.getDescription(), step, false, measure).size());
        }
        int goalH = ceilDiv(goalPx, unit);
        int captionH = ceilDiv(PixelLabel.blockHeight(captionLines, step), unit);
        Geometry g = Geometry.of(vw, vh, footerRows, columnW, goalH, captionH);
        return new Plan(step, footerPx, g, goalLines, destinationLines, goalPx);
    }

    private void apply(Plan plan, int unit) {
        Geometry g = plan.geometry;
        int step = plan.step;
        int columnW = g.columnW;
        int measure = columnW * unit;
        goal.setStep(step);
        destination.setStep(step);
        description.setStep(step);
        int left = g.cx - columnW / 2;

        // The objective is two sentences stacked and centred in its band.
        int goalTop = g.goalY * unit + (g.goalH * unit - plan.goalPx) / 2;
        int goalBlock = PixelLabel.blockHeight(plan.goalLines, step);
        goal.setBounds(left * unit, goalTop, measure, goalBlock);
        destination.setBounds(left * unit, goalTop + goalBlock + 2 * step, measure,
                PixelLabel.blockHeight(plan.destinationLines, step));

        place(playButton, left, g.playY, columnW, PLAY_H);

        // Segments sit inside the track's one-pixel frame, separated by one pixel of track.
        int inner = columnW - 2 - (tabs.length - 1);
        int x = left + 1;
        for (int i = 0; i < tabs.length; i++) {
            int width = inner / tabs.length + (i < inner % tabs.length ? 1 : 0);
            place(tabs[i], x, g.tabsY + 1, width, TRACK_H - 2);
            x += width + 1;
        }

        description.setBounds(left * unit, g.captionY * unit, measure, g.captionH * unit);

        int scoresW = (columnW - 2) * 5 / 8;
        place(scoresButton, left, g.rowY, scoresW, ROW_H);
        place(quitButton, left + scoresW + 2, g.rowY, columnW - scoresW - 2, ROW_H);
    }

    private int footerRows() {
        return (footerHeight() + pixelScale() - 1) / pixelScale();
    }

    // ------------------------------------------------------------------ artwork

    @Override
    void paintDynamic(Pix p, int vw, int vh, double t) {
        int cx = vw / 2;
        drawTitle(p, cx);
        Geometry g = geometry;
        int half = g == null ? 73 : g.columnW / 2 + PANEL_PAD;
        if (g != null) {
            drawPanel(p, g);
        }
        int footY = vh - footerRows() - 6;
        drawCharacter(p, false, cx - half - 30, footY, 57, 0);
        drawCharacter(p, true, cx + half + 30, footY, 57, 0);
    }

    /** One translucent plate behind the whole column, and the frame that holds the difficulty segments. */
    private void drawPanel(Pix p, Geometry g) {
        int width = g.columnW + 2 * PANEL_PAD;
        int left = g.cx - width / 2;
        int height = g.panelBottom - g.panelTop;
        clippedRect(p, left, g.panelTop, width, height, Art.INK);
        p.erase(left + 2, g.panelTop + 1, width - 4, height - 2);
        p.erase(left + 1, g.panelTop + 2, width - 2, height - 4);
        clippedRect(p, left + 1, g.panelTop + 1, width - 2, height - 2, PANEL_FILL);
        clippedRect(p, g.cx - g.columnW / 2, g.tabsY, g.columnW, TRACK_H, Art.INK);
    }

    /** A rectangle with its four corner pixels removed, the same silhouette as the buttons. */
    private static void clippedRect(Pix p, int x, int y, int w, int h, Color c) {
        p.rect(x + 1, y, w - 2, h, c);
        p.rect(x, y + 1, w, h - 2, c);
    }

    private void drawTitle(Pix p, int center) {
        int size = titleSize(pixelScale());
        int lineHeight = PixText.height(size);
        BufferedImage cap = Art.gradCap(30);
        int capY = TITLE_TOP;
        // Seat the cap's base on the outline. The tassel extends below the base.
        int top = capY + cap.getHeight() - 6;
        int campusWidth = PixText.titleWidth("Campus", size, 3);
        int campusX = center - campusWidth / 2;
        int survivalX = center - PixText.titleWidth("Survival", size, 3) / 2;
        PixText.titleWord(p, "Campus", campusX, top, size, 3, -1, new Color(0xFFE468),
                new Color(0xFF9A24), Art.INK, new Color(0xB4501C));
        PixText.titleWord(p, "Survival", survivalX, top + lineHeight + 6, size, 3, -1,
                new Color(0xFF7C72), new Color(0xD01E4C), Art.INK, new Color(0x741238));
        int lastLetterCenter = campusX + campusWidth - PixText.titleWidth("S", size, 3) / 2;
        p.draw(cap, lastLetterCenter - cap.getWidth() / 2, capY);
        Scenery.ribbon(p, center, top + lineHeight * 2 + 12, "Road to Graduation",
                Art.RED, Art.RED_HI, Art.RED_DK, Art.GOLD, Art.CREAM);
    }

    // ------------------------------------------------------------------ text

    /**
     * Text in the bitmap font. Captions are wrapped and centred; shortcut labels are a single line anchored at
     * the left edge, so a label looks the same however much room Swing gives it and no display scale can clip it.
     */
    private static final class PixelLabel extends JLabel {
        private final Color color;
        private final boolean heavy;
        private final boolean caption;
        private int step = 2;

        PixelLabel(String text, Color color, boolean heavy, boolean caption) {
            super(text);
            this.color = color;
            this.heavy = heavy;
            this.caption = caption;
            setOpaque(false);
        }

        void setStep(int step) {
            this.step = step;
        }

        /** Greedy wrapping, then the measure is narrowed as far as the line count allows so lines come out even. */
        static List<String> wrap(String text, int step, boolean heavy, int measure) {
            List<String> lines = fill(text, step, heavy, measure);
            if (lines.size() > 1) {
                int low = 0;
                for (String word : text.split(" ")) {
                    low = Math.max(low, PixelFont.labelWidth(word, step, heavy, 0));
                }
                int high = measure;
                while (low < high) {
                    int middle = (low + high) / 2;
                    if (fill(text, step, heavy, middle).size() <= lines.size()) {
                        high = middle;
                    } else {
                        low = middle + 1;
                    }
                }
                lines = fill(text, step, heavy, high);
            }
            return lines;
        }

        private static List<String> fill(String text, int step, boolean heavy, int measure) {
            List<String> lines = new ArrayList<>();
            String line = "";
            for (String word : text.split(" ")) {
                String candidate = line.isEmpty() ? word : line + " " + word;
                if (line.isEmpty() || PixelFont.labelWidth(candidate, step, heavy, 0) <= measure) {
                    line = candidate;
                } else {
                    lines.add(line);
                    line = word;
                }
            }
            if (!line.isEmpty()) {
                lines.add(line);
            }
            return lines;
        }

        /** Height of a block of lines, with two font pixels between them. */
        static int blockHeight(int lines, int step) {
            return lines <= 0 ? 0 : lines * PixelFont.height(step) + (lines - 1) * 2 * step;
        }

        @Override
        public Dimension getPreferredSize() {
            int width = PixelFont.labelWidth(getText(), step, heavy, 0);
            if (isKey()) {
                return new Dimension(width + 6 * step, PixelFont.height(step) + 5 * step);
            }
            return new Dimension(width, PixelFont.height(step) + 5 * step);
        }

        /** Keys are the heavy labels; they sit on a small cap. */
        private boolean isKey() {
            return !caption && heavy;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            String text = getText();
            if (text == null || text.isEmpty()) {
                return;
            }
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                if (caption) {
                    List<String> lines = wrap(text, step, heavy, getWidth());
                    int y = (getHeight() - blockHeight(lines.size(), step)) / 2;
                    for (String line : lines) {
                        int x = (getWidth() - PixelFont.labelWidth(line, step, heavy, 0)) / 2;
                        PixelFont.drawLabel(g, line, x, y, step, heavy, 0, color);
                        y += PixelFont.height(step) + 2 * step;
                    }
                    return;
                }
                Dimension size = getPreferredSize();
                int textY = (getHeight() - step - PixelFont.height(step)) / 2;
                if (isKey()) {
                    cap(g, 0, step, size.width, size.height - step, Art.PAPER_SHADE);
                    cap(g, 0, 0, size.width, size.height - step, Art.CREAM);
                    PixelFont.drawLabel(g, text, 3 * step, textY, step, true, 0, color);
                } else {
                    PixelFont.drawLabel(g, text, 0, textY, step, false, 0, color);
                }
            } finally {
                g.dispose();
            }
        }

        /** A key cap: a rectangle with its corners clipped by one font pixel. */
        private void cap(Graphics2D g, int x, int y, int w, int h, Color c) {
            g.setColor(c);
            g.fillRect(x + step, y, w - 2 * step, h);
            g.fillRect(x, y + step, w, h - 2 * step);
        }
    }

    private static final class ShortcutBar extends JPanel {
        private int step = 2;

        ShortcutBar() {
            setName("menu-shortcuts");
            setLayout(null);
            setBackground(INK);
            setMetrics(3, step);
        }

        /** Spacing is measured in font pixels so the bar scales together with its text. */
        void setMetrics(int unit, int step) {
            this.step = step;
            setBorder(BorderFactory.createMatteBorder(unit, 0, 0, 0, CampusStyle.GOLD));
            for (Component group : getComponents()) {
                ((BorderLayout) ((JPanel) group).getLayout()).setHgap(3 * step);
                for (Component label : ((JPanel) group).getComponents()) {
                    ((PixelLabel) label).setStep(step);
                }
                ((JPanel) group).invalidate();
            }
        }

        @Override
        public void doLayout() {
            arrange(getWidth(), true);
        }

        /** Gives each key and action their preferred size and wraps whole shortcuts. */
        int arrange(int width, boolean applyBounds) {
            int padding = 3 * step;
            int groupGap = 7 * step;
            int rowGap = 3 * step;
            Insets insets = getInsets();
            int available = width - insets.left - insets.right - 2 * padding;
            int y = insets.top + padding;
            Component[] groups = getComponents();
            for (int first = 0; first < groups.length;) {
                int last = first;
                int rowWidth = 0;
                int rowHeight = 0;
                while (last < groups.length) {
                    Dimension size = groups[last].getPreferredSize();
                    int nextWidth = rowWidth + (last == first ? 0 : groupGap) + size.width;
                    if (last > first && nextWidth > available) break;
                    rowWidth = nextWidth;
                    rowHeight = Math.max(rowHeight, size.height);
                    last++;
                }
                if (applyBounds) {
                    int x = insets.left + padding + Math.max(0, (available - rowWidth) / 2);
                    for (int index = first; index < last; index++) {
                        Dimension size = groups[index].getPreferredSize();
                        groups[index].setBounds(x, y + (rowHeight - size.height) / 2, size.width, size.height);
                        x += size.width + groupGap;
                    }
                }
                y += rowHeight;
                if (last < groups.length) y += rowGap;
                first = last;
            }
            return y + padding + insets.bottom;
        }
    }
}
