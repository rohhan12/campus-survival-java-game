package campussurvival.ui;

import campussurvival.model.Direction;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import javax.imageio.ImageIO;

/** Loads and slices the student and professor walking sheets once for the board. */
final class CampusSprites {
    private static final BufferedImage[] STUDENT = loadSheet("/art/student.png");
    private static final BufferedImage[] PROFESSOR = loadSheet("/art/professor.png");

    BufferedImage person(boolean enemy, Direction facing, int frame) {
        int row = switch (facing) {
            case LEFT -> 1;
            case RIGHT -> 2;
            case UP -> 3;
            default -> 0;
        };
        return (enemy ? PROFESSOR : STUDENT)[row * 4 + frame];
    }

    private static BufferedImage[] loadSheet(String resource) {
        try (InputStream input = CampusSprites.class.getResourceAsStream(resource)) {
            if (input == null) {
                throw new IllegalStateException("Required campus artwork is missing: " + resource);
            }
            BufferedImage image = ImageIO.read(input);
            if (image == null || image.getWidth() != image.getHeight() || image.getWidth() < 64) {
                throw new IllegalStateException("Campus artwork must be a square four-by-four sheet: " + resource);
            }
            BufferedImage[] frames = new BufferedImage[16];
            for (int row = 0; row < 4; row++) {
                for (int col = 0; col < 4; col++) {
                    int x = col * image.getWidth() / 4;
                    int y = row * image.getHeight() / 4;
                    int right = (col + 1) * image.getWidth() / 4;
                    int bottom = (row + 1) * image.getHeight() / 4;
                    frames[row * 4 + col] = image.getSubimage(x, y, right - x, bottom - y);
                }
            }
            return frames;
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot load campus artwork: " + resource, exception);
        }
    }
}
