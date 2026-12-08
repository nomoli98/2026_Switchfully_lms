package com.application.lms.exception.notFound;

public class ClassNotFoundException extends RuntimeException {
    public ClassNotFoundException(Long id) {
        super("No course was found for id: " + id);
    }

}
