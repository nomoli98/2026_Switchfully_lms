package com.application.lms.exception.notFound;

public class CourseNotFoundException extends NotFoundException {
    public CourseNotFoundException(Long id) {
        super("No course was found for id: " + id);
    }
}
