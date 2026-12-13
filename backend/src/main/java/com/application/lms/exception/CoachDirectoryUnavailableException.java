package com.application.lms.exception;

public class CoachDirectoryUnavailableException extends RuntimeException {

    public CoachDirectoryUnavailableException(String message) {
        super(message);
    }

    public CoachDirectoryUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}