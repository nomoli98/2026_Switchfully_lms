package com.application.lms.exception.notFound;

public class EnrollmentNotFoundException extends NotFoundException {
    public EnrollmentNotFoundException(Long id) {
        super("No class enrollment was found for id: " + id);
    }

    public EnrollmentNotFoundException(String studentKeycloakId) {
        super("No current class enrollment was found for student: " + studentKeycloakId);
    }
}