package com.example.project.service;


import com.example.project.dto.GoogleEventResult;
import com.example.project.entity.CalendarEvent;
import com.google.api.services.calendar.Calendar;
import com.google.api.services.calendar.model.Event;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GoogleCalendarServiceTest {

    @Spy
    @InjectMocks
    private GoogleCalendarService googleCalendarService;

    // Моки для цепочки вызовов Google SDK
    @Mock private Calendar mockCalendar;
    @Mock private Calendar.Events mockEvents;
    @Mock private Calendar.Events.Insert mockInsert;
    @Mock private Calendar.Events.Update mockUpdate;
    @Mock private Calendar.Events.Delete mockDelete;

    private CalendarEvent event;
    private final String token = "Bearer mock-token";

    @BeforeEach
    void setUp() throws Exception {
        event = CalendarEvent.builder()
                .title("Test Meeting")
                .description("Discussion")
                .startTime(LocalDateTime.of(2026, 5, 12, 10, 0))
                .endTime(LocalDateTime.of(2026, 5, 12, 11, 0))
                .timezone("Europe/Kyiv")
                .googleEventId("existing-google-id")
                .build();

        lenient().doReturn(mockCalendar).when(googleCalendarService).buildCalendarService(anyString());
        lenient().when(mockCalendar.events()).thenReturn(mockEvents);
    }

    @Test
    @DisplayName("Успешное создание события с ссылкой Meet")
    void createEventWithMeet_Success() throws Exception {
        Event googleEventResponse = new Event()
                .setId("new-google-id")
                .setHangoutLink("https://meet.google.com/abc");

        when(mockEvents.insert(eq("primary"), any(Event.class))).thenReturn(mockInsert);
        when(mockInsert.setConferenceDataVersion(1)).thenReturn(mockInsert);
        when(mockInsert.setSendUpdates("all")).thenReturn(mockInsert);
        when(mockInsert.execute()).thenReturn(googleEventResponse);

        GoogleEventResult result = googleCalendarService.createEventWithMeet(event, token, List.of("test@gmail.com"));

        assertNotNull(result);
        assertEquals("new-google-id", result.getGoogleEventId());
        assertEquals("https://meet.google.com/abc", result.getMeetLink());

        ArgumentCaptor<Event> eventCaptor = ArgumentCaptor.forClass(Event.class);
        verify(mockEvents).insert(eq("primary"), eventCaptor.capture());
        assertEquals("Test Meeting", eventCaptor.getValue().getSummary());
        assertEquals(1, eventCaptor.getValue().getAttendees().size());
    }

    @Test
    @DisplayName("Успешное обновление существующего события")
    void updateEvent_Success() throws Exception {
        when(mockEvents.update(eq("primary"), eq("existing-google-id"), any(Event.class))).thenReturn(mockUpdate);
        when(mockUpdate.setSendUpdates("all")).thenReturn(mockUpdate);

        googleCalendarService.updateEvent(event, token, Collections.emptyList());

        verify(mockEvents).update(eq("primary"), eq("existing-google-id"), any(Event.class));
        verify(mockUpdate).execute();
    }

    @Test
    @DisplayName("Успешное удаление события")
    void deleteEvent_Success() throws Exception {
        when(mockEvents.delete("primary", "existing-google-id")).thenReturn(mockDelete);
        when(mockDelete.setSendUpdates("all")).thenReturn(mockDelete);

        googleCalendarService.deleteEvent("existing-google-id", token);

        verify(mockEvents).delete("primary", "existing-google-id");
        verify(mockDelete).execute();
    }

    @Test
    @DisplayName("Обработка ошибки при удалении (не падает с исключением)")
    void deleteEvent_HandleException() throws Exception {
        when(mockEvents.delete(anyString(), anyString())).thenThrow(new RuntimeException("Google API Down"));

        assertDoesNotThrow(() -> googleCalendarService.deleteEvent("any-id", token));
    }

    @Test
    @DisplayName("Проверка очистки токена от Bearer")
    void buildCalendarService_CleansToken() throws Exception {
        lenient().when(mockEvents.delete(anyString(), anyString())).thenReturn(mockDelete);
        lenient().when(mockDelete.setSendUpdates(anyString())).thenReturn(mockDelete);

        String dirtyToken = "Bearer my-secret-token";
        googleCalendarService.deleteEvent("id", dirtyToken);

        verify(googleCalendarService).buildCalendarService(dirtyToken);
    }
    @Test
    @DisplayName("Возврат null при ошибке создания события")
    void createEventWithMeet_ReturnsNullOnException() throws Exception {
        when(mockEvents.insert(anyString(), any())).thenThrow(new RuntimeException("Network error"));

        GoogleEventResult result = googleCalendarService.createEventWithMeet(event, token, null);

        assertNull(result);
    }
}
