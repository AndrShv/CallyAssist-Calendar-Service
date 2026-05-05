package com.example.project.entity;


import com.example.project.enums.EventStatus;
import com.example.project.enums.EventType;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Table(name = "calendar_events")
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Entity
public class CalendarEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "title", columnDefinition = "TEXT", nullable = false, length = 255)
    private String title;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;


    @Column(name = "user_id", columnDefinition = "BINARY(16)", nullable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_status", nullable = false)
    private EventStatus eventStatus = EventStatus.PLANNED;;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false)
    private EventType eventType = EventType.TASK;


    @Column(name = "start_time", nullable = false)
    private LocalDateTime startTime ;

    @Column(name = "end_time", nullable = false)
    private LocalDateTime endTime;

    @Column(name = "duration", nullable = false)
    private Double duration;

    @Column(name = "google_event_id")
    private String googleEventId;


    @Column(name = "timezone")
    private String timezone;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt ;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt ;

    @Column(nullable = false)
    private int sequence = 0;


    @ElementCollection
    @CollectionTable(name = "event_participants", joinColumns = @JoinColumn(name = "event_id"))
    @Column(name = "email")
    private List<String> participantsEmails;


    @Column(name = "google_access_token", columnDefinition = "TEXT")
    private String googleAccessToken;


    @Column(unique = true)
    private String requestId;

}
