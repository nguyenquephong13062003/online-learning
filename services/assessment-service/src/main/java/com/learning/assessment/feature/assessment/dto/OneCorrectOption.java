package com.learning.assessment.feature.assessment.dto;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.List;
import java.util.Objects;

/** Exactly one of the options of a question is marked as correct. */
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = OneCorrectOption.Validator.class)
public @interface OneCorrectOption {

  String message() default "must contain exactly one correct option";

  Class<?>[] groups() default {};

  Class<? extends Payload>[] payload() default {};

  class Validator implements ConstraintValidator<OneCorrectOption, List<QuestionOptionRequest>> {

    @Override
    public boolean isValid(
        List<QuestionOptionRequest> options, ConstraintValidatorContext context) {
      return options == null
          || options.stream()
                  .filter(Objects::nonNull)
                  .filter(option -> Boolean.TRUE.equals(option.correct()))
                  .count()
              == 1;
    }
  }
}
