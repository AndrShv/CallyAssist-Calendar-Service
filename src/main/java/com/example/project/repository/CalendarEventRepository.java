package com.example.project.repository;


import com.example.project.entity.CalendarEvent;
import com.example.project.enums.EventStatus;
import com.example.project.enums.EventType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;


import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CalendarEventRepository extends JpaRepository<CalendarEvent, UUID> {
     Optional<CalendarEvent> findByUserId(UUID userId);

    Optional<CalendarEvent> findByEventStatus(EventStatus eventStatus);

    Optional<CalendarEvent> findByEventType(EventType eventType);

    List<CalendarEvent> findAllByEventStatus(EventStatus status);

    List<CalendarEvent> findAllByEventType(EventType type);

    List<CalendarEvent> findAllByUserId(UUID userId);
}
