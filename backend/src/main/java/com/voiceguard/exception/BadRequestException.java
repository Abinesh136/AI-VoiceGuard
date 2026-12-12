package com.voiceguard.exception;

/**
 * Thrown when a client request contains invalid syntax, CSV formatting errors, or bad parameters.
 */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
