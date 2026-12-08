package com.application.lms.exception.notFound;

public class SubModuleNotFoundException extends NotFoundException {
    public SubModuleNotFoundException(Long id) {
        super("No submodule was found for id: " + id);
    }
}
