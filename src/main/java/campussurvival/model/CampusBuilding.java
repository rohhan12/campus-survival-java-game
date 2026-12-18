package campussurvival.model;

/**
 * The five whole buildings on a generated campus.
 *
 * <p>The drawn building follows its tile footprint. Doors face south, in the
 * bottom row of the footprint.</p>
 */
public enum CampusBuilding {
    /** Teaching building with a glass entrance. Holds CMPT 120. */
    COMPUTING_SCIENCE('C', "Computing Science Building", "COMPUTING SCIENCE", "computing_science", 7, 4, 3),
    /** Teaching lab with a one-tile entrance. Holds CMPT 125. */
    COMPUTING_LAB('L', "Computing Lab", "COMPUTING LAB", "computing_lab", 5, 4, 2),
    /** Concrete colonnade above a courtyard pool. Holds CMPT 225. */
    ACADEMIC_QUADRANGLE('Q', "Academic Quadrangle (AQ)", "ACADEMIC QUADRANGLE", "academic_quadrangle", 9, 4, 4),
    /** Final destination; its door is the graduation exit. */
    GRADUATION_HALL('G', "Graduation Hall", "GRADUATION HALL", "graduation_hall", 5, 4, 2),
    /** Small shop with an awning and display window; it has no door. */
    BOOKSTORE('K', "Bookstore", "BOOKSTORE", "bookstore", 4, 2, -1);

    private final char symbol;
    private final String displayName;
    private final String signText;
    private final String sprite;
    private final int width;
    private final int height;
    private final int doorCol;

    CampusBuilding(char symbol, String displayName, String signText, String sprite,
            int width, int height, int doorCol) {
        this.symbol = symbol;
        this.displayName = displayName;
        this.signText = signText;
        this.sprite = sprite;
        this.width = width;
        this.height = height;
        this.doorCol = doorCol;
    }

    /** @return the character that marks this building's footprint in the campus plan */
    public char getSymbol() { return symbol; }

    /** @return the name shown in hints and the Course Record */
    public String getDisplayName() { return displayName; }

    /** @return the capitalised text for the building's sign */
    public String getSignText() { return signText; }

    /** @return the name of this building's sprite in the landmark atlas */
    public String getSprite() { return sprite; }

    /** @return footprint width in tiles */
    public int getWidth() { return width; }

    /** @return footprint height in tiles */
    public int getHeight() { return height; }

    /** @return door column inside the footprint, or -1 for a building without a door */
    public int getDoorCol() { return doorCol; }

    /** @return whether visitors can enter this building */
    public boolean hasDoor() { return doorCol >= 0; }

    /**
     * Finds the building that holds a course.
     *
     * @param courseCode catalogue code such as {@code CMPT 120}
     * @return the building, or null for an unknown code
     */
    public static CampusBuilding forCourse(String courseCode) {
        if (courseCode == null) {
            return null;
        }
        return switch (courseCode) {
            case "CMPT 120" -> COMPUTING_SCIENCE;
            case "CMPT 125" -> COMPUTING_LAB;
            case "CMPT 225" -> ACADEMIC_QUADRANGLE;
            default -> null;
        };
    }

    /**
     * Finds a building by the character used for its footprint.
     *
     * @param symbol plan character
     * @return the building, or null if the character is not a building
     */
    public static CampusBuilding forSymbol(char symbol) {
        for (CampusBuilding building : values()) {
            if (building.symbol == symbol) {
                return building;
            }
        }
        return null;
    }
}

