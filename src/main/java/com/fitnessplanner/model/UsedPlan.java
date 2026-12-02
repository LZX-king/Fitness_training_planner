package com.fitnessplanner.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** One plan previously selected or used for a recorded session. */
public record UsedPlan(String planId, LocalDateTime firstSelectedAt,
                       LocalDateTime lastSelectedAt, int sessionCount,
                       LocalDate lastTrainedOn, Integer rating) {
}
