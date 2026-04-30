package com.example.project.service;

import com.example.project.dto.CalendarEventDto;
import com.example.project.entity.CalendarEvent;
import com.example.project.enums.EventStatus;
import com.example.project.enums.EventType;
import com.example.project.helpers.SecurityCheckerServiceImpl;
import com.example.project.mappers.CalendarEventMapper;
import com.example.project.repository.CalendarEventRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(org.mockito.junit.jupiter.MockitoExtension.class)
class CalendarEventQueryServiceImplTest {

    @Mock private CalendarEventRepository repository;
    @Mock private CalendarEventMapper mapper;
    @Mock private SecurityCheckerServiceImpl securityService;

    @InjectMocks
    private CalendarEventQueryServiceImpl service;

    // =========================
    // getById (5 тестов)
    // =========================

    @Test
    void getById_success() {
        CalendarEvent event = new CalendarEvent();
        CalendarEventDto dto = CalendarEventDto.builder().build();

        when(repository.findById(any())).thenReturn(Optional.of(event));
        when(mapper.toDto(event)).thenReturn(dto);

        CalendarEventDto result = service.getById(UUID.randomUUID());

        assertNotNull(result);
    }

    @Test
    void getById_notFound() {
        when(repository.findById(any())).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class,
                () -> service.getById(UUID.randomUUID()));
    }

    @Test
    void getById_mapperCalled() {
        CalendarEvent event = new CalendarEvent();

        when(repository.findById(any())).thenReturn(Optional.of(event));
        when(mapper.toDto(any())).thenReturn(CalendarEventDto.builder().build());

        service.getById(UUID.randomUUID());

        verify(mapper).toDto(event);
    }

    @Test
    void getById_repositoryCalled() {
        when(repository.findById(any()))
                .thenReturn(Optional.of(new CalendarEvent()));

        when(mapper.toDto(any()))
                .thenReturn(CalendarEventDto.builder().build());

        service.getById(UUID.randomUUID());

        verify(repository).findById(any());
    }

    @Test
    void getById_returnsCorrectDto() {
        CalendarEvent event = new CalendarEvent();
        CalendarEventDto dto = CalendarEventDto.builder()
                .title("Test")
                .build();

        when(repository.findById(any())).thenReturn(Optional.of(event));
        when(mapper.toDto(any())).thenReturn(dto);

        CalendarEventDto result = service.getById(UUID.randomUUID());

        assertEquals("Test", result.getTitle());
    }

    // =========================
    // getByCurrentUser (5 тестов)
    // =========================

    @Test
    void getByCurrentUser_success() {
        UUID userId = UUID.randomUUID();

        when(securityService.getCurrentUserId()).thenReturn(userId);
        when(repository.findAllByUserId(userId))
                .thenReturn(List.of(new CalendarEvent()));
        when(mapper.toDto(any())).thenReturn(CalendarEventDto.builder().build());

        List<CalendarEventDto> result = service.getByCurrentUser();

        assertEquals(1, result.size());
    }

    @Test
    void getByCurrentUser_empty() {
        UUID userId = UUID.randomUUID();

        when(securityService.getCurrentUserId()).thenReturn(userId);
        when(repository.findAllByUserId(userId)).thenReturn(List.of());

        List<CalendarEventDto> result = service.getByCurrentUser();

        assertTrue(result.isEmpty());
    }

    @Test
    void getByCurrentUser_securityCalled() {
        when(securityService.getCurrentUserId()).thenReturn(UUID.randomUUID());
        when(repository.findAllByUserId(any())).thenReturn(List.of());

        service.getByCurrentUser();

        verify(securityService).getCurrentUserId();
    }

    @Test
    void getByCurrentUser_repositoryCalled() {
        UUID userId = UUID.randomUUID();

        when(securityService.getCurrentUserId()).thenReturn(userId);
        when(repository.findAllByUserId(userId)).thenReturn(List.of());

        service.getByCurrentUser();

        verify(repository).findAllByUserId(userId);
    }

    @Test
    void getByCurrentUser_mapperCalledForEach() {
        UUID userId = UUID.randomUUID();

        when(securityService.getCurrentUserId()).thenReturn(userId);
        when(repository.findAllByUserId(userId))
                .thenReturn(List.of(new CalendarEvent(), new CalendarEvent()));
        when(mapper.toDto(any())).thenReturn(CalendarEventDto.builder().build());

        service.getByCurrentUser();

        verify(mapper, times(2)).toDto(any());
    }

    // =========================
    // getByStatus (5 тестов)
    // =========================

    @Test
    void getByStatus_success() {
        when(repository.findAllByEventStatus(any()))
                .thenReturn(List.of(new CalendarEvent()));
        when(mapper.toDto(any())).thenReturn(CalendarEventDto.builder().build());

        List<CalendarEventDto> result = service.getByStatus(EventStatus.PLANNED);

        assertEquals(1, result.size());
    }

    @Test
    void getByStatus_empty() {
        when(repository.findAllByEventStatus(any())).thenReturn(List.of());

        List<CalendarEventDto> result = service.getByStatus(EventStatus.PLANNED);

        assertTrue(result.isEmpty());
    }

    @Test
    void getByStatus_repositoryCalled() {
        service.getByStatus(EventStatus.COMPLETED);

        verify(repository).findAllByEventStatus(EventStatus.COMPLETED);
    }

    @Test
    void getByStatus_mapperCalled() {
        when(repository.findAllByEventStatus(any()))
                .thenReturn(List.of(new CalendarEvent()));
        when(mapper.toDto(any())).thenReturn(CalendarEventDto.builder().build());

        service.getByStatus(EventStatus.PLANNED);

        verify(mapper).toDto(any());
    }

    @Test
    void getByStatus_multipleEvents() {
        when(repository.findAllByEventStatus(any()))
                .thenReturn(List.of(new CalendarEvent(), new CalendarEvent()));
        when(mapper.toDto(any())).thenReturn(CalendarEventDto.builder().build());

        List<CalendarEventDto> result = service.getByStatus(EventStatus.PLANNED);

        assertEquals(2, result.size());
    }

    // =========================
    // getByType (5 тестов)
    // =========================

    @Test
    void getByType_success() {
        when(repository.findAllByEventType(any()))
                .thenReturn(List.of(new CalendarEvent()));
        when(mapper.toDto(any())).thenReturn(CalendarEventDto.builder().build());

        List<CalendarEventDto> result = service.getByType(EventType.MEETING);

        assertEquals(1, result.size());
    }

    @Test
    void getByType_empty() {
        when(repository.findAllByEventType(any())).thenReturn(List.of());

        List<CalendarEventDto> result = service.getByType(EventType.MEETING);

        assertTrue(result.isEmpty());
    }

    @Test
    void getByType_repositoryCalled() {
        service.getByType(EventType.PERSONAL);

        verify(repository).findAllByEventType(EventType.PERSONAL);
    }

    @Test
    void getByType_mapperCalled() {
        when(repository.findAllByEventType(any()))
                .thenReturn(List.of(new CalendarEvent()));
        when(mapper.toDto(any())).thenReturn(CalendarEventDto.builder().build());

        service.getByType(EventType.MEETING);

        verify(mapper).toDto(any());
    }

    @Test
    void getByType_multipleEvents() {
        when(repository.findAllByEventType(any()))
                .thenReturn(List.of(new CalendarEvent(), new CalendarEvent()));
        when(mapper.toDto(any())).thenReturn(CalendarEventDto.builder().build());

        List<CalendarEventDto> result = service.getByType(EventType.MEETING);

        assertEquals(2, result.size());
    }
}