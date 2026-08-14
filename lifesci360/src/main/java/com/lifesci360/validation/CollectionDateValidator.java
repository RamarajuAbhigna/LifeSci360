package com.lifesci360.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.time.LocalDate;

/**
 * Rejects future collected dates and dates older than the configured business window.
 * Null values pass (leave presence checks to {@code @NotNull}).
 */
public class CollectionDateValidator implements ConstraintValidator<CollectionDate, LocalDate> {

    private int maxDays;

    @Override
    public void initialize(CollectionDate constraint) {
        this.maxDays = constraint.maxDays();
    }

    @Override
    public boolean isValid(LocalDate value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        LocalDate today = LocalDate.now();
        if (value.isAfter(today)) {
            return false;
        }
        return !value.isBefore(today.minusDays(maxDays));
    }
}
