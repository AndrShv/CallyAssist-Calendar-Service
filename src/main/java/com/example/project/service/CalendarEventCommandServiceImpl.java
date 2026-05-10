package com.example.project.service;

import com.example.project.dto.CalendarEventDto;
import com.example.project.dto.GoogleEventResult;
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
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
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

    private final OAuth2AuthorizedClientService authorizedClientService;
    private final CalendarEventRepository repository;
    private final CalendarEventMapper mapper;
    private final SecurityCheckerServiceImpl securityService;
    private final DateTimeService dateTimeService;
    private final GoogleCalendarService googleCalendarService;
    private final EmailServiceImpl emailServiceImpl;

    @Override
    public CalendarEventDto createEvent(CalendarEventDto dto) {

        log.info("Creating calendar event: {}", dto.getTitle());

        UUID userId = resolveUserId(dto);

        if (dto.getStartTime() != null && dto.getTitle() != null) {

            boolean exists = repository.existsByUserIdAndStartTimeAndTitle(
                    userId,
                    dto.getStartTime(),
                    dto.getTitle()
            );

            if (exists) {
                log.warn("⚠️ Duplicate event detected by business key");

                CalendarEvent existing =
                        repository.findFirstByUserIdAndStartTimeAndTitle(
                                userId,
                                dto.getStartTime(),
                                dto.getTitle()
                        );

                return mapper.toDto(existing);
            }
        }

        if (dto.getRequestId() != null && repository.existsByRequestId(dto.getRequestId())) {
            CalendarEvent existing = repository.findByRequestId(dto.getRequestId());
            return mapper.toDto(existing);
        }

        LocalDateTime start = dateTimeService.trim(dto.getStartTime());

        LocalDateTime end = dto.getEndTime() != null
                ? dateTimeService.trim(dto.getEndTime())
                : (dto.getDuration() != null && start != null)
                  ? start.plusMinutes(dto.getDuration().longValue())
                  : start.plusHours(1);

        CalendarEvent event = CalendarEvent.builder()
                .title(dto.getTitle())
                .description(dto.getDescription())
                .userId(userId)
                .eventStatus(dto.getEventStatus() != null ? dto.getEventStatus() : EventStatus.PLANNED)
                .eventType(dto.getEventType() != null ? dto.getEventType() : EventType.TASK)
                .googleAccessToken(dto.getGoogleAccessToken())
                .startTime(start)
                .endTime(end)
                .duration(dateTimeService.duration(start, end))
                .timezone(dto.getTimezone() != null ? dto.getTimezone() : "Europe/Kyiv")
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .requestId(dto.getRequestId())
                .build();

        CalendarEvent saved = repository.save(event);

        log.info("✅ Event saved in DB: {}", saved.getId());

        boolean hasGoogle = dto.getGoogleAccessToken() != null
                && !dto.getGoogleAccessToken().isBlank();

        String meetLink = null;

        if (hasGoogle) {

            List<String> emails = dto.getParticipantsEmails() != null
                    ? dto.getParticipantsEmails()
                    : new ArrayList<>();

            try {
                GoogleEventResult result =
                        googleCalendarService.createEventWithMeet(saved,
                                dto.getGoogleAccessToken(),
                                emails);

                if (result != null) {
                    saved.setGoogleEventId(result.getGoogleEventId());
                    repository.save(saved);

                    meetLink = result.getMeetLink();
                }

            } catch (Exception e) {
                log.error("Google sync failed: {}", e.getMessage(), e);
            }
        }

        if (!hasGoogle) {
            List<String> emails = dto.getParticipantsEmails();

            if (emails != null && !emails.isEmpty()) {
                emailServiceImpl.sendEventNotification(saved, emails, null);
            }
        }

        CalendarEventDto result = mapper.toDto(saved);
        result.setGoogleMeetLink(meetLink);

        return result;
    }
    @Override
    public void deleteEvent(UUID id) {
        CalendarEvent event = repository.findById(id)
                .orElseThrow(() -> new CalendarEventNotFoundByIdException("Event not found with id: " + id));

        securityService.checkOwnership(event.getUserId());

        try {
            if (event.getParticipantsEmails() != null && !event.getParticipantsEmails().isEmpty()) {
                log.info("Sending cancellation emails for event: {}", id);
                emailServiceImpl.sendEventCancelledNotification(event, event.getParticipantsEmails());
            }
        } catch (Exception e) {
            log.error("Failed to send cancellation emails: {}", e.getMessage());
        }

        if (event.getGoogleEventId() != null && !event.getGoogleEventId().isBlank()) {
            String token = event.getGoogleAccessToken();
            if (token != null && !token.isBlank()) {
                try {
                    log.info("Deleting Google event: {}", event.getGoogleEventId());
                    googleCalendarService.deleteEvent(event.getGoogleEventId(), token);
                } catch (Exception e) {
                    log.error("Google Calendar API delete failed: {}", e.getMessage());
                }
            } else {
                log.warn("No googleAccessToken stored for event {}. Google event might remain.", id);
            }
        }

        repository.delete(event);
        log.info("✅ Event {} successfully deleted", id);
    }


    @Override
    public CalendarEventDto updateEvent(CalendarEventDto dto) {

        CalendarEvent event = repository.findById(dto.getId())
                .orElseThrow(() -> new CalendarEventNotFoundByIdException("Event not found"));

        securityService.checkOwnership(event.getUserId());

        List<String> oldEmails = event.getParticipantsEmails() != null
                ? new ArrayList<>(event.getParticipantsEmails())
                : new ArrayList<>();

        if (dto.getTitle() != null) event.setTitle(dto.getTitle());
        if (dto.getDescription() != null) event.setDescription(dto.getDescription());

        if (dto.getStartTime() != null)
            event.setStartTime(dateTimeService.trim(dto.getStartTime()));

        if (dto.getEndTime() != null)
            event.setEndTime(dateTimeService.trim(dto.getEndTime()));
        else if (dto.getDuration() != null)
            event.setEndTime(event.getStartTime().plusMinutes(dto.getDuration().longValue()));

        if (event.getStartTime() != null && event.getEndTime() != null)
            event.setDuration(dateTimeService.duration(event.getStartTime(), event.getEndTime()));

        if (dto.getParticipantsEmails() != null)
            event.setParticipantsEmails(dto.getParticipantsEmails());

        event.setUpdatedAt(LocalDateTime.now());
        event.setSequence(event.getSequence() + 1);

        CalendarEvent saved = repository.save(event);

        boolean isGoogle = saved.getGoogleEventId() != null
                && dto.getGoogleAccessToken() != null;

        if (isGoogle) {
            googleCalendarService.updateEvent(
                    saved,
                    dto.getGoogleAccessToken(),
                    dto.getParticipantsEmails()
            );

            log.info("Google event updated");
        }

        if (!isGoogle && dto.getParticipantsEmails() != null) {

            emailServiceImpl.sendEventUpdatedNotification(
                    saved,
                    dto.getParticipantsEmails().stream().distinct().toList(),
                    null,
                    saved.getSequence()
            );
        }

        if (!oldEmails.isEmpty() && !oldEmails.equals(dto.getParticipantsEmails())) {
            emailServiceImpl.sendEventCancelledNotification(saved, oldEmails);
        }

        return mapper.toDto(saved);
    }

    @Override
    public void deleteEvent(UUID id, String googleAccessToken) {
        CalendarEvent event = repository.findById(id)
                .orElseThrow(() -> new CalendarEventNotFoundByIdException("Event not found with id: " + id));

        securityService.checkOwnership(event.getUserId());

        try {
            if (event.getParticipantsEmails() != null && !event.getParticipantsEmails().isEmpty()) {
                emailServiceImpl.sendEventCancelledNotification(event, event.getParticipantsEmails());
            }
        } catch (Exception e) {
            log.error("Failed to send cancellation emails: {}", e.getMessage());
        }

        if (event.getGoogleEventId() != null && !event.getGoogleEventId().isBlank()) {
            String token = (event.getGoogleAccessToken() != null && !event.getGoogleAccessToken().isBlank())
                    ? event.getGoogleAccessToken()
                    : googleAccessToken;

            if (token != null && !token.isBlank()) {
                try {
                    log.info("Deleting Google event: {}", event.getGoogleEventId());
                    googleCalendarService.deleteEvent(event.getGoogleEventId(), token);
                } catch (Exception e) {
                    log.error("Google Calendar API delete failed: {}", e.getMessage());
                }
            } else {
                log.warn("No googleAccessToken available for event {}. Google event might remain.", id);
            }
        }

        repository.delete(event);
        log.info("✅ Event {} successfully deleted", id);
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