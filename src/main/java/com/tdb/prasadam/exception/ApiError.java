package com.tdb.prasadam.exception;

import java.time.Instant;
import java.util.List;

/** The one JSON shape returned for every error. fieldErrors is empty when no single field is to blame. */
public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        List<FieldError> fieldErrors) {

    public record FieldError(String field, String message) {
    }
}
