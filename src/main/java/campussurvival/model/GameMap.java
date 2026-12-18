package campussurvival.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * The playable campus.
 *
 * <p>The layout comes from {@link CampusGenerator}: whole buildings, two-tile-wide paths, hedges, low
 * walls and planters. This class turns the layout into walkable and blocked cells and then places
 * credit pickups, penalties and professors on suitable path tiles. Every map is reproducible from
 * its seed, so a problem seen in play can be replayed exactly.</p>
 */
public class GameMap {

    /** Stable seed available when deterministic map generation is required. */
    public static final long DEFAULT_SEED = 276L;

    /** Number of regular course-credit rewards, including the three course doors. */
    private static final int REWARD_COUNT = 46;

    /** Number of professors placed on the map. */
    private static final int PROFESSOR_COUNT = 3;

    /** Number of failed-exam penalties. */
    private static final int FAILED_EXAM_COUNT = 3;

    /** Number of missed-deadline penalties. */
    private static final int MISSED_DEADLINE_COUNT = 3;

    /** Item-placement attempts on the selected layout. */
    private static final int MAX_PLACEMENT_ATTEMPTS = 12;

    private final Cell[][] grid;
    private final CampusPlan plan;
    private final long seed;
    private final Position entrancePosition;
    private final Position exitPosition;
    private final List<Position> rewardSpawns = new ArrayList<>();
    private final List<Position> failedExamSpawns = new ArrayList<>();
    private final List<Position> missedDeadlineSpawns = new ArrayList<>();
    private final List<Position> professorSpawns = new ArrayList<>();
    private boolean exitUnlocked;

    /** Creates a new campus from a random seed. */
    public GameMap() {
        this(CampusGenerator.nextSeed(null));
    }

    /**
     * Creates a campus from a seed; the same seed always gives the same campus and placements.
     *
     * @param seed seed for the layout and for item placement
     * @throws IllegalStateException if no valid campus could be built within the bounded number of tries
     */
    public GameMap(long seed) {
        this.seed = seed;
        plan = CampusGenerator.generate(seed);
        Random placement = new Random(seed ^ 0x9E3779B97F4A7C15L);
        if (!placeItems(plan, placement)) {
            throw new IllegalStateException("Unable to place items on a campus for seed " + seed + ".");
        }
        entrancePosition = plan.getEntrance();
        exitPosition = plan.getExit();
        grid = new Cell[plan.getRows()][plan.getCols()];
        for (int row = 0; row < grid.length; row++) {
            for (int col = 0; col < grid[row].length; col++) {
                char symbol = plan.tile(row, col);
                if (symbol == CampusPlan.GATE) {
                    grid[row][col] = new Cell(CellType.START, true);
                } else if (symbol == CampusPlan.EXIT) {
                    grid[row][col] = new Cell(CellType.EXIT, false);
                } else if (CampusPlan.isPath(symbol)) {
                    grid[row][col] = new Cell(CellType.EMPTY, true);
                } else {
                    grid[row][col] = new Cell(CellType.WALL, false);
                }
            }
        }
        exitUnlocked = false;
    }

    /** @return the seed that reproduces this campus and its placements */
    public long getSeed() {
        return seed;
    }

    /** @return the layout this map was built from */
    public CampusPlan getPlan() {
        return plan;
    }

    /**
     * Names the building that holds a course.
     *
     * @param courseCode catalogue code such as {@code CMPT 120}
     * @return the building's display name, or an empty string for an unknown code
     */
    public String getBuildingName(String courseCode) {
        CampusBuilding building = CampusBuilding.forCourse(courseCode);
        return building == null ? "" : building.getDisplayName();
    }

    private static boolean[][] passable(CampusPlan plan) {
        boolean[][] mask = new boolean[plan.getRows()][plan.getCols()];
        for (int row = 0; row < mask.length; row++) {
            for (int col = 0; col < mask[row].length; col++) {
                mask[row][col] = plan.isWalkable(row, col);
            }
        }
        return mask;
    }

    /**
     * Tiles that must stay free of penalties and professors: the three tiles in front of each door and the
     * floor of the next row and the two tiles inside the gate.
     */
    private static List<Position> aprons(CampusPlan plan) {
        List<Position> doors = new ArrayList<>(plan.getCourseDoors());
        doors.add(plan.getExit());
        List<Position> apron = new ArrayList<>();
        for (Position door : doors) {
            for (int dr = 1; dr <= 2; dr++) {
                for (int dc = -1; dc <= 1; dc++) {
                    Position tile = door.translate(dr, dc);
                    if (plan.isWalkable(tile.getRow(), tile.getCol())) {
                        apron.add(tile);
                    }
                }
            }
        }
        Position gate = plan.getEntrance();
        for (int dc = 1; dc <= 2; dc++) {
            apron.add(gate.translate(0, dc));
        }
        return apron;
    }

    /**
     * Places the three course doors first, then spreads credits and chooses penalty and professor tiles
     * that leave every route open.
     */
    private boolean placeItems(CampusPlan layout, Random random) {
        List<Position> doors = layout.getCourseDoors();
        Position gate = layout.getEntrance();
        Position firstStep = gate.translate(0, 1);
        Position exit = layout.getExit();
        boolean[][] mask = passable(layout);
        int[][] distance = MapQuality.distancesFrom(mask, gate);
        List<Position> leaves = new ArrayList<>(doors);
        leaves.add(exit);
        List<Position> apron = aprons(layout);
        List<Position> keepClear = new ArrayList<>(leaves);
        keepClear.add(firstStep);
        List<Position> hazardCells = new ArrayList<>();
        List<Position> rewardCells = new ArrayList<>();
        for (int row = 1; row < layout.getRows() - 1; row++) {
            for (int col = 1; col < layout.getCols() - 1; col++) {
                Position cell = new Position(row, col);
                if (!mask[row][col] || keepClear.contains(cell) || distance[row][col] < 0) {
                    continue;
                }
                rewardCells.add(cell);
                if (!apron.contains(cell)) {
                    hazardCells.add(cell);
                }
            }
        }
        if (rewardCells.size() < PROFESSOR_COUNT + FAILED_EXAM_COUNT + MISSED_DEADLINE_COUNT + REWARD_COUNT) {
            return false;
        }
        for (int attempt = 0; attempt < MAX_PLACEMENT_ATTEMPTS; attempt++) {
            clearSpawnLists();
            Collections.shuffle(hazardCells, random);
            boolean[][] floor = passable(layout);
            for (Position leaf : leaves) {
                floor[leaf.getRow()][leaf.getCol()] = false;
            }
            CampusRoutes routes = new CampusRoutes(floor, firstStep);
            List<Position> hazards = new ArrayList<>();
            if (!placeHazards(hazardCells, routes, hazards, professorSpawns, PROFESSOR_COUNT, distance,
                            MapQuality.MIN_PROFESSOR_DISTANCE)
                    || !placeHazards(hazardCells, routes, hazards, failedExamSpawns, FAILED_EXAM_COUNT, distance, 0)
                    || !placeHazards(hazardCells, routes, hazards, missedDeadlineSpawns,
                            MISSED_DEADLINE_COUNT, distance, 0)) {
                continue;
            }
            List<Position> pool = new ArrayList<>(rewardCells);
            pool.removeAll(hazards);
            // Keep the tiles in front of each doorway clear so the course marker and prompt stay readable.
            pool.removeAll(apron);
            List<Position> occupied = new ArrayList<>(hazards);
            occupied.addAll(doors);
            rewardSpawns.addAll(doors);
            rewardSpawns.addAll(spreadPositions(layout, pool, occupied, REWARD_COUNT - doors.size()));
            return true;
        }
        return false;
    }

    private void clearSpawnLists() {
        rewardSpawns.clear();
        failedExamSpawns.clear();
        missedDeadlineSpawns.clear();
        professorSpawns.clear();
    }

    private List<Position> spreadPositions(CampusPlan layout, List<Position> available, List<Position> occupied,
            int count) {
        int rows = layout.getRows();
        int cols = layout.getCols();
        List<Position> selected = new ArrayList<>(count);
        int distanceLimit = 6;
        int sectorWeight = distanceLimit + 1;
        int[][] sectorCounts = new int[3][3];
        int[][] spacing = new int[rows][cols];
        for (Position cell : available) {
            spacing[cell.getRow()][cell.getCol()] = distanceLimit;
        }
        for (Position cell : occupied) {
            updateSpacing(available, spacing, cell);
        }
        for (int i = 0; i < count; i++) {
            Position best = null;
            int bestScore = Integer.MIN_VALUE;
            for (Position cell : available) {
                int row = cell.getRow();
                int col = cell.getCol();
                int distance = spacing[row][col];
                int sectorCount = sectorCounts[row * 3 / rows][col * 3 / cols];
                // Prefer a clear tile first, then a sector with fewer placements.
                int score = distance - sectorWeight * sectorCount;
                if (distance <= 1) {
                    score -= sectorWeight * count;
                }
                if (score > bestScore) {
                    best = cell;
                    bestScore = score;
                }
            }
            selected.add(best);
            available.remove(best);
            sectorCounts[best.getRow() * 3 / rows][best.getCol() * 3 / cols]++;
            updateSpacing(available, spacing, best);
        }
        return selected;
    }

    private void updateSpacing(List<Position> available, int[][] spacing, Position occupied) {
        for (Position cell : available) {
            int row = cell.getRow();
            int col = cell.getCol();
            int distance = Math.abs(row - occupied.getRow()) + Math.abs(col - occupied.getCol());
            spacing[row][col] = Math.min(spacing[row][col], distance);
        }
    }

    private boolean placeHazards(List<Position> available, CampusRoutes routes, List<Position> hazards,
            List<Position> spawns, int count, int[][] distance, int minimumDistance) {
        for (Position tile : available) {
            if (distance[tile.getRow()][tile.getCol()] < minimumDistance || touchesHazard(tile, hazards)) {
                continue;
            }
            if (routes.reserveHazard(tile)) {
                hazards.add(tile);
                spawns.add(tile);
                if (spawns.size() == count) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean touchesHazard(Position tile, List<Position> hazards) {
        for (Position hazard : hazards) {
            int distance = Math.abs(tile.getRow() - hazard.getRow()) + Math.abs(tile.getCol() - hazard.getCol());
            if (distance <= 1) {
                return true;
            }
        }
        return false;
    }

    private static List<Position> copyOf(List<Position> positions) {
        return positions.stream().map(position -> new Position(position.getRow(), position.getCol())).toList();
    }

    /** @return credit pickup tiles; the first three are the course doors */
    public List<Position> getRewardSpawns() { return copyOf(rewardSpawns); }

    /** @return failed-exam tiles */
    public List<Position> getFailedExamSpawns() { return copyOf(failedExamSpawns); }

    /** @return missed-deadline tiles */
    public List<Position> getMissedDeadlineSpawns() { return copyOf(missedDeadlineSpawns); }

    /** @return professor starting tiles */
    public List<Position> getProfessorSpawns() { return copyOf(professorSpawns); }

    /** @return number of rows */
    public int getRows() { return plan.getRows(); }

    /** @return number of columns */
    public int getCols() { return plan.getCols(); }

    /** @return the entrance gate on the left edge */
    public Position getEntrancePosition() { return new Position(entrancePosition.getRow(), entrancePosition.getCol()); }

    /** @return the Graduation Hall door */
    public Position getExitPosition() { return new Position(exitPosition.getRow(), exitPosition.getCol()); }

    /** @return the walkable tile in front of the Graduation Hall door */
    public Position getExitApproach() { return exitPosition.translate(1, 0); }

    /** @return whether the graduation exit is currently unlocked */
    public boolean isExitUnlocked() { return exitUnlocked; }

    /**
     * Locks or unlocks the Graduation Hall door.
     *
     * @param unlocked true to open the door
     */
    public void setExitUnlocked(boolean unlocked) {
        exitUnlocked = unlocked;
        grid[exitPosition.getRow()][exitPosition.getCol()].setWalkable(unlocked);
    }

    /**
     * @param row row to test
     * @param col column to test
     * @return whether the coordinates lie on the map
     */
    public boolean isValidRowCol(int row, int col) {
        return row >= 0 && row < getRows() && col >= 0 && col < getCols();
    }

    /**
     * @param position position to test
     * @return whether the position lies on the map
     */
    public boolean isValidPosition(Position position) {
        return position != null && isValidRowCol(position.getRow(), position.getCol());
    }

    /**
     * @param position tile position
     * @return the cell, or null off the map
     */
    public Cell getCell(Position position) {
        if (!isValidPosition(position)) {
            return null;
        }
        return grid[position.getRow()][position.getCol()];
    }

    /**
     * @param position tile position
     * @return whether a character can stand on the tile now
     */
    public boolean isWalkable(Position position) {
        Cell cell = getCell(position);
        return cell != null && cell.isWalkable();
    }
}
