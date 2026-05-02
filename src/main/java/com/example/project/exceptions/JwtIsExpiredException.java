package com.example.project.exceptions;

public class JwtIsExpiredException extends RuntimeException {
    public JwtIsExpiredException(String message) {
        super(message);
    }
}
