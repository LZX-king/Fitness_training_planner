package com.fitnessplanner.repository;

import com.fitnessplanner.model.UsedPlan;

import java.util.List;

/** Read access to plans the user has selected or trained with before. */
public interface UsedPlanStore {
    List<UsedPlan> findAll();
}
