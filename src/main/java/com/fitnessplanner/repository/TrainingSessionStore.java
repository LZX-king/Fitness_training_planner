package com.fitnessplanner.repository;

import com.fitnessplanner.model.TrainingSession;

import java.util.List;
import java.util.Optional;

/** Persistence contract for completed training sessions. */
public interface TrainingSessionStore {
    /** Save a new session or replace the one with the same session ID. */
    void save(TrainingSession session);

    List<TrainingSession> findAll();

    Optional<TrainingSession> findById(String sessionId);
}
