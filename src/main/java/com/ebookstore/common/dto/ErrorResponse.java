package com.ebookstore.common.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.List;

/**
 * Uniform error envelope returned by {@code GlobalExceptionHandler} for every
 * non-2xx response.
 *
 * <p>The {@code errors} list is populated only for validation failures (HTTP 400);
 * it is omitted from the JSON when null.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorResponse {

    private final int status;
    private final String error;
    private final String message;
    private final String path;
    private final Instant timestamp;
    private List<String> errors;

    public ErrorResponse(int status, String error, String message, String path) {
        this.status    = status;
        this.error     = error;
        this.message   = message;
        this.path      = path;
        this.timestamp = Instant.now();
    }

    public int getStatus()          { return status; }
    public String getError()        { return error; }
    public String getMessage()      { return message; }
    public String getPath()         { return path; }
    public Instant getTimestamp()   { return timestamp; }
    public List<String> getErrors() { return errors; }

    public ErrorResponse withErrors(List<String> errors) {
        this.errors = errors;
        return this;
    }
}
