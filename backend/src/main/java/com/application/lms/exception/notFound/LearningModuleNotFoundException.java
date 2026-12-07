package com.application.lms.exception.notFound;

public class LearningModuleNotFoundException extends NotFoundException {
    public LearningModuleNotFoundException(Long id) {
        super("No module was found for id: " + id);
    }
}
