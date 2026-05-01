package com.example.project.service;

import com.example.project.entity.CalendarEvent;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;
    
    public void sendEventNotification(CalendarEvent event,
                                      List<String> emails,
                                      String googleMeetLink) {
        if (emails == null || emails.isEmpty()) {
            log.warn("No emails provided for notification");
            return;
        }

        for (String email : emails) {
            try {
                sendHtmlEmail(email, event, googleMeetLink);
                log.info("✅ Email sent to {}", email);
            } catch (Exception e) {
                log.error("❌ Failed to send email to {}: {}", email, e.getMessage());
            }
        }
    }

    public void sendEventNotification(CalendarEvent event, List<String> emails) {
        sendEventNotification(event, emails, null);
    }

    // ── Приватные методы ───────────────────────────────────────────

    private void sendHtmlEmail(String to, CalendarEvent event, String meetLink) throws Exception {
        MimeMessage message = mailSender.createMimeMessage();

        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

        helper.setTo(to);
        helper.setSubject("📅 Приглашение: " + event.getTitle());

        String html = buildHtmlBody(event, meetLink);
        helper.setText(html, true);

        String icsContent = buildIcsContent(event, to, meetLink);
        helper.addAttachment(
                "event.ics",
                new org.springframework.core.io.ByteArrayResource(icsContent.getBytes()),
                "text/calendar"
        );

        mailSender.send(message);
    }

    private String buildHtmlBody(CalendarEvent event, String meetLink) {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd MMMM yyyy, HH:mm",
                new java.util.Locale("ru"));

        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html><html><body style='font-family: Arial, sans-serif; color: #333;'>");
        html.append("<div style='max-width: 600px; margin: 0 auto; padding: 20px;'>");

        html.append("<h2 style='color: #7C3AED;'>📅 Приглашение на встречу</h2>");
        html.append("<hr style='border: 1px solid #E5E7EB;'>");

        html.append("<p><b>Название:</b> ").append(event.getTitle()).append("</p>");
        if (event.getDescription() != null && !event.getDescription().isBlank()) {
            html.append("<p><b>Описание:</b> ").append(event.getDescription()).append("</p>");
        }
        html.append("<p><b>Начало:</b> ").append(event.getStartTime().format(fmt)).append("</p>");
        html.append("<p><b>Конец:</b> ").append(event.getEndTime().format(fmt)).append("</p>");

        if (event.getTimezone() != null) {
            html.append("<p><b>Часовой пояс:</b> ").append(event.getTimezone()).append("</p>");
        }

        if (meetLink != null && !meetLink.isBlank()) {
            html.append("<br>");
            html.append("<a href='").append(meetLink).append("' ")
                    .append("style='background-color: #7C3AED; color: white; padding: 12px 24px; ")
                    .append("text-decoration: none; border-radius: 8px; font-weight: bold; display: inline-block;'>")
                    .append("🎥 Подключиться к Google Meet")
                    .append("</a>");
            html.append("<p style='color: #6B7280; font-size: 12px;'>Ссылка: ").append(meetLink).append("</p>");
        }

        html.append("<br><hr style='border: 1px solid #E5E7EB;'>");
        html.append("<p style='color: #6B7280; font-size: 12px;'>")
                .append("Это приглашение от Cally AI Assistant.<br>")
                .append("Откройте вложение event.ics чтобы добавить событие в Apple Calendar или Outlook.")
                .append("</p>");

        html.append("</div></body></html>");
        return html.toString();
    }


    private String buildIcsContent(CalendarEvent event, String attendeeEmail, String meetLink) {
        DateTimeFormatter icsFormat = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'");

        ZoneId zone = event.getTimezone() != null
                ? ZoneId.of(event.getTimezone())
                : ZoneId.of("Europe/Kyiv");

        String start = event.getStartTime()
                .atZone(zone)
                .withZoneSameInstant(ZoneId.of("UTC"))
                .format(icsFormat);

        String end = event.getEndTime()
                .atZone(zone)
                .withZoneSameInstant(ZoneId.of("UTC"))
                .format(icsFormat);

        StringBuilder ics = new StringBuilder();
        ics.append("BEGIN:VCALENDAR\r\n");
        ics.append("VERSION:2.0\r\n");
        ics.append("PRODID:-//Cally AI//EN\r\n");
        ics.append("CALSCALE:GREGORIAN\r\n");
        ics.append("METHOD:REQUEST\r\n");

        ics.append("BEGIN:VEVENT\r\n");
        ics.append("UID:").append(event.getId() != null ? event.getId() : UUID.randomUUID()).append("@cally.app\r\n");
        ics.append("DTSTART:").append(start).append("\r\n");
        ics.append("DTEND:").append(end).append("\r\n");
        ics.append("SUMMARY:").append(sanitize(event.getTitle())).append("\r\n");

        if (event.getDescription() != null) {
            String desc = event.getDescription();
            if (meetLink != null) {
                desc += "\n\nGoogle Meet: " + meetLink;
            }
            ics.append("DESCRIPTION:").append(sanitize(desc)).append("\r\n");
        }

        if (meetLink != null) {
            ics.append("URL:").append(meetLink).append("\r\n");
            ics.append("X-GOOGLE-HANGOUT:").append(meetLink).append("\r\n");
        }

        ics.append("ORGANIZER:MAILTO:noreply@cally.app\r\n");
        ics.append("ATTENDEE;RSVP=FALSE;PARTSTAT=ACCEPTED:MAILTO:").append(attendeeEmail).append("\r\n");

        ics.append("STATUS:CONFIRMED\r\n");
        ics.append("SEQUENCE:0\r\n");
        ics.append("END:VEVENT\r\n");
        ics.append("END:VCALENDAR\r\n");

        return ics.toString();
    }


    private String sanitize(String text) {
        if (text == null) return "";
        return text
                .replace("\\", "\\\\")
                .replace(";", "\\;")
                .replace(",", "\\,")
                .replace("\n", "\\n")
                .replace("\r", "");
    }
}