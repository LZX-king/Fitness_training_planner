package com.fitnessplanner;

import com.fitnessplanner.model.UserProfile;
import com.fitnessplanner.ui.ConsoleIO;
import com.fitnessplanner.ui.ProfileSetupScreen;

import java.util.Optional;

/**
 * 程序入口。目前只跑到 FR-1.1（收集用户训练偏好），
 * 后续的计划匹配从下面的 profile 接着往下接。
 */
public class Main {

    public static void main(String[] args) {
        ConsoleIO io = new ConsoleIO();

        io.println("==========================================");
        io.println("   Fitness Training Planner  -  Group 7");
        io.println("==========================================");

        Optional<UserProfile> profile = new ProfileSetupScreen(io).run();

        if (profile.isEmpty()) {
            io.println();
            io.println("Goodbye.");
            return;
        }

        io.printHeading("Your training profile");
        io.println(profile.get().toSummary());
        io.println();
        io.println("Next step: matching training plans (FR-1.2).");
    }
}
