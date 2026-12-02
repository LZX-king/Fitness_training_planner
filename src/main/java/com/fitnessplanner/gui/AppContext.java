package com.fitnessplanner.gui;

import com.fitnessplanner.exception.PlanDataException;
import com.fitnessplanner.repository.PlanRepository;
import com.fitnessplanner.repository.PlanSelectionStore;
import com.fitnessplanner.repository.ProfileStore;
import com.fitnessplanner.repository.TrainingSessionStore;
import com.fitnessplanner.repository.UsedPlanStore;
import com.fitnessplanner.repository.file.CsvPlanRepository;
import com.fitnessplanner.repository.file.FileProfileStore;
import com.fitnessplanner.repository.derby.DerbyPlanSelectionStore;
import com.fitnessplanner.repository.derby.DerbyTrainingSessionStore;
import com.fitnessplanner.repository.derby.DerbyPlanRepository;
import com.fitnessplanner.repository.derby.DerbyUsedPlanStore;
import com.fitnessplanner.service.BodyMetricsAdvisor;
import com.fitnessplanner.service.DietTipProvider;
import com.fitnessplanner.service.PlanMatcher;
import com.fitnessplanner.service.TrainingLogService;
import com.fitnessplanner.service.TrainingFeedbackService;
import com.fitnessplanner.service.TrainingResourceAdvisor;

import java.nio.file.Path;

/**
 * GUI 的装配点，通过仓库接口把具体存取实现交给服务与界面。
 */
public final class AppContext {

    private final PlanRepository planRepository;
    private final PlanSelectionStore selectionStore;
    private final TrainingSessionStore sessionStore;
    private final ProfileStore profileStore;
    private final UsedPlanStore usedPlanStore;
    private final PlanMatcher planMatcher;
    private final BodyMetricsAdvisor bodyMetricsAdvisor;
    private final TrainingLogService logService;
    private final TrainingFeedbackService feedbackService;
    private final DietTipProvider dietTipProvider;
    private final TrainingResourceAdvisor resourceAdvisor;

    private AppContext(PlanRepository planRepository,
                       PlanSelectionStore selectionStore,
                       TrainingSessionStore sessionStore,
                       ProfileStore profileStore,
                       UsedPlanStore usedPlanStore,
                       PlanMatcher planMatcher,
                       BodyMetricsAdvisor bodyMetricsAdvisor,
                       TrainingLogService logService,
                       TrainingFeedbackService feedbackService,
                       DietTipProvider dietTipProvider,
                       TrainingResourceAdvisor resourceAdvisor) {
        this.planRepository = planRepository;
        this.selectionStore = selectionStore;
        this.sessionStore = sessionStore;
        this.profileStore = profileStore;
        this.usedPlanStore = usedPlanStore;
        this.planMatcher = planMatcher;
        this.bodyMetricsAdvisor = bodyMetricsAdvisor;
        this.logService = logService;
        this.feedbackService = feedbackService;
        this.dietTipProvider = dietTipProvider;
        this.resourceAdvisor = resourceAdvisor;
    }

    /** First launch seeds Derby from bundled CSV; subsequent launches read Derby. */
    public static AppContext createDefault() throws PlanDataException {
        Path database = Path.of("data", "planner-db");
        DerbyPlanRepository planRepository = new DerbyPlanRepository(database);
        if (planRepository.findAll().isEmpty()) {
            planRepository.importIfEmpty(new CsvPlanRepository());
        }
        DerbyPlanSelectionStore selectionStore = new DerbyPlanSelectionStore(database);
        DerbyTrainingSessionStore sessionStore = new DerbyTrainingSessionStore(database);
        DerbyUsedPlanStore usedPlanStore = new DerbyUsedPlanStore(database);
        return of(planRepository, selectionStore, sessionStore,
                new FileProfileStore(), usedPlanStore);
    }

    /**
     * 用调用方提供的仓库实现装配。
     * <p>
     * 便于测试注入内存实现，也是 Project 2 接 Derby 时的替换点。
     */
    public static AppContext of(PlanRepository planRepository,
                                PlanSelectionStore selectionStore,
                                TrainingSessionStore sessionStore,
                                ProfileStore profileStore,
                                UsedPlanStore usedPlanStore) {
        return new AppContext(
                planRepository,
                selectionStore,
                sessionStore,
                profileStore,
                usedPlanStore,
                new PlanMatcher(planRepository),
                new BodyMetricsAdvisor(),
                new TrainingLogService(planRepository, selectionStore, sessionStore),
                new TrainingFeedbackService(),
                new DietTipProvider(),
                new TrainingResourceAdvisor());
    }

    public PlanRepository getPlanRepository() {
        return planRepository;
    }

    public PlanSelectionStore getSelectionStore() {
        return selectionStore;
    }

    public TrainingSessionStore getSessionStore() {
        return sessionStore;
    }

    public ProfileStore getProfileStore() {
        return profileStore;
    }

    public UsedPlanStore getUsedPlanStore() {
        return usedPlanStore;
    }

    public PlanMatcher getPlanMatcher() {
        return planMatcher;
    }

    public BodyMetricsAdvisor getBodyMetricsAdvisor() {
        return bodyMetricsAdvisor;
    }

    public TrainingLogService getLogService() {
        return logService;
    }

    public TrainingFeedbackService getFeedbackService() {
        return feedbackService;
    }

    public DietTipProvider getDietTipProvider() {
        return dietTipProvider;
    }

    public TrainingResourceAdvisor getResourceAdvisor() {
        return resourceAdvisor;
    }
}
