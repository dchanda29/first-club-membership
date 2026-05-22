package com.firstclub.membership.exception;

// ─────────────────────────────────────────────────────────────
// Custom exception hierarchy.
// All extend RuntimeException to work naturally with Spring's
// @Transactional rollback-on-unchecked-exception behavior.
// ─────────────────────────────────────────────────────────────

public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) { super(message); }
}
