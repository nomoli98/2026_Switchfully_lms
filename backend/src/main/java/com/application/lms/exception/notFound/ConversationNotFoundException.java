package com.application.lms.exception.notFound;

public class ConversationNotFoundException extends NotFoundException {
    public ConversationNotFoundException() {
        super("This conversation has expired. Please start a new one.");
    }
}
