package com.example.project.interfaces;

import com.example.project.dto.CalendarEventDto;
import com.example.project.enums.EventStatus;
import com.example.project.enums.EventType;

import java.util.List;
import java.util.UUID;

public interface CalendarEventQueryService {

    CalendarEventDto getById(UUID id);

    List<CalendarEventDto> getByCurrentUser();

    List<CalendarEventDto> getByStatus(EventStatus status);

    List<CalendarEventDto> getByType(EventType type);
}
