package com.tdb.prasadam.exception;

import com.fasterxml.jackson.databind.JsonMappingException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.TransientDataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final String INVALID_VALUE = "has an invalid value or format";

    private final Clock clock;

    public GlobalExceptionHandler(Clock clock) {
        this.clock = clock;
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Object> handleApiException(ApiException ex, HttpServletRequest request) {
        return respond(ex.getStatus(), ex.getMessage(), request.getRequestURI(), List.of(), HttpHeaders.EMPTY);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Object> handleDataConflict(DataIntegrityViolationException ex, HttpServletRequest request) {
        log.warn("Database constraint rejected {} {}", request.getMethod(), request.getRequestURI(), ex);
        return respond(HttpStatus.CONFLICT, "The request conflicts with existing data", request.getRequestURI(),
                List.of(), HttpHeaders.EMPTY);
    }

    @ExceptionHandler(TransientDataAccessException.class)
    public ResponseEntity<Object> handleTemporaryFailure(TransientDataAccessException ex, HttpServletRequest request) {
        log.warn("Temporary database failure on {} {}", request.getMethod(), request.getRequestURI(), ex);
        return respond(HttpStatus.SERVICE_UNAVAILABLE, "Too many orders at the moment, please try again",
                request.getRequestURI(), List.of(), HttpHeaders.EMPTY);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("Unexpected error on {} {}", request.getMethod(), request.getRequestURI(), ex);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, "Something went wrong", request.getRequestURI(),
                List.of(), HttpHeaders.EMPTY);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String path = ((ServletWebRequest) request).getRequest().getRequestURI();
        List<ApiError.FieldError> fieldErrors = fieldErrors(ex);
        String message = fieldErrors.isEmpty() ? detail(ex, body) : "Request validation failed";
        return respond(status, message, path, fieldErrors, headers);
    }

    private static List<ApiError.FieldError> fieldErrors(Exception ex) {
        if (ex instanceof MethodArgumentNotValidException invalid) {
            return invalid.getBindingResult().getFieldErrors().stream()
                    .map(error -> new ApiError.FieldError(error.getField(),
                            error.isBindingFailure() ? INVALID_VALUE : error.getDefaultMessage()))
                    .toList();
        }
        if (ex.getCause() instanceof JsonMappingException mapping && !mapping.getPath().isEmpty()) {
            return List.of(new ApiError.FieldError(jsonPath(mapping), INVALID_VALUE));
        }
        return List.of();
    }

    private static String jsonPath(JsonMappingException ex) {
        return ex.getPath().stream()
                .map(ref -> ref.getFieldName() != null ? "." + ref.getFieldName() : "[" + ref.getIndex() + "]")
                .collect(Collectors.joining())
                .replaceFirst("^\\.", "");
    }

    private static String detail(Exception ex, Object body) {
        ProblemDetail problem = ex instanceof ErrorResponse response ? response.getBody()
                : body instanceof ProblemDetail given ? given : null;
        return problem != null && problem.getDetail() != null ? problem.getDetail() : "The request could not be processed";
    }

    private ResponseEntity<Object> respond(HttpStatusCode status, String message, String path,
                                           List<ApiError.FieldError> fieldErrors, HttpHeaders headers) {
        HttpStatus known = HttpStatus.resolve(status.value());
        String reason = known != null ? known.getReasonPhrase() : "Error";
        ApiError error = new ApiError(Instant.now(clock), status.value(), reason, message, path, fieldErrors);
        return ResponseEntity.status(status).headers(headers).body(error);
    }
}
