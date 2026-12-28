package com.learning.assessment.feature.assessment.repository;

import java.util.UUID;

public record QuestionCount(UUID assessmentId, long questionCount) {}
