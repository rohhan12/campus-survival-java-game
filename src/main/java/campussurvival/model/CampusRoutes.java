package campussurvival.model;

import java.util.Arrays;

/** Checks that campus paths remain connected as hazards are placed. */
final class CampusRoutes {
    private static final int[][] STEPS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private final boolean[][] floor;
    private final int cols;
    private final int start;
    private final int[] visitOrder;
    private int reached;
    private int bottleneck;

    CampusRoutes(boolean[][] floor, Position entranceApproach) {
        this.floor = floor;
        cols = floor[0].length;
        start = index(entranceApproach.getRow(), entranceApproach.getCol());
        visitOrder = new int[floor.length * cols];
    }

    /** @return whether every floor tile is connected and no single tile is a bottleneck */
    boolean isBiconnected() {
        return scan() && bottleneck < 0;
    }

    /** Tests and, if safe, reserves a tile the player can avoid during the run. */
    boolean reserveHazard(Position position) {
        int row = position.getRow();
        int col = position.getCol();
        if (!floor[row][col]) {
            return false;
        }
        floor[row][col] = false;
        if (scan() && bottleneck < 0) {
            return true;
        }
        floor[row][col] = true;
        return false;
    }

    private boolean scan() {
        Arrays.fill(visitOrder, 0);
        reached = 0;
        bottleneck = -1;
        if (!isFloor(start)) {
            return false;
        }
        visit(start, -1);
        int total = 0;
        for (int row = 1; row < floor.length - 1; row++) {
            for (int col = 1; col < cols - 1; col++) {
                if (floor[row][col]) {
                    total++;
                }
            }
        }
        return reached >= 3 && reached == total;
    }

    /**
     * Finds an articulation point. If a branch cannot reach an earlier tile
     * without coming back through this tile, this tile cuts off the branch.
     */
    private int visit(int cell, int parent) {
        int firstVisit = ++reached;
        visitOrder[cell] = firstVisit;
        int earliestReachable = firstVisit;
        int branches = 0;
        for (int[] step : STEPS) {
            int next = neighbour(cell, step);
            if (next < 0 || next == parent || !isFloor(next)) {
                continue;
            }
            if (visitOrder[next] > 0) {
                earliestReachable = Math.min(earliestReachable, visitOrder[next]);
            } else {
                branches++;
                int earliestInBranch = visit(next, cell);
                earliestReachable = Math.min(earliestReachable, earliestInBranch);
                if (parent >= 0 && earliestInBranch >= firstVisit && bottleneck < 0) {
                    bottleneck = cell;
                }
            }
        }
        if (parent < 0 && branches > 1 && bottleneck < 0) {
            bottleneck = cell;
        }
        return earliestReachable;
    }

    private int neighbour(int cell, int[] step) {
        int row = cell / cols + step[0];
        int col = cell % cols + step[1];
        if (row <= 0 || row >= floor.length - 1 || col <= 0 || col >= cols - 1) {
            return -1;
        }
        return index(row, col);
    }

    private boolean isFloor(int cell) {
        return floor[cell / cols][cell % cols];
    }

    private int index(int row, int col) {
        return row * cols + col;
    }
}
