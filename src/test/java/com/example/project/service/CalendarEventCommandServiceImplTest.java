package com.example.project.service;

import com.example.project.dto.CalendarEventDto;
import com.example.project.dto.GoogleEventResult;
import com.example.project.entity.CalendarEvent;
import com.example.project.enums.EventStatus;
import com.example.project.enums.EventType;
import com.example.project.exceptions.CalendarEventNotFoundByIdException;
import com.example.project.helpers.DateTimeService;
import com.example.project.helpers.SecurityCheckerServiceImpl;
import com.example.project.mappers.CalendarEventMapper;
import com.example.project.repository.CalendarEventRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(org.mockito.junit.jupiter.MockitoExtension.class)
class CalendarEventCommandServiceImplTest {

    @Mock
    private CalendarEventRepository repository;
    @Mock
    private CalendarEventMapper mapper;
    @Mock
    private SecurityCheckerServiceImpl securityService;
    @Mock
    private DateTimeService dateTimeService;
    @Mock
    private GoogleCalendarService googleCalendarService;
    @Mock
    private EmailServiceImpl emailServiceImpl;

    @InjectMocks
    private CalendarEventCommandServiceImpl service;

    // =========================
    // CREATE EVENT (5 тестов)
    // =========================

    @Test
    void createEvent_success() {
        UUID userId = UUID.randomUUID();

        CalendarEventDto dto = CalendarEventDto.builder()
                .title("Test")
                .startTime(LocalDateTime.now())
                .endTime(LocalDateTime.now().plusHours(1))
                .eventStatus(EventStatus.PLANNED)
                .eventType(EventType.MEETING)
                .build();

        when(securityService.getCurrentUserId()).thenReturn(userId);
        when(dateTimeService.trim(any())).thenAnswer(i -> i.getArgument(0));
        when(dateTimeService.duration(any(), any())).thenReturn(60.0);
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(mapper.toDto(any())).thenReturn(dto);

        CalendarEventDto result = service.createEvent(dto);

        assertNotNull(result);
        verify(repository).save(any());
    }

    @Test
    void createEvent_callsGoogleCalendar_whenTokenExists() {
        CalendarEventDto dto = CalendarEventDto.builder()
                .title("Test")
                .googleAccessToken("token")
                .participantsEmails(java.util.List.of("test@mail.com"))
                .startTime(LocalDateTime.now())
                .endTime(LocalDateTime.now().plusHours(1))
                .build();

        when(securityService.getCurrentUserId()).thenReturn(UUID.randomUUID());
        when(dateTimeService.trim(any())).thenAnswer(i -> i.getArgument(0));
        when(dateTimeService.duration(any(), any())).thenReturn(60.0);
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(mapper.toDto(any())).thenReturn(dto);

        service.createEvent(dto);

        verify(googleCalendarService).createEventWithMeet(any(), any(), any());
    }

    @Test
    void createEvent_skipsGoogle_whenNoToken() {
        CalendarEventDto dto = CalendarEventDto.builder()
                .title("Test")
                .startTime(LocalDateTime.now())
                .endTime(LocalDateTime.now().plusHours(1))
                .build();

        when(securityService.getCurrentUserId()).thenReturn(UUID.randomUUID());
        when(dateTimeService.trim(any())).thenAnswer(i -> i.getArgument(0));
        when(dateTimeService.duration(any(), any())).thenReturn(60.0);
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(mapper.toDto(any())).thenReturn(dto);

        service.createEvent(dto);

        verify(googleCalendarService, never()).createEvent(any(), any(), any());
    }

    @Test
    void createEvent_sendsEmails_whenParticipantsExist() {
        CalendarEventDto dto = CalendarEventDto.builder()
                .title("Test")
                .participantsEmails(java.util.List.of("test@mail.com"))
                .startTime(LocalDateTime.now())
                .endTime(LocalDateTime.now().plusHours(1))
                .build();

        when(securityService.getCurrentUserId()).thenReturn(UUID.randomUUID());
        when(dateTimeService.trim(any())).thenAnswer(i -> i.getArgument(0));
        when(dateTimeService.duration(any(), any())).thenReturn(60.0);
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(mapper.toDto(any())).thenReturn(dto);

        service.createEvent(dto);

        verify(emailServiceImpl).sendEventNotification(any(), any(), any());
    }

    @Test
    void createEvent_handlesGoogleException() {
        CalendarEventDto dto = CalendarEventDto.builder()
                .title("Test")
                .googleAccessToken("token")
                .startTime(LocalDateTime.now())
                .endTime(LocalDateTime.now().plusHours(1))
                .build();

        when(securityService.getCurrentUserId()).thenReturn(UUID.randomUUID());
        when(dateTimeService.trim(any())).thenAnswer(i -> i.getArgument(0));
        when(dateTimeService.duration(any(), any())).thenReturn(60.0);
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(mapper.toDto(any())).thenReturn(dto);

        doThrow(new RuntimeException("Google Error"))
                .when(googleCalendarService).createEventWithMeet(any(), any(), any());

        assertDoesNotThrow(() -> service.createEvent(dto));

        verify(mapper).toDto(any(CalendarEvent.class));
    }

    @Test
    void createEvent_Success_MinimalData() {
        UUID userId = UUID.randomUUID();
        CalendarEventDto dto = CalendarEventDto.builder()
                .title("Basic Event")
                .startTime(LocalDateTime.now())
                .build();

        when(securityService.getCurrentUserId()).thenReturn(userId);
        when(dateTimeService.trim(any())).thenAnswer(i -> i.getArgument(0));
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(mapper.toDto(any())).thenReturn(dto);

        service.createEvent(dto);

        verify(repository).save(any(CalendarEvent.class));
        verify(emailServiceImpl, never()).sendEventNotification(any(), any(), any());
    }

    @Test
    void createEvent_ReturnsExisting_WhenDuplicateByBusinessKey() {
        UUID userId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        CalendarEventDto dto = CalendarEventDto.builder().title("Duplicate").startTime(now).build();
        CalendarEvent existingEvent = new CalendarEvent();

        when(securityService.getCurrentUserId()).thenReturn(userId);
        when(repository.existsByUserIdAndStartTimeAndTitle(userId, now, "Duplicate")).thenReturn(true);
        when(repository.findFirstByUserIdAndStartTimeAndTitle(userId, now, "Duplicate")).thenReturn(existingEvent);
        when(mapper.toDto(existingEvent)).thenReturn(dto);

        CalendarEventDto result = service.createEvent(dto);

        assertNotNull(result);
        verify(repository, never()).save(any());
    }

    @Test
    void createEvent_ReturnsExisting_WhenDuplicateByRequestId() {
        String requestId = "req-123";
        CalendarEventDto dto = CalendarEventDto.builder().requestId(requestId).build();
        CalendarEvent existing = new CalendarEvent();

        when(repository.existsByRequestId(requestId)).thenReturn(true);
        when(repository.findByRequestId(requestId)).thenReturn(existing);

        service.createEvent(dto);

        verify(repository, never()).save(any());
        verify(mapper).toDto(existing);
    }

    @Test
    void createEvent_FullGoogleFlow_WithMeetLink() {
        LocalDateTime startTime = LocalDateTime.now();
        CalendarEventDto dto = CalendarEventDto.builder()
                .title("Google Event")
                .googleAccessToken("valid-token")
                .participantsEmails(List.of("user@test.com"))
                .startTime(startTime)
                .build();

        GoogleEventResult googleResult = new GoogleEventResult();
        googleResult.setGoogleEventId("g-id");
        googleResult.setMeetLink("https://meet.google.com/xyz");

        when(securityService.getCurrentUserId()).thenReturn(UUID.randomUUID());

        when(dateTimeService.trim(any())).thenAnswer(i -> i.getArgument(0));

        when(repository.save(any(CalendarEvent.class))).thenAnswer(i -> i.getArgument(0));

        when(googleCalendarService.createEventWithMeet(any(), eq("valid-token"), anyList()))
                .thenReturn(googleResult);

        when(mapper.toDto(any())).thenReturn(dto);

        CalendarEventDto result = service.createEvent(dto);

        assertNotNull(result);
        assertEquals("https://meet.google.com/xyz", result.getGoogleMeetLink());
    }

    @Test
    void createEvent_CalculatesEndTime_FromDuration() {
        LocalDateTime start = LocalDateTime.of(2026, 5, 12, 10, 0);
        CalendarEventDto dto = CalendarEventDto.builder()
                .startTime(start)
                .duration(90.0)
                .build();

        when(securityService.getCurrentUserId()).thenReturn(UUID.randomUUID());
        when(dateTimeService.trim(any())).thenAnswer(i -> i.getArgument(0));
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));

        when(mapper.toDto(any())).thenReturn(dto);

        service.createEvent(dto);

        ArgumentCaptor<CalendarEvent> captor = ArgumentCaptor.forClass(CalendarEvent.class);
        verify(repository, atLeastOnce()).save(captor.capture());

        CalendarEvent savedEntity = captor.getValue();
        assertNotNull(savedEntity.getEndTime(), "EndTime должен быть рассчитан");
        assertEquals(start.plusMinutes(90), savedEntity.getEndTime());
    }
    // =========================
    // DELETE EVENT (2 теста)
    // =========================

    @Test
    void deleteEvent_WithGoogleCleanup_Success() {
        UUID eventId = UUID.randomUUID();
        CalendarEvent event = CalendarEvent.builder()
                .userId(UUID.randomUUID())
                .googleEventId("google-id-123")
                .googleAccessToken("token")
                .participantsEmails(List.of("dev@test.com"))
                .build();

        when(repository.findById(eventId)).thenReturn(Optional.of(event));

        service.deleteEvent(eventId);

        verify(securityService).checkOwnership(event.getUserId());
        verify(emailServiceImpl).sendEventCancelledNotification(eq(event), anyList());
        verify(googleCalendarService).deleteEvent("google-id-123", "token");
        verify(repository).delete(event);
    }

    @Test
    void deleteEvent_ThrowsNotFoundException() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThrows(CalendarEventNotFoundByIdException.class, () -> service.deleteEvent(id));
        verify(repository, never()).delete(any());
    }

    @Test
    void deleteEvent_success() {
        CalendarEvent event = new CalendarEvent();
        event.setUserId(UUID.randomUUID());

        when(repository.findById(any())).thenReturn(Optional.of(event));

        service.deleteEvent(UUID.randomUUID());

        verify(repository).delete(event);
    }

    @Test
    void deleteEvent_notFound() {
        when(repository.findById(any())).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class,
                () -> service.deleteEvent(UUID.randomUUID()));
    }


    // =========================
    // UPDATE EVENT
    // =========================

    @Test
    void updateEvent_Success_AndSendsUpdatedNotification() {
        UUID eventId = UUID.randomUUID();
        CalendarEvent existingEvent = CalendarEvent.builder()
                .userId(UUID.randomUUID())
                .title("Old Title")
                .sequence(1)
                .build();

        CalendarEventDto updateDto = CalendarEventDto.builder()
                .id(eventId)
                .title("New Title")
                .participantsEmails(List.of("boss@test.com"))
                .build();

        when(repository.findById(eventId)).thenReturn(Optional.of(existingEvent));
        when(repository.save(any())).thenReturn(existingEvent);
        when(mapper.toDto(any())).thenReturn(updateDto);

        service.updateEvent(updateDto);

        assertEquals("New Title", existingEvent.getTitle());
        assertEquals(2, existingEvent.getSequence());
        verify(emailServiceImpl).sendEventUpdatedNotification(any(), any(), any(), eq(2));
    }

    @Test
    void updateEvent_SendsCancellation_WhenParticipantsRemoved() {
        UUID eventId = UUID.randomUUID();
        List<String> oldEmails = List.of("old@test.com");
        CalendarEvent existing = CalendarEvent.builder()
                .userId(UUID.randomUUID())
                .participantsEmails(oldEmails)
                .build();

        CalendarEventDto updateDto = CalendarEventDto.builder()
                .id(eventId)
                .participantsEmails(List.of("new@test.com"))
                .build();

        when(repository.findById(eventId)).thenReturn(Optional.of(existing));
        when(repository.save(any())).thenReturn(existing);

        service.updateEvent(updateDto);

        verify(emailServiceImpl).sendEventCancelledNotification(any(), eq(oldEmails));
    }

    @Test
    void updateEvent_notFound() {
        when(repository.findById(any())).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class,
                () -> service.updateEvent(new CalendarEventDto()));
    }

    // =========================
    // UPDATE STATUS
    // =========================

    @Test
    void updateEventStatus_success() {
        CalendarEvent event = new CalendarEvent();
        event.setUserId(UUID.randomUUID());

        when(repository.findById(any())).thenReturn(Optional.of(event));
        when(repository.save(any())).thenReturn(event);
        when(mapper.toDto(any())).thenReturn(CalendarEventDto.builder().build());

        service.updateEventStatus(UUID.randomUUID(), EventStatus.COMPLETED);

        assertEquals(EventStatus.COMPLETED, event.getEventStatus());
    }

    // =========================
    // UPDATE TYPE
    // =========================

    @Test
    void updateEventType_success() {
        CalendarEvent event = new CalendarEvent();
        event.setUserId(UUID.randomUUID());

        when(repository.findById(any())).thenReturn(Optional.of(event));
        when(repository.save(any())).thenReturn(event);
        when(mapper.toDto(any())).thenReturn(CalendarEventDto.builder().build());

        service.updateEventType(UUID.randomUUID(), EventType.PERSONAL);

        assertEquals(EventType.PERSONAL, event.getEventType());
    }

    // =========================
    // UPDATE TIME
    // =========================

    @Test
    void updateEventTime_success() {
        CalendarEvent event = new CalendarEvent();
        event.setUserId(UUID.randomUUID());

        when(repository.findById(any())).thenReturn(Optional.of(event));
        when(dateTimeService.trim(any())).thenAnswer(i -> i.getArgument(0));
        when(dateTimeService.duration(any(), any())).thenReturn(60.0);
        when(repository.save(any())).thenReturn(event);
        when(mapper.toDto(any())).thenReturn(CalendarEventDto.builder().build());

        service.updateEventTime(UUID.randomUUID(),
                LocalDateTime.now(),
                LocalDateTime.now().plusHours(1));

        verify(repository).save(event);
    }

    // ============================================================
    // UPDATE STATUS / TYPE / TIME
    // ============================================================

    @Test
    void updateEventStatus_Success() {
        UUID id = UUID.randomUUID();
        CalendarEvent event = CalendarEvent.builder().userId(UUID.randomUUID()).build();
        when(repository.findById(id)).thenReturn(Optional.of(event));
        when(repository.save(any())).thenReturn(event);

        service.updateEventStatus(id, EventStatus.CANCELLED);

        assertEquals(EventStatus.CANCELLED, event.getEventStatus());
        verify(securityService).checkOwnership(event.getUserId());
    }

    @Test
    void updateEventTime_RecalculatesDuration() {
        UUID id = UUID.randomUUID();
        LocalDateTime start = LocalDateTime.now();
        LocalDateTime end = start.plusMinutes(45);
        CalendarEvent event = CalendarEvent.builder().userId(UUID.randomUUID()).build();

        when(repository.findById(id)).thenReturn(Optional.of(event));
        when(dateTimeService.trim(any())).thenAnswer(i -> i.getArgument(0));
        when(dateTimeService.duration(start, end)).thenReturn(45.0);
        when(repository.save(any())).thenReturn(event);

        service.updateEventTime(id, start, end);

        assertEquals(45.0, event.getDuration());
        verify(repository).save(event);
    }

    // ============================================================
    // HELPERS & SECURITY
    // ============================================================

    @Test
    void resolveUserId_ThrowsException_WhenNoUserIdAndNoSecurityContext() {
        CalendarEventDto dto = new CalendarEventDto();
        when(securityService.getCurrentUserId()).thenThrow(new RuntimeException("No user"));

        assertThrows(RuntimeException.class, () -> service.createEvent(dto));
    }
}