package com.application.lms.exception.notFound;

public class CodelabProgressNotFoundException extends NotFoundException {

    public CodelabProgressNotFoundException(Long id) {
        super("No codelab progress was found for id: " + id);
    }

    private CodelabProgressNotFoundException(String message) {
        super(message);
    }

    public static CodelabProgressNotFoundException forCodelabInCurrentClass(Long codelabId) {
        return new CodelabProgressNotFoundException("You have no progress for codelab " + codelabId
                + " in your current class: the codelab is not part of your class, or you are not enrolled in a class.");
    }
}