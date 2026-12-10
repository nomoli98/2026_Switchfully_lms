package com.application.lms.exception.notFound;

public class SubModuleNotInModuleException extends NotFoundException {
    public SubModuleNotInModuleException(Long moduleId, Long subModuleId) {
        super("Sub-module " + subModuleId + " is not assigned to module " + moduleId);
    }
}
