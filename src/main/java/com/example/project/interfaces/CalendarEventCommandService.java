package com.example.project.interfaces;

import com.example.project.dto.CalendarEventDto;
import com.example.project.enums.EventStatus;
import com.example.project.enums.EventType;

import java.time.LocalDateTime;
import java.util.UUID;

public interface CalendarEventCommandService {

    CalendarEventDto createEvent(CalendarEventDto dto);

    CalendarEventDto updateEvent(CalendarEventDto dto);

    void deleteEvent(UUID id, String accessToken);

    CalendarEventDto updateEventStatus(UUID id, EventStatus status);

    CalendarEventDto updateEventType(UUID id, EventType type);

    CalendarEventDto updateEventTime(UUID id, LocalDateTime start, LocalDateTime end);
}
