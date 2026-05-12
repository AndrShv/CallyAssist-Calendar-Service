package com.example.project.rest;

import com.example.project.dto.CalendarEventDto;
import com.example.project.enums.EventStatus;
import com.example.project.enums.EventType;
import com.example.project.service.CalendarEventCommandServiceImpl;
import com.example.project.service.CalendarEventQueryServiceImpl;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/events")
@AllArgsConstructor
@Slf4j
public class CalendarEventRestController {

    private final CalendarEventCommandServiceImpl commandService;
    private final CalendarEventQueryServiceImpl queryService;

    @PostMapping
    public CalendarEventDto create(@RequestBody CalendarEventDto dto) {
        log.info("REST: create event -> {}", dto.getTitle());
        return commandService.createEvent(dto);
    }

    @PutMapping
    public CalendarEventDto update(@RequestBody CalendarEventDto dto) {
        log.info("REST: update event id -> {}", dto.getId());
        return commandService.updateEvent(dto);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id,
                                       @RequestHeader(value = "X-Google-Token", required = false) String googleToken) {
        commandService.deleteEvent(id, googleToken);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/status")
    public CalendarEventDto updateStatus(
            @PathVariable UUID id,
            @RequestParam EventStatus status
    ) {
        log.info("REST: update status -> {} for event {}", status, id);
        return commandService.updateEventStatus(id, status);
    }

    @PatchMapping("/{id}/type")
    public CalendarEventDto updateType(
            @PathVariable UUID id,
            @RequestParam EventType type
    ) {
        log.info("REST: update type -> {} for event {}", type, id);
        return commandService.updateEventType(id, type);
    }

    @PatchMapping("/{id}/time")
    public CalendarEventDto updateTime(
            @PathVariable UUID id,
            @RequestParam LocalDateTime start,
            @RequestParam LocalDateTime end
    ) {
        log.info("REST: update time for event {}", id);
        return commandService.updateEventTime(id, start, end);
    }

    @GetMapping("/{id}")
    public CalendarEventDto getById(@PathVariable UUID id) {
        log.info("REST: get event by id -> {}", id);
        return queryService.getById(id);
    }

    @GetMapping("/me")
    public List<CalendarEventDto> getMyEvents() {
        log.info("REST: get current user events");
        return queryService.getByCurrentUser();
    }

    @GetMapping("/status")
    public List<CalendarEventDto> getByStatus(@RequestParam EventStatus status) {
        log.info("REST: get events by status -> {}", status);
        return queryService.getByStatus(status);
    }

    @GetMapping("/type")
    public List<CalendarEventDto> getByType(@RequestParam EventType type) {
        log.info("REST: get events by type -> {}", type);
        return queryService.getByType(type);
    }
}