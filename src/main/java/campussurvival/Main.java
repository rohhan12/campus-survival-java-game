package campussurvival;

import campussurvival.controller.GameController;
import campussurvival.model.Game;
import campussurvival.model.HighScoreManager;
import campussurvival.ui.GameWindow;

import java.awt.Color;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Application entry point for Campus Survival: Road to Graduation.
 * Initializes the game model, controller, and main Swing window.
 */
public final class Main {

    private Main() {
    }

    /**
     * Starts the Campus Survival application.
     * The Swing user interface is created on the event dispatch thread.
     *
     * @param args command-line arguments; not used by the application
     */
    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {
            try {

                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());

            } catch (Exception ignored) {

                // Fall back to the default Swing look and feel.
            }

            styleTooltips();

            Game game = new Game(false);
            HighScoreManager highScores = new HighScoreManager();

            GameController controller = new GameController(game, highScores);
            GameWindow window = new GameWindow(game, highScores);

            controller.setView(window);
            window.setController(controller);

            window.showMenuView();
            window.setVisible(true);
        });
    }

    private static void styleTooltips() {
        Font font = new Font(Font.SANS_SERIF, Font.BOLD, 14);
        UIManager.put("ToolTip.font", font);
        UIManager.put("ToolTip.background", new Color(0x222442));
        UIManager.put("ToolTip.foreground", new Color(0xFFF6DC));
        UIManager.put("ToolTip.border", BorderFactory.createEmptyBorder(5, 9, 5, 9));
        UIManager.put("OptionPane.buttonFont", font);
        UIManager.put("OptionPane.messageFont", font);
    }
}

