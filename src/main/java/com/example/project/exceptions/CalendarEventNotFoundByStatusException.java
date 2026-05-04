package com.example.project.exceptions;

public class CalendarEventNotFoundByStatusException extends RuntimeException {
    public CalendarEventNotFoundByStatusException(String message) {
        super(message);
    }
}
