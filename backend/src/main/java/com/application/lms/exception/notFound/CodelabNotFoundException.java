package com.application.lms.exception.notFound;

public class CodelabNotFoundException extends NotFoundException {
    public CodelabNotFoundException(Long id) {
        super("No codelab was found for id: " + id);
    }
}
