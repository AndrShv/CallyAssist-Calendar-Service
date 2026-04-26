package com.example.project.mappers;


import com.example.project.dto.CalendarEventDto;
import com.example.project.entity.CalendarEvent;
import org.springframework.stereotype.Component;

import java.time.Duration;
@Component
public class CalendarEventMapper {

    public static CalendarEvent toEntity(CalendarEventDto dto) {
        if (dto == null) return null;

        CalendarEvent entity = CalendarEvent.builder()
                .id(dto.getId())
                .title(dto.getTitle())
                .description(dto.getDescription())
                .startTime(dto.getStartTime())
                .endTime(dto.getEndTime())
                .eventType(dto.getEventType())
                .eventStatus(dto.getEventStatus())
                .timezone(dto.getTimezone())
                .userId(dto.getUserId())
                .createdAt(dto.getCreatedAt())
                .updatedAt(dto.getUpdatedAt())
                .build();
        if (dto.getStartTime() != null && dto.getEndTime() != null) {
            entity.setDuration(
                    (double) Duration.between(dto.getStartTime(), dto.getEndTime()).toMinutes()
            );
        }

        return entity;
    }

    public CalendarEventDto toDto(CalendarEvent entity) {
        if (entity == null) return null;

        return CalendarEventDto.builder()
                .id(entity.getId())
                .title(entity.getTitle())
                .description(entity.getDescription())
                .startTime(entity.getStartTime())
                .endTime(entity.getEndTime())
                .duration(entity.getDuration())
                .eventType(entity.getEventType())
                .eventStatus(entity.getEventStatus())
                .timezone(entity.getTimezone())
                .userId(entity.getUserId())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}
