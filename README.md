# Campus Survival: Road to Graduation

A Java desktop game that turns the university journey into a playable maze. Navigate an SFU-inspired campus, collect credits, pass three core computing science courses, and avoid pursuing professors on your way to graduation.

## Screenshots

![Campus Survival main menu](screenshots/main-menu.png)

![Campus Survival gameplay](screenshots/gameplay.png)

## Features

- Five campus layouts with randomized item placement and reproducible seeds.
- Professor movement using breadth-first search (BFS) pathfinding.
- Three difficulty levels and prerequisite-based course progression.
- A full-campus view and a closer camera that follows the player.
- Local high scores, sound effects, pause/resume and a course record.
- Automated tests for gameplay rules, map validation, controller behavior and score persistence.

## Technology

| Area | Technology |
| --- | --- |
| Application | Java 17, Swing, AWT |
| Architecture | Model-View-Controller (MVC) |
| Build | Apache Maven |
| Testing | JUnit 5, JaCoCo |
| Artwork | Aseprite source files and packaged sprite sheets |

## Getting started

Install JDK 17 or newer and Apache Maven 3.6.3 or newer. From the repository directory, run:

```sh
mvn clean package
mvn exec:java
```

To launch the packaged application directly:

```sh
java -jar target/campus-survival-1.0-SNAPSHOT.jar
```

## How to play

Collect at least 120 credits and pass CMPT 120, CMPT 125 and CMPT 225 in prerequisite order. Enter the graduation exit to win. Professors and penalties add difficulty as you work toward the degree.

| Key | Action |
| --- | --- |
| WASD / Arrow keys | Move |
| E | Attempt a course at its station |
| C | Open course record |
| P | Pause / resume |
| V | Switch camera view |
| Escape | Cancel a course question |

## Project structure

```text
campus-survival/
├── assets/                   # Editable Aseprite artwork and palette
├── screenshots/              # Menu and gameplay previews
├── src/
│   ├── main/
│   │   ├── java/campussurvival/
│   │   │   ├── audio/         # Sound effects
│   │   │   ├── controller/    # Game flow and input
│   │   │   ├── model/         # Gameplay, maps and rules
│   │   │   └── ui/            # Swing interface and rendering
│   │   └── resources/         # Packaged artwork and audio
│   └── test/java/             # JUnit tests
├── pom.xml                    # Maven build configuration
└── README.md
```

## Testing

```sh
mvn test
mvn clean verify
```

The second command builds the application and generates a JaCoCo coverage report at `target/site/jacoco/index.html`. Swing controller tests require a desktop environment and may be skipped on headless systems.

## Credits

Originally developed as a team project by Group 13 for CMPT 276 at Simon Fraser University in Fall 2026.
