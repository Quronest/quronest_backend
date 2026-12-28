package com.quronest.quronest_backend.exception;

import org.springframework.http.HttpStatus;

public class HighlightNotFoundException extends CustomApiErrorResponseException {
    public HighlightNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, "highlight_not_found", message);
    }

    public HighlightNotFoundException() {
        this("Highlight not found.");
    }
}
