package com.edtech.platform.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Unified API response class for Spring Boot
 * Ensures consistent response format across all backends
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UnifiedResponse<T> {

    private boolean success;
    private int status;
    private String message;
    private T data;
    private PaginationMeta pagination;
    private ErrorInfo error;
    private ResponseMeta meta;

    // Private constructor for builder pattern
    private UnifiedResponse(Builder<T> builder) {
        this.success = builder.success;
        this.status = builder.status;
        this.message = builder.message;
        this.data = builder.data;
        this.pagination = builder.pagination;
        this.error = builder.error;
        this.meta = new ResponseMeta("springboot");
    }

    // Getters
    public boolean isSuccess() { return success; }
    public int getStatus() { return status; }
    public String getMessage() { return message; }
    public T getData() { return data; }
    public PaginationMeta getPagination() { return pagination; }
    public ErrorInfo getError() { return error; }
    public ResponseMeta getMeta() { return meta; }

    // Static factory methods
    public static <T> Builder<T> success() {
        return new Builder<>(true, 200, "Operation completed successfully");
    }

    public static <T> Builder<T> success(String message) {
        return new Builder<>(true, 200, message);
    }

    public static <T> Builder<T> created() {
        return new Builder<>(true, 201, "Resource created successfully");
    }

    public static <T> Builder<T> created(String message) {
        return new Builder<>(true, 201, message);
    }

    public static <T> Builder<T> error(String errorCode, String message, int status) {
        Builder<T> builder = new Builder<>(false, status, message);
        return builder.error(errorCode, message);
    }

    public static <T> Builder<T> notFound(String resource) {
        return error("NOT_FOUND", resource + " not found", HttpStatus.NOT_FOUND.value());
    }

    public static <T> Builder<T> unauthorized(String message) {
        return error("UNAUTHORIZED", message, HttpStatus.UNAUTHORIZED.value());
    }

    public static <T> Builder<T> forbidden(String message) {
        return error("FORBIDDEN", message, HttpStatus.FORBIDDEN.value());
    }

    public static <T> Builder<T> validationError(String message, List<ErrorDetail> details) {
        Builder<T> builder = new Builder<>(false, 422, message);
        return builder.error("VALIDATION_ERROR", message, details);
    }

    public static <T> Builder<T> conflict(String message) {
        return error("CONFLICT", message, HttpStatus.CONFLICT.value());
    }

    public static <T> Builder<T> internalError(String message) {
        return error("INTERNAL_ERROR", message, HttpStatus.INTERNAL_SERVER_ERROR.value());
    }

    /**
     * Convert to ResponseEntity
     */
    public ResponseEntity<UnifiedResponse<T>> toResponseEntity() {
        return ResponseEntity.status(this.status).body(this);
    }

    /**
     * Builder class for UnifiedResponse
     */
    public static class Builder<T> {
        private boolean success;
        private int status;
        private String message;
        private T data;
        private PaginationMeta pagination;
        private ErrorInfo error;

        public Builder(boolean success, int status, String message) {
            this.success = success;
            this.status = status;
            this.message = message;
        }

        public Builder<T> data(T data) {
            this.data = data;
            return this;
        }

        public Builder<T> pagination(int page, int limit, long total) {
            this.pagination = new PaginationMeta(page, limit, total);
            return this;
        }

        public Builder<T> error(String errorCode, String message) {
            this.error = new ErrorInfo(errorCode, message);
            return this;
        }

        public Builder<T> error(String errorCode, String message, List<ErrorDetail> details) {
            this.error = new ErrorInfo(errorCode, message, details);
            return this;
        }

        public Builder<T> status(int status) {
            this.status = status;
            return this;
        }

        public Builder<T> message(String message) {
            this.message = message;
            return this;
        }

        public UnifiedResponse<T> build() {
            return new UnifiedResponse<>(this);
        }

        public ResponseEntity<UnifiedResponse<T>> toResponseEntity() {
            return build().toResponseEntity();
        }
    }

    /**
     * Response metadata
     */
    public static class ResponseMeta {
        private LocalDateTime timestamp;
        private String version;
        private String backend;

        public ResponseMeta(String backend) {
            this.timestamp = LocalDateTime.now();
            this.version = "1.0.0";
            this.backend = backend;
        }

        public LocalDateTime getTimestamp() { return timestamp; }
        public String getVersion() { return version; }
        public String getBackend() { return backend; }
    }

    /**
     * Pagination metadata
     */
    public static class PaginationMeta {
        private int page;
        private int limit;
        private long total;
        private int totalPages;
        private boolean hasNext;
        private boolean hasPrev;

        public PaginationMeta(int page, int limit, long total) {
            this.page = page;
            this.limit = limit;
            this.total = total;
            this.totalPages = limit > 0 ? (int) Math.ceil((double) total / limit) : 0;
            this.hasNext = page < totalPages;
            this.hasPrev = page > 1;
        }

        // Getters
        public int getPage() { return page; }
        public int getLimit() { return limit; }
        public long getTotal() { return total; }
        public int getTotalPages() { return totalPages; }
        public boolean isHasNext() { return hasNext; }
        public boolean isHasPrev() { return hasPrev; }
    }

    /**
     * Error information
     */
    public static class ErrorInfo {
        private String code;
        private String message;
        private List<ErrorDetail> details;

        public ErrorInfo(String code, String message) {
            this.code = code;
            this.message = message;
        }

        public ErrorInfo(String code, String message, List<ErrorDetail> details) {
            this.code = code;
            this.message = message;
            this.details = details;
        }

        // Getters
        public String getCode() { return code; }
        public String getMessage() { return message; }
        public List<ErrorDetail> getDetails() { return details; }
    }

    /**
     * Error detail
     */
    public static class ErrorDetail {
        private String code;
        private String message;
        private String field;

        public ErrorDetail(String code, String message) {
            this(code, message, null);
        }

        public ErrorDetail(String code, String message, String field) {
            this.code = code;
            this.message = message;
            this.field = field;
        }

        // Getters
        public String getCode() { return code; }
        public String getMessage() { return message; }
        public String getField() { return field; }
    }
}