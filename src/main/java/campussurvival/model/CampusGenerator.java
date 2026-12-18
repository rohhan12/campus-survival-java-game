package campussurvival.model;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Loads the campus layout chosen by the run seed. */
public final class CampusGenerator {
    public static final int ROWS = 19;
    public static final int COLS = 29;
    private static final CampusLayout[] LAYOUTS = CampusLayout.values();

    private CampusGenerator() {
    }

    /** Chooses a fresh placement seed and excludes the previous layout during normal play. */
    static long nextSeed(Long previousSeed) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int count = LAYOUTS.length;
        int layout = random.nextInt(previousSeed == null ? count : count - 1);
        if (previousSeed != null && layout >= Math.floorMod(previousSeed, count)) {
            layout++;
        }
        // Keep the layout in the seed so a single value still reproduces a run's map and spawns.
        return random.nextLong(Long.MIN_VALUE / count, Long.MAX_VALUE / count) * count + layout;
    }

    /** Loads and validates one campus. The same seed always selects the same layout. */
    public static CampusPlan generate(long seed) {
        CampusLayout layout = LAYOUTS[Math.floorMod(seed, LAYOUTS.length)];
        char[][] tiles = layout.tiles();
        List<CampusPlan.Placed> buildings = new ArrayList<>();
        for (CampusBuilding type : CampusBuilding.values()) {
            Position topLeft = find(tiles, type.getSymbol());
            CampusPlan.Rect bounds = new CampusPlan.Rect(topLeft.getRow(), topLeft.getCol(),
                    type.getHeight(), type.getWidth());
            Position door = type.hasDoor() ? topLeft.translate(type.getHeight() - 1, type.getDoorCol()) : null;
            buildings.add(new CampusPlan.Placed(type, bounds, door));
        }
        Position gate = find(tiles, CampusPlan.GATE);
        Position fountain = find(tiles, CampusPlan.POOL);
        CampusPlan.Rect pool = new CampusPlan.Rect(fountain.getRow(), fountain.getCol(), 2, 4);
        CampusPlan.Rect courtyard = new CampusPlan.Rect(pool.row() - 2, pool.col() - 3, 6, 10);
        CampusPlan plan = new CampusPlan(seed, tiles, buildings, gate, courtyard, pool);
        List<String> problems = MapQuality.validate(plan);
        if (!problems.isEmpty()) {
            throw new IllegalStateException("Invalid campus " + layout + ": " + String.join(", ", problems));
        }
        return plan;
    }

    private static Position find(char[][] tiles, char symbol) {
        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                if (tiles[row][col] == symbol) {
                    return new Position(row, col);
                }
            }
        }
        throw new IllegalStateException("The campus layout is missing tile " + symbol);
    }
}
