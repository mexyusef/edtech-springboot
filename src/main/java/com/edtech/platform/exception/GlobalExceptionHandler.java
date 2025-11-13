package com.edtech.platform.exception;

import com.edtech.platform.response.UnifiedResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import jakarta.validation.ConstraintViolationException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Global exception handler for unified API responses
 * Ensures all error responses follow the unified format across Spring Boot
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<UnifiedResponse<Void>> handleBadCredentials(BadCredentialsException ex) {
        return UnifiedResponse.<Void>unauthorized("Invalid credentials")
                .toResponseEntity();
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<UnifiedResponse<Void>> handleAuthentication(AuthenticationException ex) {
        return UnifiedResponse.<Void>unauthorized("Authentication failed")
                .toResponseEntity();
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<UnifiedResponse<Void>> handleAccessDenied(AccessDeniedException ex) {
        return UnifiedResponse.<Void>forbidden("Permission denied")
                .toResponseEntity();
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<UnifiedResponse<Void>> handleValidation(MethodArgumentNotValidException ex) {
        List<UnifiedResponse.ErrorDetail> details = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> new UnifiedResponse.ErrorDetail(
                    "VALIDATION_ERROR",
                    error.getDefaultMessage(),
                    error.getField()
                ))
                .collect(Collectors.toList());

        return UnifiedResponse.<Void>validationError("Validation failed", details)
                .toResponseEntity();
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<UnifiedResponse<Void>> handleConstraintViolation(ConstraintViolationException ex) {
        List<UnifiedResponse.ErrorDetail> details = ex.getConstraintViolations().stream()
                .map(violation -> new UnifiedResponse.ErrorDetail(
                    "CONSTRAINT_VIOLATION",
                    violation.getMessage(),
                    violation.getPropertyPath().toString()
                ))
                .collect(Collectors.toList());

        return UnifiedResponse.<Void>validationError("Constraint validation failed", details)
                .toResponseEntity();
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<UnifiedResponse<Void>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        String message = String.format("Parameter '%s' should be of type %s",
            ex.getName(),
            ex.getRequiredType() != null ? ex.getRequiredType().getSimpleName() : "unknown");

        return UnifiedResponse.<Void>validationError(message, new ArrayList<>())
                .toResponseEntity();
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<UnifiedResponse<Void>> handleIllegalArgument(IllegalArgumentException ex) {
        return UnifiedResponse.<Void>error("VALIDATION_ERROR", ex.getMessage(), HttpStatus.BAD_REQUEST.value())
                .toResponseEntity();
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<UnifiedResponse<Void>> handleRuntime(RuntimeException ex) {
        // Log the exception for debugging
        ex.printStackTrace();

        return UnifiedResponse.<Void>internalError("An unexpected error occurred")
                .toResponseEntity();
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<UnifiedResponse<Void>> handleGeneral(Exception ex) {
        // Log the exception for debugging
        ex.printStackTrace();

        return UnifiedResponse.<Void>internalError("Internal server error")
                .toResponseEntity();
    }

    /**
     * Handle custom resource not found exceptions
     */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<UnifiedResponse<Void>> handleResourceNotFound(ResourceNotFoundException ex) {
        return UnifiedResponse.<Void>notFound(ex.getResource())
                .toResponseEntity();
    }

    /**
     * Handle custom resource conflict exceptions
     */
    @ExceptionHandler(ResourceConflictException.class)
    public ResponseEntity<UnifiedResponse<Void>> handleResourceConflict(ResourceConflictException ex) {
        return UnifiedResponse.<Void>conflict(ex.getMessage())
                .toResponseEntity();
    }

    /**
     * Custom exception for resource not found
     */
    public static class ResourceNotFoundException extends RuntimeException {
        private final String resource;

        public ResourceNotFoundException(String resource) {
            super(resource + " not found");
            this.resource = resource;
        }

        public String getResource() {
            return resource;
        }
    }

    /**
     * Custom exception for resource conflicts
     */
    public static class ResourceConflictException extends RuntimeException {
        public ResourceConflictException(String message) {
            super(message);
        }
    }
}