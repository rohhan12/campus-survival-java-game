package campussurvival.model;

/**
 * Enumerates the types of cells that may appear on the campus game map.
 */
public enum CellType {

    /** Standard empty walkable cell. */
    EMPTY,

    /** Solid wall that cannot be entered. */
    WALL,

    /** Student starting position. */
    START,

    /** Graduation exit cell. */
    EXIT,

    /** Professor office barrier that cannot be entered. */
    PROFESSOR_OFFICE,

    /** Construction barrier that cannot be entered. */
    CONSTRUCTION
}

