package com.fitnessplanner.tools;

import com.fitnessplanner.repository.derby.DerbyPlanRepository;
import com.fitnessplanner.repository.file.CsvPlanRepository;

import java.nio.file.Path;

/** Developer maintenance command: explicitly replace Derby presets from bundled CSV. */
public final class ImportPlans {
    private ImportPlans() { }

    public static void main(String[] args) {
        if (args.length != 0) {
            throw new IllegalArgumentException("Usage: ImportPlans (no arguments)");
        }
        DerbyPlanRepository repository = new DerbyPlanRepository(Path.of("data", "planner-db"));
        repository.replaceFrom(new CsvPlanRepository());
        System.out.println("Imported " + repository.findAll().size() + " preset plans into Derby.");
    }
}
