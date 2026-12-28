package com.learning.assessment.feature.assessment.dto;

import java.math.BigDecimal;

public record AssessmentResultResponse(long attemptsUsed, BigDecimal bestScore, boolean passed) {}
