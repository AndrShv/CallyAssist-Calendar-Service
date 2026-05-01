package com.example.project.helpers;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
@Slf4j
public class DateTimeService {

    public LocalDateTime trim(LocalDateTime time) {
        if (time == null) return null;

        LocalDateTime result = time.truncatedTo(java.time.temporal.ChronoUnit.MINUTES);

        log.debug("Trim datetime: {} -> {}", time, result);

        return result;
    }

    public Double duration(LocalDateTime start, LocalDateTime end) {
        if (start == null || end == null) return null;

        Double minutes = (double) java.time.Duration.between(start, end).toMinutes();

        log.debug("Duration calculated: {} - {} = {} min", start, end, minutes);

        return minutes;
    }

    public String formatForGoogle(LocalDateTime time) {
        if (time == null) return null;
        return time.format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")) + "+03:00";
    }
}