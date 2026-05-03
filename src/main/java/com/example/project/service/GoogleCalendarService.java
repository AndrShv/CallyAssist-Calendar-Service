package com.example.project.service;

import com.example.project.entity.CalendarEvent;
import com.google.api.client.googleapis.auth.oauth2.GoogleCredential;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.HttpRequestInitializer;
import com.google.api.client.json.jackson2.JacksonFactory;
import com.google.api.client.util.DateTime;
import com.google.api.services.calendar.Calendar;
import com.google.api.services.calendar.model.*;
import com.google.auth.http.HttpCredentialsAdapter;
import com.google.auth.oauth2.AccessToken;
import com.google.auth.oauth2.GoogleCredentials;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class GoogleCalendarService {
    

    public String createEvent(CalendarEvent event,
                              String accessToken,
                              List<String> participantEmails) {

        try {
            HttpRequestInitializer requestInitializer =
                    new HttpCredentialsAdapter(
                            GoogleCredentials.create(new AccessToken(accessToken, null))
                    );

            Calendar service = new Calendar.Builder(
                    GoogleNetHttpTransport.newTrustedTransport(),
                    JacksonFactory.getDefaultInstance(),
                    requestInitializer
            ).setApplicationName("Cally").build();

            Event googleEvent = new Event()
                    .setSummary(event.getTitle())
                    .setDescription(event.getDescription());

            ConferenceData conferenceData = new ConferenceData()
                    .setCreateRequest(new CreateConferenceRequest()
                            .setRequestId(UUID.randomUUID().toString())
                            .setConferenceSolutionKey(new ConferenceSolutionKey().setType("hangoutsMeet")));
            googleEvent.setConferenceData(conferenceData);

            ZoneId zoneId = event.getTimezone() != null ? ZoneId.of(event.getTimezone()) : ZoneId.of("Europe/Kyiv");

            DateTime startDateTime = new DateTime(
                    Date.from(event.getStartTime().atZone(zoneId).toInstant())
            );
            DateTime endDateTime = new DateTime(
                    Date.from(event.getEndTime().atZone(zoneId).toInstant())
            );

            googleEvent.setStart(new EventDateTime().setDateTime(startDateTime));
            googleEvent.setEnd(new EventDateTime().setDateTime(endDateTime));

            if (participantEmails != null && !participantEmails.isEmpty()) {
                List<EventAttendee> attendees = participantEmails.stream()
                        .map(email -> new EventAttendee()
                                .setEmail(email)
                                .setResponseStatus("needsAction"))
                        .collect(Collectors.toList());
                googleEvent.setAttendees(attendees);
                log.info("Added {} attendees", attendees.size());
            }

            Event created = service.events()
                    .insert("primary", googleEvent)
                    .setConferenceDataVersion(1)
                    .setSendUpdates("all")
                    .execute();

            log.info("Google event created successfully: id={}, Meet link: {}",
                    created.getId(), created.getHangoutLink());

            return created.getId();

        } catch (Exception e) {
            log.error("Google Calendar error: {}", e.getMessage(), e);
            return null;
        }
    }

    public void updateEvent(CalendarEvent event,
                            String accessToken,
                            List<String> participantEmails) {
        try {
            Calendar service = buildCalendarService(accessToken);

            Event googleEvent = new Event()
                    .setSummary(event.getTitle())
                    .setDescription(event.getDescription());

            ZoneId zoneId = event.getTimezone() != null
                    ? ZoneId.of(event.getTimezone())
                    : ZoneId.of("Europe/Kyiv");

            DateTime start = new DateTime(
                    Date.from(event.getStartTime().atZone(zoneId).toInstant())
            );
            DateTime end = new DateTime(
                    Date.from(event.getEndTime().atZone(zoneId).toInstant())
            );

            googleEvent.setStart(new EventDateTime().setDateTime(start));
            googleEvent.setEnd(new EventDateTime().setDateTime(end));

            if (participantEmails != null && !participantEmails.isEmpty()) {
                List<EventAttendee> attendees = participantEmails.stream()
                        .map(email -> new EventAttendee().setEmail(email))
                        .toList();
                googleEvent.setAttendees(attendees);
            }

            service.events()
                    .update("primary", event.getGoogleEventId(), googleEvent)
                    .setSendUpdates("all")
                    .execute();

            log.info("✅ Google event UPDATED: {}", event.getGoogleEventId());

        } catch (Exception e) {
            log.error("❌ Google update error: {}", e.getMessage(), e);
        }
    }

    public void deleteEvent(String googleEventId, String accessToken) {
        if (googleEventId == null || googleEventId.isBlank()) {
            log.warn("Cannot delete event: googleEventId is null or empty");
            return;
        }

        try {
            Calendar service = buildCalendarService(accessToken);
            service.events().delete("primary", googleEventId).execute();

            log.info("✅ Google event deleted successfully: {}", googleEventId);
        } catch (Exception e) {
            log.error("❌ Error deleting Google event {}: {}", googleEventId, e.getMessage());
        }
    }
    @Data
    @AllArgsConstructor
    public static class GoogleEventResult {
        private String googleEventId;
        private String meetLink;
    }

    public GoogleEventResult createEventWithMeet(CalendarEvent event,
                                                 String accessToken,
                                                 List<String> participantEmails) {
        try {
            Calendar service = buildCalendarService(accessToken);

            Event googleEvent = new Event()
                    .setSummary(event.getTitle())
                    .setDescription(event.getDescription());

            ConferenceData conferenceData = new ConferenceData()
                    .setCreateRequest(new CreateConferenceRequest()
                            .setRequestId(UUID.randomUUID().toString())
                            .setConferenceSolutionKey(new ConferenceSolutionKey().setType("hangoutsMeet")));
            googleEvent.setConferenceData(conferenceData);

            // 4. Настройка времени
            ZoneId zoneId = event.getTimezone() != null ? ZoneId.of(event.getTimezone()) : ZoneId.of("Europe/Kyiv");
            DateTime startDateTime = new DateTime(Date.from(event.getStartTime().atZone(zoneId).toInstant()));
            DateTime endDateTime = new DateTime(Date.from(event.getEndTime().atZone(zoneId).toInstant()));

            googleEvent.setStart(new EventDateTime().setDateTime(startDateTime));
            googleEvent.setEnd(new EventDateTime().setDateTime(endDateTime));

            // 5. Добавление участников
            if (participantEmails != null && !participantEmails.isEmpty()) {
                List<EventAttendee> attendees = participantEmails.stream()
                        .map(email -> new EventAttendee().setEmail(email).setResponseStatus("needsAction"))
                        .collect(Collectors.toList());
                googleEvent.setAttendees(attendees);
                log.info("Added {} attendees to Google Event", attendees.size());
            }

            // 6. Выполнение запроса
            Event created = service.events()
                    .insert("primary", googleEvent)
                    .setConferenceDataVersion(1) // Важно для Meet
                    .setSendUpdates("all")
                    .execute();

            log.info("✅ Google event created: id={}, Meet: {}", created.getId(), created.getHangoutLink());

            return new GoogleEventResult(created.getId(), created.getHangoutLink());

        } catch (Exception e) {
            log.error("❌ Google Calendar creation error: {}", e.getMessage(), e);
            return null;
        }
    }

    private Calendar buildCalendarService(String accessToken) throws Exception {
        String cleanToken = accessToken.replace("Bearer ", "").trim();

        GoogleCredential credential = new GoogleCredential().setAccessToken(cleanToken);

        return new Calendar.Builder(
                GoogleNetHttpTransport.newTrustedTransport(),
                JacksonFactory.getDefaultInstance(),
                credential
        ).setApplicationName("Cally").build();
    }

}