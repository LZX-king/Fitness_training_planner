# Fitness Training Planner

Assignment 1 Java command-line application for Group 7.

## Build and run

Install JDK 23 or a later compatible JDK and Maven. Open a terminal in this folder, where `pom.xml` is located, and run:

```text
mvn compile exec:java
```

The main class is `com.fitnessplanner.Main`. Maven may download its standard plugins and dependencies on the first run. No account, API key, or database service is required.

Preset plans and exercises are included in `src/main/resources/data`. The program creates a `data` folder relative to the working directory to save the selected plan and training sessions. Run the program from the same folder to load those records on the next launch.

## Assignment 2 GUI and Derby storage

Run the Swing GUI from the project folder:

```text
mvn compile exec:java
```

The GUI creates an embedded Derby database in `data/planner-db`. On first launch, it imports the bundled preset plans and exercises from CSV; later launches read them from Derby. The selected plan and training records are also stored in Derby. The original command-line application still uses its Assignment 1 file storage.

After editing the bundled CSV files, explicitly refresh the Derby preset catalog from the project folder:

```text
mvn -Pimport-plans compile exec:java
```

This command replaces the preset catalog in one database transaction. Run it only after checking the CSV content. Existing user selections and training records are retained; their saved plan and exercise details are snapshots, so they may describe an older catalog version.
