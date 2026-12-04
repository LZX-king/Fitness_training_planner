# Fitness Training Planner

Group 7's Assignment 2 Swing application, built on the Assignment 1 Java command-line project.

## Build and run

Install JDK 23 or a later compatible JDK and Maven. Open a terminal in this folder, where `pom.xml` is located, and run:

```text
mvn compile exec:java
```

The main class is `com.fitnessplanner.Main`; it opens the Swing GUI by default. Maven may download its standard plugins and dependencies on the first run. No account, API key, or database server is required.

Preset plans and exercises are included in `src/main/resources/data`. Run the program from the same folder each time to reopen its local database.

## Assignment 2 GUI and Derby storage

Run the Swing GUI from the project folder:

```text
mvn compile exec:java
```

The GUI creates an embedded Derby database in `data/planner-db`. On first launch, it imports the bundled preset plans and exercises from CSV; later launches read them from Derby. The selected plan, previously used plans, 0–5 star ratings and training records are stored in Derby. The original command-line application still uses its Assignment 1 file storage (`mvn compile exec:java '-Dexec.args=--cui'` in PowerShell).

The GUI's main flow is: view the current plan, training progress and today's exercise checklist on **Home**; in **Choose Plan**, complete the profile and click Search to open a separate list of suitable plans, then click one plan to open its full text and exercise thumbnail details; browse previously used plans from the profile page and switch back without losing sessions; record actual amounts in separate set fields under **Record Session**; filter or correct sessions in **History**; and browse all plans' sessions in **Calendar**. Saved sessions automatically check the matching exercises on Home for today's date. Manual checklist ticks are temporary within the running app and are not training records. The calendar compares distinct training days in the last 30 days with the preceding 30 days. **Diet Tips** contains general goal-based advice. **Creators** recommends YouTube channels, which open in the system's default browser.

Exercise images in Choose Plan are thumbnails from corresponding exercise videos indexed by the preset source IDs. They load over the Internet; exercises without a mapped video or a successful image request show an unavailable placeholder. The thumbnail mapping is stored in `src/main/resources/data/exercise_thumbnails.csv` and was derived from the [workout-database dataset](https://github.com/rthepen/workout-database).

Diet Tips uses the bundled Google Material Icons font for its themed cards. The font and codepoint list are in `src/main/resources/fonts`; its Apache 2.0 license is in `src/main/resources/licenses/material-design-icons-LICENSE`. These icons work offline.

Record Session offers an optional post-exercise feeling for each completed exercise. The four emoji images are bundled from [Twemoji](https://github.com/jdecked/twemoji) and work offline; attribution and the CC BY 4.0 license link are in `src/main/resources/licenses/twemoji-ATTRIBUTION.txt`. Saved feelings appear in History and can be changed when correcting a session. Older records without feelings remain readable.

Creators includes Chinese-language channels 周六野 Zoey and May Fit, plus the Cantonese channel GymBeginner 健身入門. Channel avatars load at runtime through the [unavatar YouTube endpoint](https://unavatar.io/docs) and are cached under the ignored local `data/avatar-cache` folder for later launches. If the Internet or avatar service is unavailable before a channel is cached, its card shows a letter or character badge. No channel avatar is bundled with the application.

After editing the bundled CSV files, explicitly refresh the Derby preset catalog from the project folder:

```text
mvn -Pimport-plans compile exec:java
```

This command replaces the preset catalog in one database transaction. Run it only after checking the CSV content. Existing user selections and training records are retained; their saved plan and exercise details are snapshots, so they may describe an older catalog version.
