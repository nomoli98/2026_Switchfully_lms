package com.application.lms.exception.notFound;

public class ClassNotFoundException extends NotFoundException {
    public ClassNotFoundException(Long id) {
        super("No class was found for id: " + id);
    }

}
