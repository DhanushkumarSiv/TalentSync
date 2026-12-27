package com.web.skillservice.service;

import com.web.skillservice.exception.InvalidRequestException;

public final class ConfidenceScoreValidator {

    public static final float MIN_SCORE = 0.0f;
    public static final float MAX_SCORE = 1.0f;

    private ConfidenceScoreValidator() {
    }

    public static void validate(Float score) {
        if (score == null || Float.isNaN(score) || Float.isInfinite(score)
            || score < MIN_SCORE || score > MAX_SCORE) {
            throw new InvalidRequestException(
                "Confidence score must be a finite number between " + MIN_SCORE + " and " + MAX_SCORE + "."
            );
        }
    }
}
