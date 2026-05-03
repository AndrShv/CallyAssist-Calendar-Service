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
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@AllArgsConstructor
@Slf4j
@Transactional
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

        LocalDateTime start = dateTimeService.trim(dto.getStartTime());
        LocalDateTime end = dto.getEndTime() != null
                ? dateTimeService.trim(dto.getEndTime())
                : (dto.getDuration() != null && start != null)
                  ? start.plusMinutes(dto.getDuration().longValue())
                  : start != null ? start.plusHours(1) : null;

        Double duration = dateTimeService.duration(start, end);

        CalendarEvent event = CalendarEvent.builder()
                .title(dto.getTitle())
                .description(dto.getDescription())
                .userId(userId)
                .eventStatus(dto.getEventStatus() != null ? dto.getEventStatus() : EventStatus.PLANNED)
                .eventType(dto.getEventType() != null ? dto.getEventType() : EventType.TASK)
                .startTime(start)
                .endTime(end)
                .duration(duration)
                .timezone(dto.getTimezone() != null ? dto.getTimezone() : "Europe/Kyiv")
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        CalendarEvent savedEvent = repository.save(event);
        log.info("✅ Event saved in DB. id={}, userId={}", savedEvent.getId(), userId);

        String googleMeetLink = null;

        if (dto.getGoogleAccessToken() != null && !dto.getGoogleAccessToken().isBlank()) {
            try {
                List<String> emails = dto.getParticipantsEmails() != null
                        ? dto.getParticipantsEmails()
                        : new ArrayList<>();

                GoogleCalendarService.GoogleEventResult result = googleCalendarService.createEventWithMeet(
                        savedEvent,
                        dto.getGoogleAccessToken(),
                        emails
                );

                if (result != null) {
                    googleMeetLink = result.getMeetLink();

                    if (result.getGoogleEventId() != null) {
                        savedEvent.setGoogleEventId(result.getGoogleEventId());
                        repository.save(savedEvent);
                        log.info("Google Event ID saved: {}, Meet: {}", result.getGoogleEventId(), googleMeetLink);
                    }
                }

            } catch (Exception e) {
                log.error("Failed to sync with Google Calendar: {}", e.getMessage(), e);
            }
        } else {
            log.warn("No Google access token → skipping Google Calendar sync");
        }

        // ── Email уведомления с Meet ссылкой ──────────────────────
        List<String> participantEmails = dto.getParticipantsEmails();
        if (participantEmails != null && !participantEmails.isEmpty()) {
            try {
                emailService.sendEventNotification(savedEvent, participantEmails, googleMeetLink);
                log.info("📧 Notifications sent to {} participants", participantEmails.size());
            } catch (Exception e) {
                log.error("Failed to send email notifications: {}", e.getMessage(), e);
            }
        }

        CalendarEventDto result = mapper.toDto(savedEvent);
        if (googleMeetLink != null) {
            result.setGoogleMeetLink(googleMeetLink);
        }
        return result;
    }

    @Override
    public void deleteEvent(UUID id, String accessToken, List<String> emails) {

        CalendarEvent event = repository.findById(id)
                .orElseThrow(() -> new CalendarEventNotFoundByIdException("Event not found: " + id));

        securityService.checkOwnership(event.getUserId());

        // ── GOOGLE DELETE ─────────────────────────────
        if (event.getGoogleEventId() != null && !event.getGoogleEventId().isBlank()) {
            try {
                String token = accessToken != null && accessToken.startsWith("Bearer ")
                        ? accessToken.substring(7)
                        : accessToken;

                googleCalendarService.deleteEvent(event.getGoogleEventId(), token);

                log.info("Deleted from Google Calendar: {}", event.getGoogleEventId());
            } catch (Exception e) {
                log.error("Failed to delete from Google Calendar: {}", e.getMessage());
            }
        }

        // ── EMAIL CANCEL ──────────────────────────────
        if (emails != null && !emails.isEmpty()) {
            try {
                emailService.sendEventCancelledNotification(event, emails);
            } catch (Exception e) {
                log.error("Failed to send cancel emails: {}", e.getMessage(), e);
            }
        }

        repository.delete(event);

        log.info("✅ Event deleted from DB. id={}", id);
    }

    @Override
    public CalendarEventDto updateEvent(CalendarEventDto dto) {

        CalendarEvent event = repository.findById(dto.getId())
                .orElseThrow(() -> new CalendarEventNotFoundByIdException("Event not found: " + dto.getId()));

        securityService.checkOwnership(event.getUserId());

        // ── UPDATE FIELDS ─────────────────────────────

        if (dto.getTitle() != null && !dto.getTitle().isBlank()) {
            event.setTitle(dto.getTitle());
        }

        if (dto.getDescription() != null) {
            event.setDescription(dto.getDescription());
        }

        if (dto.getStartTime() != null) {
            event.setStartTime(dateTimeService.trim(dto.getStartTime()));
        }

        if (dto.getEndTime() != null) {
            event.setEndTime(dateTimeService.trim(dto.getEndTime()));
        } else if (dto.getDuration() != null && event.getStartTime() != null) {
            event.setEndTime(event.getStartTime().plusMinutes(dto.getDuration().longValue()));
        }

        if (event.getStartTime() != null && event.getEndTime() != null) {
            event.setDuration(dateTimeService.duration(event.getStartTime(), event.getEndTime()));
        }

        if (dto.getEventStatus() != null) {
            event.setEventStatus(dto.getEventStatus());
        }

        if (dto.getEventType() != null) {
            event.setEventType(dto.getEventType());
        }

        event.setUpdatedAt(LocalDateTime.now());

        // ── SEQUENCE (ВАЖНО ДЛЯ КАЛЕНДАРЕЙ) ───────────
        int sequence = event.getSequence() + 1;
        event.setSequence(sequence);

        CalendarEvent saved = repository.save(event);

        log.info("✅ Event updated. id={}", saved.getId());

        if (dto.getParticipantsEmails() != null && !dto.getParticipantsEmails().isEmpty()) {
            try {
                emailService.sendEventUpdatedNotification(
                        saved,
                        dto.getParticipantsEmails(),
                        null, // можно сюда Meet link если есть
                        sequence
                );
            } catch (Exception e) {
                log.error("Failed to send update emails: {}", e.getMessage(), e);
            }
        }

        return mapper.toDto(saved);
    }
    @Override
    public CalendarEventDto updateEventStatus(UUID id, EventStatus status) {
        CalendarEvent event = repository.findById(id)
                .orElseThrow(() -> new CalendarEventNotFoundByIdException("Event not found: " + id));

        securityService.checkOwnership(event.getUserId());
        event.setEventStatus(status);
        event.setUpdatedAt(LocalDateTime.now());

        return mapper.toDto(repository.save(event));
    }

    @Override
    public CalendarEventDto updateEventType(UUID id, EventType type) {
        CalendarEvent event = repository.findById(id)
                .orElseThrow(() -> new CalendarEventNotFoundByIdException("Event not found: " + id));

        securityService.checkOwnership(event.getUserId());
        event.setEventType(type);
        event.setUpdatedAt(LocalDateTime.now());

        return mapper.toDto(repository.save(event));
    }

    @Override
    public CalendarEventDto updateEventTime(UUID id, LocalDateTime start, LocalDateTime end) {
        CalendarEvent event = repository.findById(id)
                .orElseThrow(() -> new CalendarEventNotFoundByIdException("Event not found: " + id));

        securityService.checkOwnership(event.getUserId());
        event.setStartTime(dateTimeService.trim(start));
        event.setEndTime(dateTimeService.trim(end));
        event.setDuration(dateTimeService.duration(start, end));
        event.setUpdatedAt(LocalDateTime.now());

        return mapper.toDto(repository.save(event));
    }

    // ── Helpers ───────────────────────────────────────────────────

    private UUID resolveUserId(CalendarEventDto dto) {
        if (dto.getUserId() != null) {
            log.debug("userId from DTO: {}", dto.getUserId());
            return dto.getUserId();
        }
        try {
            UUID userId = securityService.getCurrentUserId();
            log.debug("userId from SecurityContext: {}", userId);
            return userId;
        } catch (Exception e) {
            log.error("Cannot resolve userId");
            throw new RuntimeException("Cannot determine userId for event creation");
        }
    }
}