package com.application.lms.exception.notFound;

public class CodelabNotInSubModuleException extends NotFoundException {
    public CodelabNotInSubModuleException(Long subModuleId, Long codelabId) {
        super("Codelab " + codelabId + " is not assigned to sub-module " + subModuleId);
    }
}
