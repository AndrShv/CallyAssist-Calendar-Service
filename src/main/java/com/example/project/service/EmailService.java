package com.example.project.service;

import com.example.project.entity.CalendarEvent;
import com.example.project.enums.IcsMethod;
import jakarta.activation.DataHandler;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import jakarta.mail.util.ByteArrayDataSource;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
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

    // ── Внутренняя логика ──────────────────────────────────────────


    private void send(CalendarEvent event, List<String> emails,
                      String meetLink, IcsMethod method, String type) {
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

        String icsContent = buildIcsContent(event, to, meetLink, method, sequence);
        String htmlBody = buildHtmlBody(event, meetLink, type);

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
        calendarPart.setHeader("Content-Transfer-Encoding", "8bit");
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

    // ── HTML тело ─────────────────────────────────────────────────

    private String buildHtmlBody(CalendarEvent event, String meetLink, String type) {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("d MMMM yyyy, HH:mm", new Locale("ru"));

        String headerColor = switch (type) {
            case "cancel" -> "#EF4444";
            case "update" -> "#F59E0B";
            default -> "#7C3AED";
        };

        String headerIcon = switch (type) {
            case "cancel" -> "❌";
            case "update" -> "✏️";
            default -> "📅";
        };

        String headerText = switch (type) {
            case "cancel" -> "Встреча отменена";
            case "update" -> "Встреча обновлена";
            default -> "Приглашение на встречу";
        };

        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html><html><head><meta charset='UTF-8'></head>");
        html.append("<body style='font-family: Arial, sans-serif; color: #333; background: #f9f9f9;'>");
        html.append("<div style='max-width: 600px; margin: 30px auto; background: white;");
        html.append(" border-radius: 12px; padding: 30px; box-shadow: 0 2px 8px rgba(0,0,0,0.1);'>");

        html.append("<h2 style='color: ").append(headerColor).append("; margin-top: 0;'>")
                .append(headerIcon).append(" ").append(headerText).append("</h2>");
        html.append("<hr style='border: none; border-top: 1px solid #E5E7EB; margin: 20px 0;'>");

        if ("cancel".equals(type)) {
            html.append("<p style='color: #EF4444; font-weight: bold;'>")
                    .append("Это событие было отменено и удалено из вашего календаря.")
                    .append("</p>");
        }

        html.append("<table style='width: 100%; border-collapse: collapse;'>");
        appendRow(html, "📌 Название", event.getTitle());

        if (event.getDescription() != null && !event.getDescription().isBlank()
                && !"cancel".equals(type)) {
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

        if (meetLink != null && !meetLink.isBlank() && !"cancel".equals(type)) {
            html.append("<div style='margin: 24px 0; text-align: center;'>");
            html.append("<a href='").append(meetLink).append("' ")
                    .append("style='background-color: #7C3AED; color: white; padding: 14px 28px; ")
                    .append("text-decoration: none; border-radius: 8px; font-weight: bold; ")
                    .append("font-size: 16px; display: inline-block;'>")
                    .append("🎥 Подключиться к Google Meet")
                    .append("</a>");
            html.append("<p style='color: #6B7280; font-size: 12px; margin-top: 8px;'>")
                    .append("Ссылка: <a href='").append(meetLink).append("'>")
                    .append(meetLink).append("</a></p>");
            html.append("</div>");
        }

        html.append("<hr style='border: none; border-top: 1px solid #E5E7EB; margin: 20px 0;'>");
        html.append("<p style='color: #9CA3AF; font-size: 12px; text-align: center;'>");
        if ("cancel".equals(type)) {
            html.append("Событие автоматически удалится из вашего календаря после открытия вложения.");
        } else {
            html.append("Откройте вложение <b>invite.ics</b> для добавления в Apple Calendar или Outlook.");
        }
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

    // ── .ics builder ──────────────────────────────────────────────

    private String buildIcsContent(CalendarEvent event, String attendeeEmail,
                                   String meetLink, IcsMethod method, int sequence) {
        DateTimeFormatter icsFormat = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'");

        ZoneId zone = event.getTimezone() != null
                ? ZoneId.of(event.getTimezone())
                : ZoneId.of("Europe/Kyiv");

        String now = java.time.LocalDateTime.now()
                .atZone(ZoneId.of("UTC"))
                .format(icsFormat);

        String uid = (event.getId() != null ? event.getId().toString() : UUID.randomUUID().toString())
                + "@cally.app";

        StringBuilder ics = new StringBuilder();
        ics.append("BEGIN:VCALENDAR\r\n");
        ics.append("VERSION:2.0\r\n");
        ics.append("PRODID:-//Cally AI//RU\r\n");
        ics.append("CALSCALE:GREGORIAN\r\n");
        ics.append("METHOD:").append(method.name()).append("\r\n");

        ics.append("BEGIN:VEVENT\r\n");
        ics.append("UID:").append(uid).append("\r\n");
        ics.append("DTSTAMP:").append(now).append("\r\n");

        if (event.getStartTime() != null) {
            String start = event.getStartTime()
                    .atZone(zone).withZoneSameInstant(ZoneId.of("UTC"))
                    .format(icsFormat);
            ics.append("DTSTART:").append(start).append("\r\n");
        }
        if (event.getEndTime() != null) {
            String end = event.getEndTime()
                    .atZone(zone).withZoneSameInstant(ZoneId.of("UTC"))
                    .format(icsFormat);
            ics.append("DTEND:").append(end).append("\r\n");
        }

        ics.append("SUMMARY:").append(sanitize(event.getTitle())).append("\r\n");

        if (method == IcsMethod.CANCEL) {
            ics.append("STATUS:CANCELLED\r\n");
        } else {
            ics.append("STATUS:CONFIRMED\r\n");
        }

        ics.append("ORGANIZER;CN=Cally AI:MAILTO:").append(senderEmail).append("\r\n");

        if (method == IcsMethod.CANCEL) {
            ics.append("ATTENDEE;CUTYPE=INDIVIDUAL;ROLE=REQ-PARTICIPANT;")
                    .append("PARTSTAT=DECLINED;RSVP=FALSE;")
                    .append("CN=").append(attendeeEmail).append(":")
                    .append("MAILTO:").append(attendeeEmail).append("\r\n");
        } else {
            ics.append("ATTENDEE;CUTYPE=INDIVIDUAL;ROLE=REQ-PARTICIPANT;")
                    .append("PARTSTAT=NEEDS-ACTION;RSVP=TRUE;")
                    .append("CN=").append(attendeeEmail).append(":")
                    .append("MAILTO:").append(attendeeEmail).append("\r\n");
        }

        ics.append("SEQUENCE:").append(sequence).append("\r\n");
        ics.append("TRANSP:OPAQUE\r\n");
        ics.append("CLASS:PUBLIC\r\n");

        if (method != IcsMethod.CANCEL) {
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

            ics.append("BEGIN:VALARM\r\n");
            ics.append("ACTION:DISPLAY\r\n");
            ics.append("DESCRIPTION:Напоминание: ").append(sanitize(event.getTitle())).append("\r\n");
            ics.append("TRIGGER:-PT15M\r\n");
            ics.append("END:VALARM\r\n");
        }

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