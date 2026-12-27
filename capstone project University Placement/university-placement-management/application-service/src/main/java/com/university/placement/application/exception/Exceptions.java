package com.university.placement.application.exception;

import java.util.List;

public class Exceptions {
    public static class ResourceNotFoundException extends RuntimeException {
        public ResourceNotFoundException(String message) { super(message); }
    }
    public static class ConflictException extends RuntimeException {
        public ConflictException(String message) { super(message); }
    }
    public static class ForbiddenException extends RuntimeException {
        public ForbiddenException(String message) { super(message); }
    }
    public static class IneligibleException extends RuntimeException {
        private final List<String> reasons;
        public IneligibleException(String message, List<String> reasons) {
            super(message);
            this.reasons = reasons;
        }
        public List<String> getReasons() { return reasons; }
    }
    public static class BadRequestException extends RuntimeException {
        public BadRequestException(String message) { super(message); }
    }
}
