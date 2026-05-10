package com.example.project.service;

import com.example.project.dto.CalendarEventDto;
import com.example.project.entity.CalendarEvent;
import com.example.project.enums.EventStatus;
import com.example.project.enums.EventType;
import com.example.project.helpers.DateTimeService;
import com.example.project.helpers.SecurityCheckerServiceImpl;
import com.example.project.mappers.CalendarEventMapper;
import com.example.project.repository.CalendarEventRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(org.mockito.junit.jupiter.MockitoExtension.class)
class CalendarEventCommandServiceImplTest {

    @Mock private CalendarEventRepository repository;
    @Mock private CalendarEventMapper mapper;
    @Mock private SecurityCheckerServiceImpl securityService;
    @Mock private DateTimeService dateTimeService;
    @Mock private GoogleCalendarService googleCalendarService;
    @Mock private EmailServiceImpl emailServiceImpl;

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

        verify(googleCalendarService).createEvent(any(), any(), any());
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

        verify(emailServiceImpl).sendEventNotification(any(), any());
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

        doThrow(new RuntimeException()).when(googleCalendarService)
                .createEvent(any(), any(), any());

        assertDoesNotThrow(() -> service.createEvent(dto));
    }

    // =========================
    // DELETE EVENT (2 теста)
    // =========================
/*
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
    
 */

    // =========================
    // UPDATE EVENT
    // =========================

    @Test
    void updateEvent_success() {
        CalendarEvent event = new CalendarEvent();
        event.setUserId(UUID.randomUUID());

        CalendarEventDto dto = CalendarEventDto.builder()
                .id(UUID.randomUUID())
                .title("Updated")
                .startTime(LocalDateTime.now())
                .endTime(LocalDateTime.now().plusHours(1))
                .build();

        when(repository.findById(any())).thenReturn(Optional.of(event));
        when(dateTimeService.trim(any())).thenAnswer(i -> i.getArgument(0));
        when(dateTimeService.duration(any(), any())).thenReturn(60.0);
        when(repository.save(any())).thenReturn(event);
        when(mapper.toDto(any())).thenReturn(dto);

        CalendarEventDto result = service.updateEvent(dto);

        assertEquals("Updated", result.getTitle());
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
}