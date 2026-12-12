package com.voiceguard.exception;

/**
 * Thrown when a requested entity (e.g., Call, Event, Failure, RCA Report) does not exist.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
