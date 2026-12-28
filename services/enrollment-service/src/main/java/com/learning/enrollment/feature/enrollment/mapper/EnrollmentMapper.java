package com.learning.enrollment.feature.enrollment.mapper;

import com.learning.enrollment.feature.enrollment.dto.EnrollmentResponse;
import com.learning.enrollment.feature.enrollment.entity.Enrollment;
import org.mapstruct.Mapper;

@Mapper
public interface EnrollmentMapper {

  EnrollmentResponse toResponse(Enrollment enrollment);
}
