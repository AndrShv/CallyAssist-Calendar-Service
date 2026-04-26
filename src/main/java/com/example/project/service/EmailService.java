package com.example.project.service;


import com.example.project.entity.CalendarEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;

    public void sendEventNotification(CalendarEvent event, List<String> emails) {

        if (emails == null || emails.isEmpty()) {
            log.warn("No emails provided for notification");
            return;
        }

        for (String email : emails) {
            try {
                SimpleMailMessage message = new SimpleMailMessage();

                message.setTo(email);
                message.setSubject("📅 Приглашение на встречу: " + event.getTitle());

                String text = buildEmailText(event);

                message.setText(text);

                mailSender.send(message);

                log.info("Email sent to {}", email);

            } catch (Exception e) {
                log.error("Failed to send email to {}: {}", email, e.getMessage());
            }
        }
    }

    private String buildEmailText(CalendarEvent event) {

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

        return "Вас пригласили на встречу\n\n" +
                "Название: " + event.getTitle() + "\n" +
                "Описание: " + event.getDescription() + "\n" +
                "Начало: " + event.getStartTime().format(formatter) + "\n" +
                "Конец: " + event.getEndTime().format(formatter) + "\n\n" +
                "Добавьте событие в календарь.";
    }
}
