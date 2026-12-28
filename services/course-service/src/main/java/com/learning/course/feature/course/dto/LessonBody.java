package com.learning.course.feature.course.dto;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** What a student reads or watches; a lesson needs at least one of the two. */
public interface LessonBody {

  String content();

  String videoUrl();

  @Target(ElementType.TYPE)
  @Retention(RetentionPolicy.RUNTIME)
  @Constraint(validatedBy = Validator.class)
  @interface Required {

    String message() default "is required when videoUrl is missing";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
  }

  class Validator implements ConstraintValidator<Required, LessonBody> {

    @Override
    public boolean isValid(LessonBody body, ConstraintValidatorContext context) {
      if (body.videoUrl() != null || (body.content() != null && !body.content().isBlank())) {
        return true;
      }
      // Reported on a real field, so that a form can show the message next to it.
      context.disableDefaultConstraintViolation();
      context
          .buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
          .addPropertyNode("content")
          .addConstraintViolation();
      return false;
    }
  }
}
