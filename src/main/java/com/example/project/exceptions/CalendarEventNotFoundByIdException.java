package com.example.project.exceptions;

public class CalendarEventNotFoundByIdException extends RuntimeException {
    public CalendarEventNotFoundByIdException(String message) {
        super(message);
    }
}
