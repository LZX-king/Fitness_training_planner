# Fitness Training Planner

Assignment 1 Java command-line application for Group 7.

## Build and run

Install JDK 23 or a later compatible JDK and Maven. Open a terminal in this folder, where `pom.xml` is located, and run:

```text
mvn compile exec:java
```

The main class is `com.fitnessplanner.Main`. Maven may download its standard plugins and dependencies on the first run. No account, API key, or database service is required.

Preset plans and exercises are included in `src/main/resources/data`. The program creates a `data` folder relative to the working directory to save the selected plan and training sessions. Run the program from the same folder to load those records on the next launch.
