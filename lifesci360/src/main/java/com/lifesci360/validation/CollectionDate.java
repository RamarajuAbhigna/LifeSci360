package com.lifesci360.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Validates that a sample collection date is realistic for a clinical trial:
 * it may not be in the future and may not be older than {@code maxDays} days
 * (a reasonable business window for recording a freshly collected biospecimen).
 */
@Documented
@Constraint(validatedBy = CollectionDateValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface CollectionDate {

    String message() default "Collected date must be today or within the last {maxDays} days (no future or very old dates)";

    /** Maximum age, in days, allowed for a collected date. */
    int maxDays() default 30;

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
