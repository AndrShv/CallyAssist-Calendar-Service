package com.example.project.service;
import com.example.project.entity.CalendarEvent;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.List;


import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(org.mockito.junit.jupiter.MockitoExtension.class)
class EmailServiceImplTest {

    @Mock
    private JavaMailSender mailSender;

    @InjectMocks
    private EmailServiceImpl emailServiceImpl;

    // =========================
    // sendEventNotification (5 тестов)
    // =========================

    @Test
    void shouldSendEmailToAllParticipants() {
        CalendarEvent event = buildEvent();

        List<String> emails = List.of("a@test.com", "b@test.com");

        emailServiceImpl.sendEventNotification(event, emails);

        verify(mailSender, times(2)).send(any(SimpleMailMessage.class));
    }

    @Test
    void shouldNotSendWhenEmailsNull() {
        CalendarEvent event = buildEvent();

        emailServiceImpl.sendEventNotification(event, null);

        verify(mailSender, never()).send((MimeMessage) any());
    }

    @Test
    void shouldNotSendWhenEmailsEmpty() {
        CalendarEvent event = buildEvent();

        emailServiceImpl.sendEventNotification(event, List.of());

        verify(mailSender, never()).send((MimeMessage) any());
    }

    @Test
    void shouldHandleExceptionAndContinue() {
        CalendarEvent event = buildEvent();

        List<String> emails = List.of("a@test.com", "b@test.com");

        doThrow(new RuntimeException())
                .when(mailSender)
                .send(any(SimpleMailMessage.class));

        assertDoesNotThrow(() ->
                emailServiceImpl.sendEventNotification(event, emails)
        );

        verify(mailSender, times(2)).send(any(SimpleMailMessage.class));    }

    @Test
    void shouldBuildCorrectEmailContent() {
        CalendarEvent event = buildEvent();

        List<String> emails = List.of("test@test.com");

        ArgumentCaptor<SimpleMailMessage> captor =
                ArgumentCaptor.forClass(SimpleMailMessage.class);

        emailServiceImpl.sendEventNotification(event, emails);

        verify(mailSender).send(captor.capture());

        SimpleMailMessage sent = captor.getValue();

        assertEquals("test@test.com", sent.getTo()[0]);
        assertTrue(sent.getSubject().contains("Приглашение"));
        assertTrue(sent.getText().contains("Test Event"));
        assertTrue(sent.getText().contains("Описание теста"));
    }

    // =========================
    // helper
    // =========================

    private CalendarEvent buildEvent() {
        return CalendarEvent.builder()
                .title("Test Event")
                .description("Описание теста")
                .startTime(LocalDateTime.of(2026, 4, 27, 15, 0))
                .endTime(LocalDateTime.of(2026, 4, 27, 16, 0))
                .build();
    }
}