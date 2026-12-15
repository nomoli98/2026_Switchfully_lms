package com.application.lms.exception.notFound;

public class CodelabProgressNotFoundException extends NotFoundException {
    public CodelabProgressNotFoundException(Long id) {
        super("No codelab progress was found for id: " + id);
    }
}
