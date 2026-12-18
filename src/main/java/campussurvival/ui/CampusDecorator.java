package campussurvival.ui;

import campussurvival.model.CampusBuilding;
import campussurvival.model.CampusPlan;
import campussurvival.model.GameMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Turns a generated {@link CampusPlan} into a scene: which sprite sits on every tile. It is pure logic with no Swing,
 * and it reads the same plan the collision grid is built from, so a drawn path is a walkable path, a building sprite
 * covers exactly its footprint and a doorway sits on the real door tile.
 *
 * <p>Ground comes first (main and secondary paving, plaza, lawn with edging beside paths), then the connected
 * hedge, low wall and planter runs, then whole buildings, then scenery sorted back to front. Pickups, course
 * markers and characters are drawn on top by the board.</p>
 */
final class CampusDecorator {
    private static final int MAX_HORIZONTAL_TREE_SPACING = 29;
    private static final int MAX_VERTICAL_TREE_SPACING = 33;
    static final int TREE_OVERHANG = 16;

    /** One sprite at a tile, moved by (dx, dy) pixels; lower order values are drawn first. */
    record Placement(String sprite, int row, int col, int dx, int dy, double order) { }

    /** A whole building drawn from the landmark sheet. */
    record Landmark(CampusBuilding type, int row, int col, int rows, int cols) {
        String sprite() {
            return type.getSprite();
        }
    }

    private CampusDecorator() {
    }

    /** The decorated campus. */
    static final class Scene {
        private final CampusPlan plan;
        private final List<Placement> barriers = new ArrayList<>();
        private final List<Placement> props = new ArrayList<>();
        private final List<Landmark> landmarks = new ArrayList<>();

        private Scene(CampusPlan plan) {
            this.plan = plan;
        }

        CampusPlan plan() {
            return plan;
        }

        int rows() {
            return plan.getRows();
        }

        int cols() {
            return plan.getCols();
        }

        char cell(int row, int col) {
            return plan.tile(row, col);
        }

        /** Whether a tile is drawn as paving (walkable ground, including the gate and every door). */
        boolean isPath(int row, int col) {
            return plan.isWalkable(row, col);
        }

        boolean isBorder(int row, int col) {
            return row == 0 || row == rows() - 1 || col == 0 || col == cols() - 1;
        }

        /** Name of the ground sprite under a tile. */
        String ground(int row, int col) {
            char symbol = cell(row, col);
            int variant = (row * 3 + col * 5) % 3;
            return switch (symbol) {
                case CampusPlan.SIDE -> "side" + variant;
                case CampusPlan.PLAZA -> "plaza" + (row + col) % 2;
                default -> isPath(row, col) ? "brick" + variant : "grass" + variant;
            };
        }

        /** Which sides of a lawn tile touch paving (north 8, south 4, west 2, east 1), or 0. */
        int rim(int row, int col) {
            if (isPath(row, col) || isBorder(row, col)) {
                return 0;
            }
            return (isPath(row - 1, col) ? 8 : 0) | (isPath(row + 1, col) ? 4 : 0)
                    | (isPath(row, col - 1) ? 2 : 0) | (isPath(row, col + 1) ? 1 : 0);
        }

        /** Hedge, wall and planter tiles, drawn over the lawn before the buildings. */
        List<Placement> barriers() {
            return Collections.unmodifiableList(barriers);
        }

        /** Scenery, already sorted back to front. */
        List<Placement> props() {
            return Collections.unmodifiableList(props);
        }

        /** Whole buildings. */
        List<Landmark> landmarks() {
            return Collections.unmodifiableList(landmarks);
        }

        /** Number of placed barrier tiles of a plan character. */
        int count(char symbol) {
            int total = 0;
            for (int row = 0; row < rows(); row++) {
                for (int col = 0; col < cols(); col++) {
                    if (cell(row, col) == symbol) {
                        total++;
                    }
                }
            }
            return total;
        }
    }

    static Scene decorate(GameMap map) {
        return decorate(map.getPlan());
    }

    static Scene decorate(CampusPlan plan) {
        Scene scene = new Scene(plan);
        for (CampusPlan.Placed placed : plan.getBuildings()) {
            CampusPlan.Rect box = placed.bounds();
            scene.landmarks.add(new Landmark(placed.type(), box.row(), box.col(), box.rows(), box.cols()));
        }
        for (int row = 1; row < plan.getRows() - 1; row++) {
            for (int col = 1; col < plan.getCols() - 1; col++) {
                char symbol = plan.tile(row, col);
                String barrier = switch (symbol) {
                    case CampusPlan.HEDGE -> "hedge";
                    case CampusPlan.WALL -> "wall";
                    case CampusPlan.PLANTER -> "planter";
                    default -> null;
                };
                if (barrier != null) {
                    scene.barriers.add(new Placement(barrier + runMask(plan, row, col, symbol), row, col, 0, 0, 0));
                    continue;
                }
                if (isFurniture(symbol)) {
                    // Furniture sits in a hedge run: draw the run underneath it.
                    int mask = runMask(plan, row, col, CampusPlan.HEDGE);
                    scene.barriers.add(new Placement("hedge" + mask, row, col, 0, 0, 0));
                }
                Placement prop = prop(symbol, row, col);
                if (prop != null) {
                    scene.props.add(prop);
                }
            }
        }
        forest(scene);
        scene.props.sort(Comparator.comparingDouble(Placement::order));
        return scene;
    }

    private static boolean isFurniture(char symbol) {
        return symbol == 'b' || symbol == 'l' || symbol == 'k';
    }

    /** North 8, south 4, west 2, east 1: neighbours that continue the same hedge, wall or planter run. */
    private static int runMask(CampusPlan plan, int row, int col, char symbol) {
        return (continues(plan, row - 1, col, symbol) ? 8 : 0) | (continues(plan, row + 1, col, symbol) ? 4 : 0)
                | (continues(plan, row, col - 1, symbol) ? 2 : 0) | (continues(plan, row, col + 1, symbol) ? 1 : 0);
    }

    private static boolean continues(CampusPlan plan, int row, int col, char symbol) {
        char other = plan.tile(row, col);
        return other == symbol || (symbol == CampusPlan.HEDGE && isFurniture(other));
    }

    private static Placement prop(char symbol, int row, int col) {
        boolean second = (row * 7 + col * 3) % 2 == 0;
        return switch (symbol) {
            case 'T' -> new Placement(second ? "tree_round" : "tree_round2", row, col, 0, -16, row + 0.5);
            case 'N' -> new Placement(second ? "tree_pine" : "tree_pine2", row, col, 0, -16, row + 0.5);
            case 'l' -> new Placement("lamp", row, col, 0, -16, row + 0.5);
            case 'i' -> new Placement("info_board", row, col, 0, -8, row + 0.5);
            case 's' -> new Placement("shrub", row, col, 0, 0, row + 0.45);
            case 'f' -> new Placement("flowerbed", row, col, 0, 0, row + 0.4);
            case 'b' -> new Placement("bench", row, col, 0, 0, row + 0.4);
            case 'k' -> new Placement("bike_rack", row, col, 0, 0, row + 0.4);
            default -> null;
        };
    }

    /** Join four evenly spaced tree runs at shared corner positions. */
    private static void forest(Scene scene) {
        int bottom = scene.rows() - 1;
        int right = scene.cols() - 1;
        int gate = scene.plan().getEntrance().getRow();
        treeRun(scene, 0, 0, 0, right);
        treeRun(scene, bottom, 0, bottom, right);
        treeRun(scene, 0, right, bottom, right);
        treeRun(scene, 0, 0, gate - 1, 0);
        treeRun(scene, gate + 1, 0, bottom, 0);
        // The canopy on the far side of the break sits behind the entrance sign.
        scene.props.add(new Placement("gate_start", gate, 0, 0, 0, scene.rows()));
    }

    private static void treeRun(Scene scene, int startRow, int startCol, int endRow, int endCol) {
        int cell = CampusScenePainter.CELL;
        int startY = treeTop(scene, startRow);
        int height = treeTop(scene, endRow) - startY;
        int width = (endCol - startCol) * cell;
        if (height + width == 0) {
            return;
        }
        boolean vertical = startCol == endCol;
        int spacing = vertical ? MAX_VERTICAL_TREE_SPACING : MAX_HORIZONTAL_TREE_SPACING;
        int segments = (height + width + spacing - 1) / spacing;
        // The horizontal runs already placed both trees where the sides meet.
        int first = vertical && startRow == 0 ? 1 : 0;
        int last = vertical && endRow == scene.rows() - 1 ? segments - 1 : segments;
        for (int i = first; i <= last; i++) {
            int y = startY + height * i / segments;
            int colPixel = startCol * cell + width * i / segments;
            String tree = treeSprite(i, segments);
            int row = (y + TREE_OVERHANG) / cell;
            scene.props.add(new Placement(tree, row, colPixel / cell,
                    colPixel % cell, y - row * cell, (double) y / cell));
        }
    }

    private static String treeSprite(int index, int lastIndex) {
        if (index == 0 || index == lastIndex) {
            return "tree_round";
        }
        if (index % 7 == 3) {
            return "tree_pine";
        }
        return index % 2 == 0 ? "tree_round2" : "tree_round";
    }

    private static int treeTop(Scene scene, int row) {
        int offset = row == scene.rows() - 1 ? 0 : -TREE_OVERHANG;
        return row * CampusScenePainter.CELL + offset;
    }
}
