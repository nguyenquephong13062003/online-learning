package com.learning.enrollment.feature.enrollment.dto;

/** Tells a first enrollment from one that continues a cancelled enrollment. */
public record EnrollmentResult(EnrollmentResponse enrollment, boolean isNew) {}
