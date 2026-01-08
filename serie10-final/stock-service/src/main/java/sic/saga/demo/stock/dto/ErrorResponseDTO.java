package sic.saga.demo.order.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * Standard error response DTO for consistent API error responses
 * Follows RFC 7807 Problem Details for HTTP APIs pattern
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorResponseDTO {

    private Instant timestamp;
    private int status;
    private String error;
    private String message;
    private String path;
    private Map<String, Object> details;

    // Constructors
    public ErrorResponseDTO() {
        this.timestamp = Instant.now();
        this.details = new HashMap<>();
    }

    public ErrorResponseDTO(int status, String error, String message) {
        this();
        this.status = status;
        this.error = error;
        this.message = message;
    }

    public ErrorResponseDTO(int status, String error, String message, String path) {
        this(status, error, message);
        this.path = path;
    }

    // Builder pattern for flexible construction
    public static ErrorResponseDTO builder() {
        return new ErrorResponseDTO();
    }

    public ErrorResponseDTO status(int status) {
        this.status = status;
        return this;
    }

    public ErrorResponseDTO error(String error) {
        this.error = error;
        return this;
    }

    public ErrorResponseDTO message(String message) {
        this.message = message;
        return this;
    }

    public ErrorResponseDTO path(String path) {
        this.path = path;
        return this;
    }

    public ErrorResponseDTO timestamp(Instant timestamp) {
        this.timestamp = timestamp;
        return this;
    }

    public ErrorResponseDTO addDetail(String key, Object value) {
        if (this.details == null) {
            this.details = new HashMap<>();
        }
        this.details.put(key, value);
        return this;
    }

    public ErrorResponseDTO details(Map<String, Object> details) {
        this.details = details;
        return this;
    }

    // Getters and Setters
    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public Map<String, Object> getDetails() {
        return details;
    }

    public void setDetails(Map<String, Object> details) {
        this.details = details;
    }

    @Override
    public String toString() {
        return "ErrorResponseDTO{" +
                "timestamp=" + timestamp +
                ", status=" + status +
                ", error='" + error + '\'' +
                ", message='" + message + '\'' +
                ", path='" + path + '\'' +
                ", details=" + details +
                '}';
    }
}


