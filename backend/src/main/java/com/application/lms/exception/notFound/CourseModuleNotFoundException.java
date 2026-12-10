package com.application.lms.exception.notFound;

public class CourseModuleNotFoundException extends NotFoundException {
    public CourseModuleNotFoundException(Long courseId, Long moduleId) {

        super("Module " + moduleId + " is not assigned to course " + courseId);
    }
}
