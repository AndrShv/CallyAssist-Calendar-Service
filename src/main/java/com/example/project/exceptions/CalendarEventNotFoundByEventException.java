package com.example.project.exceptions;

public class CalendarEventNotFoundByEventException extends RuntimeException {
    public CalendarEventNotFoundByEventException(String message) {
        super(message);
    }
}
