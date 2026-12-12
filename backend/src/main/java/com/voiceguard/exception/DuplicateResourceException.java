package com.voiceguard.exception;

/**
 * Thrown when attempting to create a record with a business identifier that already exists.
 */
public class DuplicateResourceException extends RuntimeException {

    public DuplicateResourceException(String message) {
        super(message);
    }
}
