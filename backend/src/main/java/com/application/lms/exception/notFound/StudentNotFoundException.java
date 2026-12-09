package com.application.lms.exception.notFound;

public class StudentNotFoundException extends NotFoundException {
    public StudentNotFoundException(String id) {
        super("No student was found for id: " + id);
    }
}
