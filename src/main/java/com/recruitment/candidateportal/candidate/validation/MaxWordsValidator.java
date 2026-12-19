package com.recruitment.candidateportal.candidate.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class MaxWordsValidator implements ConstraintValidator<MaxWords, String> {
    private int maximum;

    @Override
    public void initialize(MaxWords constraintAnnotation) {
        maximum = constraintAnnotation.value();
    }

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.isBlank()) {
            return true;
        }
        return value.trim().split("\\s+").length <= maximum;
    }
}
