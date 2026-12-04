package com.application.lms.exception.notFound;

public class CoachNotFoundException extends NotFoundException {
    public CoachNotFoundException(String id) {
        super("No coach was found for id: " + id);
    }
}
