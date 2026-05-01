package com.example.project.helpers;


import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class DateTimeServiceTest {

    private final DateTimeService service = new DateTimeService();

    @Test
    void shouldTrimSeconds() {
        LocalDateTime time = LocalDateTime.of(2025, 1, 1, 10, 30, 55);

        LocalDateTime result = service.trim(time);

        assertEquals(0, result.getSecond());
    }

    @Test
    void shouldReturnNullWhenInputNull() {
        assertNull(service.trim(null));
    }

    @Test
    void shouldCalculateDurationCorrectly() {
        LocalDateTime start = LocalDateTime.of(2025,1,1,10,0);
        LocalDateTime end = LocalDateTime.of(2025,1,1,11,0);

        assertEquals(60.0, service.duration(start, end));
    }

    @Test
    void shouldReturnNullDurationWhenNullInput() {
        assertNull(service.duration(null, null));
    }

    @Test
    void shouldReturnNegativeDurationIfReversed() {
        LocalDateTime start = LocalDateTime.of(2025,1,1,12,0);
        LocalDateTime end = LocalDateTime.of(2025,1,1,11,0);

        assertTrue(service.duration(start, end) < 0);
    }
}
