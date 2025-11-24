package com.example.demo.exception;

import java.time.Instant;

public class ErrorResponse {
    public final int status;
    public final String error;
    public final String message;
    public final Instant timestamp;

    public ErrorResponse(int status, String error, String message) {
        this.status = status;
        this.error = error;
        this.message = message;
        this.timestamp = Instant.now();
    }
}

