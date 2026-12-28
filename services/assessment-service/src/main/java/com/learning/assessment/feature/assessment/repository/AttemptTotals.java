package com.learning.assessment.feature.assessment.repository;

import java.math.BigDecimal;

/** What one student has achieved in one assessment; the best score is null before any attempt. */
public record AttemptTotals(long attemptCount, BigDecimal bestScore, long passedCount) {}
