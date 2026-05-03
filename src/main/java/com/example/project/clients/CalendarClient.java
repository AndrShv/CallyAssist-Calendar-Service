package com.example.project.clients;

import com.example.project.config.FeignConfig;
import com.example.project.dto.CalendarEventDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;


@FeignClient(name = "calendar-service", url = "${CALENDAR_SERVICE_URL}", configuration = FeignConfig.class)
public interface CalendarClient {
    @GetMapping("/api/events/me")
    List<CalendarEventDto> getMyEvents();
}