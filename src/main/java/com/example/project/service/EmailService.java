package com.example.project.service;

import com.example.project.entity.CalendarEvent;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;



    @Value("${spring.mail.username}")
    private String senderEmail;


    public void sendEventNotification(CalendarEvent event,
                                      List<String> emails,
                                      String googleMeetLink) {
        if (emails == null || emails.isEmpty()) {
            log.warn("No emails provided for notification");
            return;
        }

        for (String email : emails) {
            try {
                sendInviteEmail(email, event, googleMeetLink);
                log.info("✅ Invite email sent to {}", email);
            } catch (Exception e) {
                log.error("❌ Failed to send email to {}: {}", email, e.getMessage(), e);
            }
        }
    }

    public void sendEventNotification(CalendarEvent event, List<String> emails) {
        sendEventNotification(event, emails, null);
    }

    // ── Приватные методы ───────────────────────────────────────────

    private void sendInviteEmail(String to, CalendarEvent event, String meetLink) throws Exception {
        MimeMessage message = mailSender.createMimeMessage();

        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

        helper.setFrom(senderEmail);
        helper.setTo(to);
        helper.setSubject("📅 Приглашение: " + event.getTitle());

        helper.setText(buildHtmlBody(event, meetLink), true);

        String icsContent = buildIcsContent(event, to, meetLink);
        helper.addAttachment(
                "invite.ics",
                new org.springframework.core.io.ByteArrayResource(icsContent.getBytes("UTF-8")),
                "text/calendar; method=REQUEST; charset=UTF-8"
        );

        mailSender.send(message);
    }

    private String buildHtmlBody(CalendarEvent event, String meetLink) {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern(
                "d MMMM yyyy, HH:mm", new Locale("ru"));

        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html><html><head><meta charset='UTF-8'></head>");
        html.append("<body style='font-family: Arial, sans-serif; color: #333; background: #f9f9f9;'>");
        html.append("<div style='max-width: 600px; margin: 30px auto; background: white;");
        html.append(" border-radius: 12px; padding: 30px; box-shadow: 0 2px 8px rgba(0,0,0,0.1);'>");

        html.append("<h2 style='color: #7C3AED; margin-top: 0;'>📅 Приглашение на встречу</h2>");
        html.append("<hr style='border: none; border-top: 1px solid #E5E7EB; margin: 20px 0;'>");

        html.append("<table style='width: 100%; border-collapse: collapse;'>");

        appendRow(html, "📌 Название", event.getTitle());

        if (event.getDescription() != null && !event.getDescription().isBlank()) {
            appendRow(html, "📝 Описание", event.getDescription());
        }

        if (event.getStartTime() != null) {
            appendRow(html, "🕐 Начало", event.getStartTime().format(fmt));
        }
        if (event.getEndTime() != null) {
            appendRow(html, "🕑 Конец", event.getEndTime().format(fmt));
        }
        if (event.getTimezone() != null) {
            appendRow(html, "🌍 Часовой пояс", event.getTimezone());
        }

        html.append("</table>");

        if (meetLink != null && !meetLink.isBlank()) {
            html.append("<div style='margin: 24px 0; text-align: center;'>");
            html.append("<a href='").append(meetLink).append("' ")
                    .append("style='background-color: #7C3AED; color: white; padding: 14px 28px; ")
                    .append("text-decoration: none; border-radius: 8px; font-weight: bold; font-size: 16px;")
                    .append("display: inline-block;'>")
                    .append("🎥 Подключиться к Google Meet")
                    .append("</a>");
            html.append("<p style='color: #6B7280; font-size: 12px; margin-top: 8px;'>")
                    .append("Ссылка: <a href='").append(meetLink).append("'>").append(meetLink).append("</a>")
                    .append("</p>");
            html.append("</div>");
        }

        html.append("<hr style='border: none; border-top: 1px solid #E5E7EB; margin: 20px 0;'>");
        html.append("<p style='color: #9CA3AF; font-size: 12px; text-align: center;'>");
        html.append("Это приглашение от <b>Cally AI</b>.<br>");
        html.append("Откройте вложение <b>invite.ics</b> чтобы добавить в Apple Calendar или Outlook.");
        html.append("</p>");

        html.append("</div></body></html>");
        return html.toString();
    }

    private void appendRow(StringBuilder html, String label, String value) {
        html.append("<tr>")
                .append("<td style='padding: 8px 0; color: #6B7280; font-size: 14px; width: 140px;'>")
                .append(label).append("</td>")
                .append("<td style='padding: 8px 0; font-size: 14px; font-weight: 500;'>")
                .append(value).append("</td>")
                .append("</tr>");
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

        String now = java.time.LocalDateTime.now()
                .atZone(ZoneId.of("UTC"))
                .format(icsFormat);

        String uid = (event.getId() != null ? event.getId().toString() : UUID.randomUUID().toString())
                + "@cally.app";

        StringBuilder ics = new StringBuilder();
        ics.append("BEGIN:VCALENDAR\r\n");
        ics.append("VERSION:2.0\r\n");
        ics.append("PRODID:-//Cally AI Assistant//RU\r\n");
        ics.append("CALSCALE:GREGORIAN\r\n");
        ics.append("METHOD:REQUEST\r\n");

        ics.append("BEGIN:VEVENT\r\n");
        ics.append("UID:").append(uid).append("\r\n");
        ics.append("DTSTAMP:").append(now).append("\r\n");
        ics.append("DTSTART:").append(start).append("\r\n");
        ics.append("DTEND:").append(end).append("\r\n");
        ics.append("SUMMARY:").append(sanitize(event.getTitle())).append("\r\n");

        String description = event.getDescription() != null ? event.getDescription() : "";
        if (meetLink != null && !meetLink.isBlank()) {
            description += (description.isBlank() ? "" : "\n\n") + "Google Meet: " + meetLink;
        }
        if (!description.isBlank()) {
            ics.append("DESCRIPTION:").append(sanitize(description)).append("\r\n");
        }

        if (meetLink != null && !meetLink.isBlank()) {
            ics.append("URL:").append(meetLink).append("\r\n");
            ics.append("X-GOOGLE-HANGOUT:").append(meetLink).append("\r\n");
            ics.append("CONFERENCE;VALUE=URI:").append(meetLink).append("\r\n");
        }

        ics.append("ORGANIZER;CN=Cally AI:MAILTO:").append(senderEmail).append("\r\n");

        ics.append("ATTENDEE;CUTYPE=INDIVIDUAL;ROLE=REQ-PARTICIPANT;")
                .append("PARTSTAT=NEEDS-ACTION;RSVP=TRUE;")
                .append("CN=").append(attendeeEmail).append(":")
                .append("MAILTO:").append(attendeeEmail).append("\r\n");

        ics.append("STATUS:CONFIRMED\r\n");
        ics.append("TRANSP:OPAQUE\r\n");
        ics.append("SEQUENCE:0\r\n");
        ics.append("CLASS:PUBLIC\r\n");

        ics.append("BEGIN:VALARM\r\n");
        ics.append("ACTION:DISPLAY\r\n");
        ics.append("DESCRIPTION:Напоминание о встрече: ").append(sanitize(event.getTitle())).append("\r\n");
        ics.append("TRIGGER:-PT15M\r\n");
        ics.append("END:VALARM\r\n");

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