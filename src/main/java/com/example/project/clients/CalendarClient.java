package com.example.project.clients;

import com.example.project.dto.CalendarEventDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;


@FeignClient(
        name = "calendar-service",
        url = "${CALENDAR_SERVICE_URL}"
)
public interface CalendarClient {

    @PostMapping("/api/events")
    CalendarEventDto createEvent(
            @RequestHeader("Authorization") String authHeader,
            @RequestBody CalendarEventDto dto
    );
}