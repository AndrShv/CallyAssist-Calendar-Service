package com.example.project.service;

import com.example.project.dto.CalendarEventDto;
import com.example.project.entity.CalendarEvent;
import com.example.project.enums.EventStatus;
import com.example.project.enums.EventType;
import com.example.project.exceptions.CalendarEventNotFoundByIdException;
import com.example.project.helpers.DateTimeService;
import com.example.project.helpers.SecurityCheckerServiceImpl;
import com.example.project.interfaces.CalendarEventCommandService;
import com.example.project.mappers.CalendarEventMapper;
import com.example.project.repository.CalendarEventRepository;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@AllArgsConstructor
@Slf4j
@Transactional // Обеспечивает целостность данных в БД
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
        log.info("Event saved in DB. id={}", savedEvent.getId());

        if (dto.getGoogleAccessToken() != null && !dto.getGoogleAccessToken().isBlank()) {
            try {
                String googleId = googleCalendarService.createEvent(
                        savedEvent,
                        dto.getGoogleAccessToken(),
                        dto.getParticipantsEmails()
                );

                if (googleId != null) {
                    savedEvent.setGoogleEventId(googleId);
                    repository.save(savedEvent);
                    log.info("Google Event ID saved to DB: {}", googleId);
                }
            } catch (Exception e) {
                log.error("Failed to sync with Google: {}", e.getMessage());
            }
        }

        if (dto.getParticipantsEmails() != null && !dto.getParticipantsEmails().isEmpty()) {
            emailService.sendEventNotification(savedEvent, dto.getParticipantsEmails());
        }

        return mapper.toDto(savedEvent);
    }

    @Override
    @Transactional
    public void deleteEvent(UUID id, String accessToken) {
        CalendarEvent event = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Event not found: " + id));

        securityService.checkOwnership(event.getUserId());

        try {
            if (event.getGoogleEventId() != null && accessToken != null) {
                log.info("Attempting to remove event from Google Calendar. GoogleId: {}", event.getGoogleEventId());
                googleCalendarService.deleteEvent(event.getGoogleEventId(), accessToken);
            } else {
                log.warn("Skipping Google sync: googleEventId or token is missing");
            }
        } catch (Exception e) {
            log.error("Failed to sync deletion with Google Calendar: {}", e.getMessage());
        }

        repository.delete(event);
        log.info("Event deleted from DB. id={}", id);
    }
    @Override
    public CalendarEventDto updateEvent(CalendarEventDto dto) {
        CalendarEvent event = repository.findById(dto.getId())
                .orElseThrow(() -> new RuntimeException("Event not found: " + dto.getId()));

        securityService.checkOwnership(event.getUserId());
        CalendarEvent existingEvent = repository.findById(dto.getId())
                .orElseThrow(() -> new CalendarEventNotFoundByIdException("Event not found by id: " + dto.getId()));

        if (dto.getTitle() != null && !dto.getTitle().isBlank()) {
            existingEvent.setTitle(dto.getTitle());
        }

        if (dto.getStartTime() != null) {
            existingEvent.setStartTime(dateTimeService.trim(dto.getStartTime()));
        }

        if (dto.getEndTime() != null) {
            existingEvent.setEndTime(dateTimeService.trim(dto.getEndTime()));
            existingEvent.setDuration(dateTimeService.duration(existingEvent.getStartTime(), existingEvent.getEndTime()));
        }

        if (dto.getDescription() != null) {
            existingEvent.setDescription(dto.getDescription());
        }

        if (dto.getEventStatus() != null) {
            existingEvent.setEventStatus(dto.getEventStatus());
        }

        event.setTitle(dto.getTitle());
        event.setDescription(dto.getDescription());
        event.setEventStatus(dto.getEventStatus() != null ? dto.getEventStatus() : EventStatus.PLANNED);
        event.setEventType(dto.getEventType() != null ? dto.getEventType() : EventType.TASK);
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

    // ── Вспомогательные методы ────────────────────────────────────────────

    private void syncWithExternalSystems(CalendarEvent savedEvent, CalendarEventDto dto) {
        try {
            if (dto.getGoogleAccessToken() != null && !dto.getGoogleAccessToken().isBlank()) {
                googleCalendarService.createEvent(
                        savedEvent,
                        dto.getGoogleAccessToken(),
                        dto.getParticipantsEmails()
                );
                log.info("Event pushed to Google Calendar");
            }
        } catch (Exception e) {
            log.error("Failed to sync with Google Calendar: {}", e.getMessage());
        }

        try {
            if (dto.getParticipantsEmails() != null && !dto.getParticipantsEmails().isEmpty()) {
                emailService.sendEventNotification(savedEvent, dto.getParticipantsEmails());
                log.info("Notifications sent to {} participants", dto.getParticipantsEmails().size());
            }
        } catch (Exception e) {
            log.error("Failed to send email notifications: {}", e.getMessage());
        }
    }

    private UUID resolveUserId(CalendarEventDto dto) {
        if (dto.getUserId() != null) {
            return dto.getUserId();
        }
        try {
            return securityService.getCurrentUserId();
        } catch (Exception e) {
            log.error("Cannot resolve userId — SecurityContext empty");
            throw new RuntimeException("Cannot determine userId for event creation");
        }
    }
}