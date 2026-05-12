package com.example.project.service;

import com.example.project.entity.CalendarEvent;
import com.example.project.enums.IcsMethod;
import com.example.project.web.EmailWebBuilderImpl;
import jakarta.activation.DataHandler;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import jakarta.mail.util.ByteArrayDataSource;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import java.util.List;


@Service
@RequiredArgsConstructor
@Slf4j
public class EmailServiceImpl {

    private final JavaMailSender mailSender;

    private final EmailWebBuilderImpl emailWebBuilder;

    @Value("${spring.mail.username}")
    private String senderEmail;

    // ── Публичные методы ───────────────────────────────────────────

    public void sendEventNotification(CalendarEvent event,
                                      List<String> emails,
                                      String googleMeetLink) {
        send(event, emails, googleMeetLink, IcsMethod.REQUEST, "invite");
    }

    public void sendEventNotification(CalendarEvent event, List<String> emails) {
        sendEventNotification(event, emails, null);
    }

    public void sendEventUpdatedNotification(CalendarEvent event,
                                             List<String> emails,
                                             String googleMeetLink,
                                             int sequence) {
        send(event, emails, googleMeetLink, IcsMethod.REQUEST, "update", sequence);
    }

    public void sendEventCancelledNotification(CalendarEvent event, List<String> emails) {
        send(event, emails, null, IcsMethod.CANCEL, "cancel", 0);
    }



    private void send(CalendarEvent event, List<String> emails, String meetLink, IcsMethod method, String type) {
        send(event, emails, meetLink, method, type, 0);
    }

    private void send(CalendarEvent event, List<String> emails,
                      String meetLink, IcsMethod method, String type, int sequence) {

        if (emails == null || emails.isEmpty()) {
            log.warn("No emails for notification type={}", type);
            return;
        }
        emails = emails.stream().distinct().toList();

        for (String email : emails) {
            try {
                sendEmail(email, event, meetLink, method, type, sequence);
                log.info("✅ Email [{}] sent to {}", type, email);
            } catch (Exception e) {
                log.error("❌ Failed to send [{}] to {}: {}", type, email, e.getMessage(), e);
            }
        }
    }

    private void sendEmail(String to, CalendarEvent event, String meetLink,
                           IcsMethod method, String type, int sequence) throws Exception {

        String icsContent = emailWebBuilder.buildIcsContent(event, to, meetLink, method, sequence);
        String htmlBody = emailWebBuilder.buildHtmlBody(event, meetLink, type);

        MimeMessage message = mailSender.createMimeMessage();
        message.setFrom(senderEmail);
        message.setRecipients(MimeMessage.RecipientType.TO, to);
        message.setSubject(buildSubject(event, type), "UTF-8");

        MimeMultipart mixed = new MimeMultipart("mixed");

        MimeMultipart alternative = new MimeMultipart("alternative");

        MimeBodyPart htmlPart = new MimeBodyPart();
        htmlPart.setContent(htmlBody, "text/html; charset=UTF-8");
        alternative.addBodyPart(htmlPart);

        MimeBodyPart calendarPart = new MimeBodyPart();
        calendarPart.setContent(icsContent,
                "text/calendar; method=" + method.name() + "; charset=UTF-8");
        calendarPart.setHeader("Content-Transfer-Encoding", "quoted-printable"); 
        alternative.addBodyPart(calendarPart);

        MimeBodyPart alternativePart = new MimeBodyPart();
        alternativePart.setContent(alternative);
        mixed.addBodyPart(alternativePart);

        MimeBodyPart attachmentPart = new MimeBodyPart();
        attachmentPart.setDataHandler(new DataHandler(
                new ByteArrayDataSource(icsContent.getBytes("UTF-8"), "application/ics")
        ));
        attachmentPart.setFileName("invite.ics");
        attachmentPart.setDisposition(MimeBodyPart.ATTACHMENT);
        mixed.addBodyPart(attachmentPart);

        message.setContent(mixed);
        mailSender.send(message);
    }

    private String buildSubject(CalendarEvent event, String type) {
        return switch (type) {
            case "invite" -> "📅 Приглашение: " + event.getTitle();
            case "update" -> "✏️ Обновление встречи: " + event.getTitle();
            case "cancel" -> "❌ Встреча отменена: " + event.getTitle();
            default -> "📅 " + event.getTitle();
        };
    }
}