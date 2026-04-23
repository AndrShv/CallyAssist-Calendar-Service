package com.example.project.entity;


import com.example.project.enums.EventStatus;
import com.example.project.enums.EventType;
import io.minio.EnableObjectLegalHoldArgs;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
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
    private EventStatus eventStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false)
    private EventType eventType;


    @Column(name = "start_time", nullable = false)
    private LocalDateTime startTime ;

    @Column(name = "end_time", nullable = false)
    private LocalDateTime endTime;

    @Column(name = "duration", nullable = false)
    private Double duration;

    @Column(name = "timezone")
    private String timezone;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt ;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt ;

}
