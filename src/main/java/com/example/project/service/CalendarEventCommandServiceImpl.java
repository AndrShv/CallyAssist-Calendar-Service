package com.example.project.service;

import com.example.project.dto.CalendarEventDto;
import com.example.project.entity.CalendarEvent;
import com.example.project.enums.EventStatus;
import com.example.project.enums.EventType;
import com.example.project.helpers.DateTimeService;
import com.example.project.helpers.SecurityCheckerServiceImpl;
import com.example.project.interfaces.CalendarEventCommandService;
import com.example.project.mappers.CalendarEventMapper;
import com.example.project.repository.CalendarEventRepository;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@AllArgsConstructor
@Slf4j
public class CalendarEventCommandServiceImpl implements CalendarEventCommandService {

    private final CalendarEventRepository repository;
    private final CalendarEventMapper mapper;
    private final SecurityCheckerServiceImpl securityService;
    private final DateTimeService dateTimeService;
    private final GoogleCalendarService googleCalendarService;
    private final EmailService emailService;

    @Override
    public CalendarEventDto createEvent(CalendarEventDto dto) {

        log.info("Creating calendar event: {}", dto.getTitle());

        UUID userId = securityService.getCurrentUserId();

        CalendarEvent event = CalendarEvent.builder()
                .title(dto.getTitle())
                .description(dto.getDescription())
                .userId(userId)
                .eventStatus(dto.getEventStatus())
                .eventType(dto.getEventType())
                .startTime(dateTimeService.trim(dto.getStartTime()))
                .endTime(dateTimeService.trim(dto.getEndTime()))
                .duration(dateTimeService.duration(dto.getStartTime(), dto.getEndTime()))
                .timezone(dto.getTimezone())
                .createdAt(java.time.LocalDateTime.now())
                .updatedAt(java.time.LocalDateTime.now())
                .build();

        CalendarEvent savedEvent = repository.save(event);

        log.info("Event saved in DB with id={}", savedEvent.getId());

        try {
            if (dto.getGoogleAccessToken() != null && !dto.getGoogleAccessToken().isBlank()) {

                googleCalendarService.createEvent(
                        savedEvent,
                        dto.getGoogleAccessToken(),
                        dto.getParticipantsEmails()
                );

                log.info("Event pushed to Google Calendar");

            } else {
                log.warn("Google access token is missing → skipping Google sync");
            }

        } catch (Exception e) {
            log.error("Failed to sync with Google Calendar: {}", e.getMessage(), e);
        }

        try {
            if (dto.getParticipantsEmails() != null && !dto.getParticipantsEmails().isEmpty()) {
                emailService.sendEventNotification(savedEvent, dto.getParticipantsEmails());
                log.info("Notifications sent to participants");
            }
        } catch (Exception e) {
            log.error("Failed to send email notifications: {}", e.getMessage());
        }

        return mapper.toDto(savedEvent);
    }

    @Override
    public void deleteEvent(UUID id) {

        CalendarEvent event = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Not found"));

        securityService.checkOwnership(event.getUserId());

        repository.delete(event);
    }

    @Override
    public CalendarEventDto updateEvent(CalendarEventDto dto) {

        CalendarEvent event = repository.findById(dto.getId())
                .orElseThrow(() -> new RuntimeException("Not found"));

        securityService.checkOwnership(event.getUserId());

        event.setTitle(dto.getTitle());
        event.setDescription(dto.getDescription());
        event.setEventStatus(dto.getEventStatus());
        event.setEventType(dto.getEventType());
        event.setStartTime(dateTimeService.trim(dto.getStartTime()));
        event.setEndTime(dateTimeService.trim(dto.getEndTime()));
        event.setDuration(dateTimeService.duration(dto.getStartTime(), dto.getEndTime()));
        event.setUpdatedAt(java.time.LocalDateTime.now());

        return mapper.toDto(repository.save(event));
    }

    @Override
    public CalendarEventDto updateEventStatus(UUID id, EventStatus status) {

        CalendarEvent event = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Not found"));

        securityService.checkOwnership(event.getUserId());

        event.setEventStatus(status);
        event.setUpdatedAt(java.time.LocalDateTime.now());

        return mapper.toDto(repository.save(event));
    }

    @Override
    public CalendarEventDto updateEventType(UUID id, EventType type) {

        CalendarEvent event = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Not found"));

        securityService.checkOwnership(event.getUserId());

        event.setEventType(type);
        event.setUpdatedAt(java.time.LocalDateTime.now());

        return mapper.toDto(repository.save(event));
    }

    @Override
    public CalendarEventDto updateEventTime(UUID id, LocalDateTime start, LocalDateTime end) {

        CalendarEvent event = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Not found"));

        securityService.checkOwnership(event.getUserId());

        event.setStartTime(dateTimeService.trim(start));
        event.setEndTime(dateTimeService.trim(end));
        event.setDuration(dateTimeService.duration(start, end));

        event.setUpdatedAt(java.time.LocalDateTime.now());

        return mapper.toDto(repository.save(event));
    }
}
