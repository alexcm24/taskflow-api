package com.alexcanizares.taskflow.exception;

import java.util.UUID;

/**
 * Thrown when an entity referenced by id does not exist.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }

    public static ResourceNotFoundException of(String resource, UUID id) {
        return new ResourceNotFoundException(resource + " " + id + " not found");
    }
}
