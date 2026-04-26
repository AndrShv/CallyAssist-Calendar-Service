package com.example.project.service;

import com.example.project.entity.CalendarEvent;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.HttpRequestInitializer;
import com.google.api.client.json.jackson2.JacksonFactory;
import com.google.api.client.util.DateTime;

import com.google.api.services.calendar.Calendar;
import com.google.api.services.calendar.model.Event;
import com.google.api.services.calendar.model.EventAttendee;
import com.google.api.services.calendar.model.EventDateTime;

import com.google.auth.http.HttpCredentialsAdapter;
import com.google.auth.oauth2.AccessToken;
import com.google.auth.oauth2.GoogleCredentials;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class GoogleCalendarService {

    public void createEvent(CalendarEvent event,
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

            EventDateTime start = new EventDateTime()
                    .setDateTime(new DateTime(event.getStartTime().toString()))
                    .setTimeZone(event.getTimezone());

            EventDateTime end = new EventDateTime()
                    .setDateTime(new DateTime(event.getEndTime().toString()))
                    .setTimeZone(event.getTimezone());

            googleEvent.setStart(start);
            googleEvent.setEnd(end);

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
                    .setSendUpdates("all")
                    .execute();

            log.info("Google event created successfully: id={}", created.getId());

        } catch (Exception e) {
            log.error("Google Calendar error: {}", e.getMessage(), e);
        }
    }
}