package com.application.lms.exception.notFound;

public class CoachNotInClassException extends NotFoundException {
    public CoachNotInClassException(Long classId, Long coachId) {
        super("Coach " + coachId + " is not a coach of class " + classId);
    }
}