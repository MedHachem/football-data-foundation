package com.afrifootball.datafoundation.web;

import java.time.Instant;
import java.util.List;

/**
 * Uniform error body for every non-2xx response from the API. {@code fieldErrors} is only
 * populated for request-validation failures (400); it's empty otherwise.
 */
public record ErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        List<FieldError> fieldErrors
) {
    public record FieldError(String field, String message) {
    }

    public static ErrorResponse of(int status, String error, String message, String path) {
        return new ErrorResponse(Instant.now(), status, error, message, path, List.of());
    }

    public static ErrorResponse ofFieldErrors(int status, String error, String message, String path,
                                               List<FieldError> fieldErrors) {
        return new ErrorResponse(Instant.now(), status, error, message, path, fieldErrors);
    }
}
