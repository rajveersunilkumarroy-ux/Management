package com.veer.library.exception;

import java.time.LocalDateTime;
import java.util.List;

/** The same JSON shape for every error, so the frontend always knows what to expect. */
public class ErrorResponse {

    private final int status;
    private final String error;
    private final List<String> messages;
    private final LocalDateTime timestamp = LocalDateTime.now();

    public ErrorResponse(int status, String error, List<String> messages) {
        this.status = status;
        this.error = error;
        this.messages = messages;
    }

    public int getStatus() { return status; }
    public String getError() { return error; }
    public List<String> getMessages() { return messages; }
    public LocalDateTime getTimestamp() { return timestamp; }
}
