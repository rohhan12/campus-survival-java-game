package campussurvival.model;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;

/**
 * Measures a generated campus and decides whether it is acceptable.
 *
 * <p>{@link CampusGenerator} validates the selected layout before a run starts.
 * The checks cover reachability (every course door, the exit
 * approach), routes (a clear wide route from the gate to CMPT 120, alternate routes around any
 * single blocked tile), maze character (limited open paving, mostly two-tile-wide paths, at least
 * one one-tile shortcut) and door approaches with room to turn away.</p>
 */
public final class MapQuality {
    /** Smallest share of interior tiles that may be walkable, in percent. */
    public static final double MIN_WALKABLE_PERCENT = 55.0;
    /** Largest share of interior tiles that may be walkable, in percent. */
    public static final double MAX_WALKABLE_PERCENT = 63.0;
    /** Smallest share of paving that must sit inside a 2 x 2 walkable block. */
    public static final double MIN_WIDE_SHARE = 0.85;
    /** Largest fully paved square allowed, in tiles per side. */
    public static final int MAX_OPEN_SQUARE = 4;
    /** Longest wide-paving route from the gate to the CMPT 120 approach, in steps. */
    public static final int MAX_ROUTE_TO_COURSE_120 = 24;
    /** Shortest walk from the gate to the Graduation Hall door, in steps. */
    public static final int MIN_GATE_TO_EXIT_STEPS = 18;
    /** Fewest one-tile shortcuts a campus must offer. */
    public static final int MIN_SHORTCUTS = 1;
    /** Smallest walking distance between the entrance and a professor spawn. */
    public static final int MIN_PROFESSOR_DISTANCE = 12;
    /** Fewest steps allowed between two door approaches. */
    public static final int MIN_APPROACH_SPACING = 4;

    private static final int[][] STEPS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private MapQuality() {
    }

    /**
     * Measurements of one campus.
     *
     * @param walkablePercent share of interior tiles that are walkable, 0 to 100
     * @param wideShare share of paving inside a fully walkable 2 x 2 block, 0 to 1
     * @param largestOpenSquare side of the largest fully walkable square
     * @param gateToCourse120 shortest walk from the gate to the CMPT 120 door
     * @param wideRouteToCourse120 shortest walk to the CMPT 120 approach using only wide paving, or -1
     * @param gateToExit shortest walk from the gate to the Graduation Hall door
     * @param shortcuts number of separate one-tile-wide passages
     * @param worstDetour most extra steps a route to a door or the exit needs when one tile on it is
     *                    blocked, or -1 if blocking a tile cuts a door off
     */
    public record Metrics(
            double walkablePercent,
            double wideShare,
            int largestOpenSquare,
            int gateToCourse120,
            int wideRouteToCourse120,
            int gateToExit,
            int shortcuts,
            int worstDetour) {
    }

    /**
     * Measures a campus.
     *
     * @param plan campus to measure
     * @return the measurements
     */
    public static Metrics measure(CampusPlan plan) {
        int rows = plan.getRows();
        int cols = plan.getCols();
        boolean[][] floor = floor(plan);
        boolean[][] wide = wide(floor);
        int interior = 0;
        int walkable = 0;
        int paving = 0;
        int paved = 0;
        for (int row = 1; row < rows - 1; row++) {
            for (int col = 1; col < cols - 1; col++) {
                interior++;
                if (plan.isWalkable(row, col)) {
                    walkable++;
                }
                if (floor[row][col]) {
                    paving++;
                    if (wide[row][col]) {
                        paved++;
                    }
                }
            }
        }
        Position gate = plan.getEntrance();
        boolean[][] all = new boolean[rows][cols];
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                all[row][col] = plan.isWalkable(row, col);
            }
        }
        int[][] fromGate = distancesFrom(all, gate);
        Position door120 = plan.getCourseDoors().get(0);
        boolean[][] wideRoute = new boolean[rows][cols];
        for (int row = 0; row < rows; row++) {
            wideRoute[row] = wide[row].clone();
        }
        wideRoute[gate.getRow()][gate.getCol()] = true;
        Position approach120 = plan.getCourseApproaches().get(0);
        int wideSteps = distancesFrom(wideRoute, gate)[approach120.getRow()][approach120.getCol()];
        return new Metrics(
                100.0 * walkable / interior,
                paving == 0 ? 0 : (double) paved / paving,
                largestSquare(floor),
                fromGate[door120.getRow()][door120.getCol()],
                wideSteps,
                fromGate[plan.getExit().getRow()][plan.getExit().getCol()],
                countShortcuts(floor, wide),
                worstDetour(plan, floor));
    }

    /**
     * Checks a campus against every quality rule.
     *
     * @param plan campus to check
     * @return one message per broken rule; empty when the campus is acceptable
     */
    public static List<String> validate(CampusPlan plan) {
        List<String> problems = new ArrayList<>();
        int rows = plan.getRows();
        int cols = plan.getCols();
        boolean[][] all = new boolean[rows][cols];
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                all[row][col] = plan.isWalkable(row, col);
            }
        }
        int[][] fromGate = distancesFrom(all, plan.getEntrance());
        List<Position> doors = plan.getCourseDoors();
        for (int i = 0; i < doors.size(); i++) {
            Position door = doors.get(i);
            if (fromGate[door.getRow()][door.getCol()] < 0) {
                problems.add("CMPT door " + (i + 1) + " is unreachable");
            }
        }
        Position exitApproach = plan.getExitApproach();
        if (fromGate[exitApproach.getRow()][exitApproach.getCol()] < 0) {
            problems.add("Exit approach is unreachable");
        }
        if (!problems.isEmpty()) {
            return problems;
        }
        Metrics metrics = measure(plan);
        if (metrics.walkablePercent() < MIN_WALKABLE_PERCENT) {
            problems.add("Walkable share too low");
        }
        if (metrics.walkablePercent() > MAX_WALKABLE_PERCENT) {
            problems.add("Walkable share too high");
        }
        if (metrics.wideShare() < MIN_WIDE_SHARE) {
            problems.add("Too little two-tile-wide paving");
        }
        if (metrics.largestOpenSquare() > MAX_OPEN_SQUARE) {
            problems.add("Open paved square of " + metrics.largestOpenSquare() + " tiles");
        }
        if (metrics.wideRouteToCourse120() < 0) {
            problems.add("No wide route from the gate to CMPT 120");
        } else if (metrics.wideRouteToCourse120() > MAX_ROUTE_TO_COURSE_120) {
            problems.add("Route from the gate to CMPT 120 is " + metrics.wideRouteToCourse120()
                    + " steps on wide paving");
        }
        if (metrics.gateToExit() < MIN_GATE_TO_EXIT_STEPS) {
            problems.add("Exit is only " + metrics.gateToExit() + " steps from the gate");
        }
        if (metrics.shortcuts() < MIN_SHORTCUTS) {
            problems.add("No one-tile shortcut");
        }
        boolean[][] floor = floor(plan);
        boolean[][] wide = wide(floor);
        List<Position> approaches = new ArrayList<>(plan.getCourseApproaches());
        approaches.add(exitApproach);
        for (int i = 0; i < approaches.size(); i++) {
            Position approach = approaches.get(i);
            if (!wide[approach.getRow()][approach.getCol()]) {
                problems.add("Door " + (i + 1) + " approach has no room to turn away");
            }
            for (int j = i + 1; j < approaches.size(); j++) {
                Position other = approaches.get(j);
                if (Math.abs(approach.getRow() - other.getRow()) + Math.abs(approach.getCol() - other.getCol())
                        < MIN_APPROACH_SPACING) {
                    problems.add("Two door approaches are within " + MIN_APPROACH_SPACING + " tiles");
                }
            }
        }
        if (!new CampusRoutes(floor, plan.getEntrance().translate(0, 1)).isBiconnected()) {
            problems.add("Blocking one tile can split the campus");
        } else if (metrics.worstDetour() < 0) {
            problems.add("Blocking one tile on a route cuts a door off");
        }
        return problems;
    }

    /**
     * Paving a character can stand on, with the doors, exit, gate and border left out.
     */
    static boolean[][] floor(CampusPlan plan) {
        boolean[][] floor = new boolean[plan.getRows()][plan.getCols()];
        for (int row = 1; row < plan.getRows() - 1; row++) {
            for (int col = 1; col < plan.getCols() - 1; col++) {
                char symbol = plan.tile(row, col);
                floor[row][col] = CampusPlan.isPath(symbol) && symbol != CampusPlan.EXIT
                        && !CampusPlan.isCourseDoor(symbol)
                        && symbol != CampusPlan.GATE;
            }
        }
        return floor;
    }

    private static boolean[][] wide(boolean[][] floor) {
        int rows = floor.length;
        int cols = floor[0].length;
        boolean[][] wide = new boolean[rows][cols];
        for (int row = 0; row + 1 < rows; row++) {
            for (int col = 0; col + 1 < cols; col++) {
                if (floor[row][col] && floor[row + 1][col] && floor[row][col + 1] && floor[row + 1][col + 1]) {
                    wide[row][col] = true;
                    wide[row + 1][col] = true;
                    wide[row][col + 1] = true;
                    wide[row + 1][col + 1] = true;
                }
            }
        }
        return wide;
    }

    private static int largestSquare(boolean[][] floor) {
        int rows = floor.length;
        int cols = floor[0].length;
        int[][] side = new int[rows][cols];
        int best = 0;
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                if (!floor[row][col]) {
                    continue;
                }
                side[row][col] = row == 0 || col == 0 ? 1
                        : 1 + Math.min(side[row - 1][col], Math.min(side[row][col - 1], side[row - 1][col - 1]));
                best = Math.max(best, side[row][col]);
            }
        }
        return best;
    }

    private static int countShortcuts(boolean[][] floor, boolean[][] wide) {
        int rows = floor.length;
        int cols = floor[0].length;
        boolean[][] seen = new boolean[rows][cols];
        int groups = 0;
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                if (!floor[row][col] || wide[row][col] || seen[row][col]) {
                    continue;
                }
                groups++;
                Deque<int[]> stack = new ArrayDeque<>();
                stack.push(new int[] {row, col});
                seen[row][col] = true;
                while (!stack.isEmpty()) {
                    int[] at = stack.pop();
                    for (int[] step : STEPS) {
                        int nr = at[0] + step[0];
                        int nc = at[1] + step[1];
                        if (nr >= 0 && nr < rows && nc >= 0 && nc < cols && floor[nr][nc] && !wide[nr][nc]
                                && !seen[nr][nc]) {
                            seen[nr][nc] = true;
                            stack.push(new int[] {nr, nc});
                        }
                    }
                }
            }
        }
        return groups;
    }

    /** Blocks each tile of the shortest route to every door in turn and reports the worst detour. */
    private static int worstDetour(CampusPlan plan, boolean[][] floor) {
        Position gate = plan.getEntrance();
        Position firstStep = gate.translate(0, 1);
        boolean[][] mask = new boolean[floor.length][];
        for (int row = 0; row < floor.length; row++) {
            mask[row] = floor[row].clone();
        }
        mask[gate.getRow()][gate.getCol()] = true;
        List<Position> targets = new ArrayList<>(plan.getCourseApproaches());
        targets.add(plan.getExitApproach());
        int worst = 0;
        for (Position target : targets) {
            int base = distancesFrom(mask, gate)[target.getRow()][target.getCol()];
            if (base < 0) {
                return -1;
            }
            for (Position tile : route(mask, gate, target)) {
                if (tile.equals(gate) || tile.equals(firstStep) || tile.equals(target)) {
                    continue;
                }
                mask[tile.getRow()][tile.getCol()] = false;
                int around = distancesFrom(mask, gate)[target.getRow()][target.getCol()];
                mask[tile.getRow()][tile.getCol()] = true;
                if (around < 0) {
                    return -1;
                }
                worst = Math.max(worst, around - base);
            }
        }
        return worst;
    }

    private static List<Position> route(boolean[][] mask, Position from, Position to) {
        int cols = mask[0].length;
        int[] previous = new int[mask.length * cols];
        Arrays.fill(previous, -2);
        Deque<Position> queue = new ArrayDeque<>();
        queue.add(from);
        previous[from.getRow() * cols + from.getCol()] = -1;
        while (!queue.isEmpty() && previous[to.getRow() * cols + to.getCol()] == -2) {
            Position at = queue.poll();
            for (int[] step : STEPS) {
                int row = at.getRow() + step[0];
                int col = at.getCol() + step[1];
                if (isPassable(mask, row, col) && previous[row * cols + col] == -2) {
                    previous[row * cols + col] = at.getRow() * cols + at.getCol();
                    queue.add(new Position(row, col));
                }
            }
        }
        List<Position> tiles = new ArrayList<>();
        for (int at = to.getRow() * cols + to.getCol(); at >= 0 && previous[at] != -2; at = previous[at]) {
            tiles.add(new Position(at / cols, at % cols));
        }
        return tiles;
    }

    /**
     * Computes walking distances from a start tile with breadth-first search.
     *
     * @param passable true for every tile a character can stand on
     * @param start start position
     * @return steps from the start to each tile, or -1 if unreachable
     */
    public static int[][] distancesFrom(boolean[][] passable, Position start) {
        int rows = passable.length;
        int cols = passable[0].length;
        int[][] distance = new int[rows][cols];
        for (int[] line : distance) {
            Arrays.fill(line, -1);
        }
        if (!isPassable(passable, start.getRow(), start.getCol())) {
            return distance;
        }
        Deque<int[]> queue = new ArrayDeque<>();
        distance[start.getRow()][start.getCol()] = 0;
        queue.add(new int[] {start.getRow(), start.getCol()});
        while (!queue.isEmpty()) {
            int[] current = queue.poll();
            for (int[] step : STEPS) {
                int row = current[0] + step[0];
                int col = current[1] + step[1];
                if (isPassable(passable, row, col) && distance[row][col] < 0) {
                    distance[row][col] = distance[current[0]][current[1]] + 1;
                    queue.add(new int[] {row, col});
                }
            }
        }
        return distance;
    }

    private static boolean isPassable(boolean[][] passable, int row, int col) {
        return row >= 0 && row < passable.length && col >= 0 && col < passable[0].length && passable[row][col];
    }
}
