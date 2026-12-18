package campussurvival.model;

import java.util.List;

/**
 * Represents a moving enemy professor that chases the student
 * across the campus game board.
 */
public class Professor extends Character {
    private int chaseSpeed;
    private String name;

    /**
     * Creates a professor at the supplied starting position.
     *
     * @param startPosition initial board position
     * @param name professor display name
     */
    public Professor(Position startPosition, String name) {
        super(startPosition);
        this.name = name;
        this.chaseSpeed = 1;
    }

    /**
     * Returns the professor's chase speed.
     *
     * @return chase speed in cells per movement step
     */
    public int getChaseSpeed() {
        return chaseSpeed;
    }

    /**
     * Returns the professor's display name.
     *
     * @return professor name
     */
    public String getName() {
        return name;
    }

    /**
     * Chases the student using breadth-first search to find a shortest path
     * around walls and obstacles while avoiding cells occupied by other
     * professors.
     *
     * @param student student being chased
     * @param map active game map
     * @param otherProfessors professors whose occupied cells should be avoided
     */
    public void chase(
            Student student,
            GameMap map,
            List<Professor> otherProfessors) {

        if (student == null || map == null || position == null) {
            return;
        }

        Position studentPos = student.getPosition();

        if (this.position.equals(studentPos)) {
            return;
        }

        int rows = map.getRows();
        int cols = map.getCols();

        boolean[][] visited = new boolean[rows][cols];
        Position[][] parent = new Position[rows][cols];
        java.util.Queue<Position> queue = new java.util.LinkedList<>();

        // Prevent moving onto cells occupied by other professors
        if (otherProfessors != null) {
            for (Professor other : otherProfessors) {
                if (other != this && other.getPosition() != null) {
                    Position oPos = other.getPosition();

                    if (map.isValidPosition(oPos)) {
                        visited[oPos.getRow()][oPos.getCol()] = true;
                    }
                }
            }
        }

        // BFS starting at current professor position
        queue.add(this.position);
        visited[this.position.getRow()][this.position.getCol()] = true;

        Direction[] directions = {
                Direction.UP,
                Direction.DOWN,
                Direction.LEFT,
                Direction.RIGHT
        };

        boolean reachedStudent = false;

        Position bestAlternative = this.position;
        int closestDistance =
                getManhattanDistance(this.position, studentPos);

        while (!queue.isEmpty()) {
            Position curr = queue.poll();

            if (curr.equals(studentPos)) {
                reachedStudent = true;
                break;
            }

            int dist =
                    getManhattanDistance(curr, studentPos);

            if (dist < closestDistance) {
                closestDistance = dist;
                bestAlternative = curr;
            }

            for (Direction dir : directions) {
                Position next =
                        curr.translate(
                                dir.getDRow(),
                                dir.getDCol()
                        );

                int nr = next.getRow();
                int nc = next.getCol();

                if (!map.isValidRowCol(nr, nc)
                        || visited[nr][nc]) {

                    continue;
                }

                // Can step into a walkable cell or the student's current cell
                if (map.isWalkable(next)
                        || next.equals(studentPos)) {

                    visited[nr][nc] = true;
                    parent[nr][nc] = curr;
                    queue.add(next);
                }
            }
        }

        // Backtrack from target to find the first step from current position
        Position target =
                reachedStudent
                        ? studentPos
                        : bestAlternative;

        if (target.equals(this.position)) {
            return;
        }

        Position step = target;

        while (parent[step.getRow()][step.getCol()] != null
                && !parent[step.getRow()][step.getCol()]
                        .equals(this.position)) {

            step =
                    parent[step.getRow()][step.getCol()];
        }

        if (step != null
                && !step.equals(this.position)) {

            this.position = step;
        }
    }

    /**
     * Calculates the Manhattan distance between two grid positions.
     *
     * @param p1 first position
     * @param p2 second position
     * @return Manhattan distance between the two positions
     */
    private int getManhattanDistance(
            Position p1,
            Position p2) {

        return Math.abs(
                p1.getRow() - p2.getRow()
        )
                + Math.abs(
                p1.getCol() - p2.getCol()
        );
    }
}

