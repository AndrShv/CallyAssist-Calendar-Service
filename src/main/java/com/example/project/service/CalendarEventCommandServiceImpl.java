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
        
        UUID userId = resolveUserId(dto);

        CalendarEvent event = CalendarEvent.builder()
                .title(dto.getTitle())
                .description(dto.getDescription())
                .userId(userId)
                .eventStatus(dto.getEventStatus() != null ? dto.getEventStatus() : EventStatus.PLANNED)
                .eventType(dto.getEventType() != null ? dto.getEventType() : EventType.TASK)
                .startTime(dateTimeService.trim(dto.getStartTime()))
                .endTime(dateTimeService.trim(dto.getEndTime()))
                .duration(dateTimeService.duration(dto.getStartTime(), dto.getEndTime()))
                .timezone(dto.getTimezone() != null ? dto.getTimezone() : "Europe/Kyiv")
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        CalendarEvent savedEvent = repository.save(event);
        log.info("Event saved in DB. id={}, userId={}", savedEvent.getId(), userId);

        // ── Google Calendar sync ───────────────────────────────────
        try {
            if (dto.getGoogleAccessToken() != null && !dto.getGoogleAccessToken().isBlank()) {
                googleCalendarService.createEvent(
                        savedEvent,
                        dto.getGoogleAccessToken(),
                        dto.getParticipantsEmails()
                );
                log.info("Event pushed to Google Calendar");
            } else {
                log.warn("Google access token missing → skipping Google sync");
            }
        } catch (Exception e) {
            log.error("Failed to sync with Google Calendar: {}", e.getMessage(), e);
        }

        // ── Email уведомления ─────────────────────────────────────
        try {
            if (dto.getParticipantsEmails() != null && !dto.getParticipantsEmails().isEmpty()) {
                emailService.sendEventNotification(savedEvent, dto.getParticipantsEmails());
                log.info("Notifications sent to {} participants", dto.getParticipantsEmails().size());
            }
        } catch (Exception e) {
            log.error("Failed to send email notifications: {}", e.getMessage(), e);
        }

        return mapper.toDto(savedEvent);
    }

    @Override
    public void deleteEvent(UUID id) {
        CalendarEvent event = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Event not found: " + id));

        securityService.checkOwnership(event.getUserId());

        repository.delete(event);
        log.info("Event deleted. id={}", id);
    }

    @Override
    public CalendarEventDto updateEvent(CalendarEventDto dto) {
        CalendarEvent event = repository.findById(dto.getId())
                .orElseThrow(() -> new RuntimeException("Event not found: " + dto.getId()));

        securityService.checkOwnership(event.getUserId());

        event.setTitle(dto.getTitle());
        event.setDescription(dto.getDescription());
        event.setEventStatus(dto.getEventStatus());
        event.setEventType(dto.getEventType());
        event.setStartTime(dateTimeService.trim(dto.getStartTime()));
        event.setEndTime(dateTimeService.trim(dto.getEndTime()));
        event.setDuration(dateTimeService.duration(dto.getStartTime(), dto.getEndTime()));
        event.setUpdatedAt(LocalDateTime.now());

        log.info("Event updated. id={}", event.getId());
        return mapper.toDto(repository.save(event));
    }

    @Override
    public CalendarEventDto updateEventStatus(UUID id, EventStatus status) {
        CalendarEvent event = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Event not found: " + id));

        securityService.checkOwnership(event.getUserId());

        event.setEventStatus(status);
        event.setUpdatedAt(LocalDateTime.now());

        log.info("Event status updated. id={}, status={}", id, status);
        return mapper.toDto(repository.save(event));
    }

    @Override
    public CalendarEventDto updateEventType(UUID id, EventType type) {
        CalendarEvent event = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Event not found: " + id));

        securityService.checkOwnership(event.getUserId());

        event.setEventType(type);
        event.setUpdatedAt(LocalDateTime.now());

        log.info("Event type updated. id={}, type={}", id, type);
        return mapper.toDto(repository.save(event));
    }

    @Override
    public CalendarEventDto updateEventTime(UUID id, LocalDateTime start, LocalDateTime end) {
        CalendarEvent event = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Event not found: " + id));

        securityService.checkOwnership(event.getUserId());

        event.setStartTime(dateTimeService.trim(start));
        event.setEndTime(dateTimeService.trim(end));
        event.setDuration(dateTimeService.duration(start, end));
        event.setUpdatedAt(LocalDateTime.now());

        log.info("Event time updated. id={}", id);
        return mapper.toDto(repository.save(event));
    }

    // ── Helpers ────────────────────────────────────────────────────


    private UUID resolveUserId(CalendarEventDto dto) {
        if (dto.getUserId() != null) {
            log.debug("Using userId from DTO: {}", dto.getUserId());
            return dto.getUserId();
        }

        try {
            UUID userId = securityService.getCurrentUserId();
            log.debug("Using userId from SecurityContext: {}", userId);
            return userId;
        } catch (Exception e) {
            log.error("Cannot resolve userId — not in DTO and SecurityContext empty");
            throw new RuntimeException("Cannot determine userId for event creation");
        }
    }
}