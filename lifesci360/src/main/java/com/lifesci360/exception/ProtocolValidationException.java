package com.lifesci360.exception;

import java.util.Map;

public class ProtocolValidationException extends RuntimeException {
    private final Map<String, String> errors;

    public ProtocolValidationException(Map<String, String> errors) {
        super("Protocol validation failed");
        this.errors = errors;
    }

    public Map<String, String> getErrors() {
        return errors;
    }
}
