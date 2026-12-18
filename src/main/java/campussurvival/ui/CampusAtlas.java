package campussurvival.ui;

import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;

/** Every campus tile, prop and pickup, cut once from one packed image using its name list. */
final class CampusAtlas {
    private static final CampusAtlas SHARED = new CampusAtlas("/art/campus.png", "/art/campus.atlas");
    private static final CampusAtlas LANDMARKS = new CampusAtlas("/art/landmarks.png", "/art/landmarks.atlas");
    private final Map<String, BufferedImage> sprites = new HashMap<>();

    static CampusAtlas shared() {
        return SHARED;
    }

    static CampusAtlas landmarks() {
        return LANDMARKS;
    }

    CampusAtlas(String imageResource, String manifestResource) {
        try (InputStream imageStream = CampusAtlas.class.getResourceAsStream(imageResource);
                InputStream manifestStream = CampusAtlas.class.getResourceAsStream(manifestResource)) {
            if (imageStream == null || manifestStream == null) {
                throw new IllegalStateException("Required campus artwork is missing: "
                        + imageResource + " and " + manifestResource);
            }
            BufferedImage image = ImageIO.read(imageStream);
            if (image == null) {
                throw new IllegalStateException("Campus atlas is not a readable image: " + imageResource);
            }
            BufferedReader reader = new BufferedReader(new InputStreamReader(manifestStream, StandardCharsets.UTF_8));
            for (String line = reader.readLine(); line != null; line = reader.readLine()) {
                if (line.isBlank()) continue;
                String[] part = line.trim().split("\\s+");
                if (part.length != 5) throw new IllegalStateException("Bad atlas line: " + line);
                int x = Integer.parseInt(part[1]);
                int y = Integer.parseInt(part[2]);
                int width = Integer.parseInt(part[3]);
                int height = Integer.parseInt(part[4]);
                if (x < 0 || y < 0 || width <= 0 || height <= 0
                        || x + width > image.getWidth() || y + height > image.getHeight()) {
                    throw new IllegalStateException("Atlas entry lies outside the image: " + line);
                }
                sprites.put(part[0], image.getSubimage(x, y, width, height));
            }
        } catch (IOException | NumberFormatException exception) {
            throw new IllegalStateException("Cannot load campus artwork: " + imageResource, exception);
        }
    }

    /** Returns the named sprite, failing loudly so a missing tile is never silently skipped. */
    BufferedImage get(String name) {
        BufferedImage sprite = sprites.get(name);
        if (sprite == null) throw new IllegalArgumentException("Unknown campus sprite: " + name);
        return sprite;
    }

    boolean has(String name) {
        return sprites.containsKey(name);
    }

    Set<String> names() {
        return Collections.unmodifiableSet(sprites.keySet());
    }
}
