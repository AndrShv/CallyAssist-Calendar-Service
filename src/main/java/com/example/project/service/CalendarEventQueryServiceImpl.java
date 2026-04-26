package com.example.project.service;

import com.example.project.dto.CalendarEventDto;
import com.example.project.enums.EventStatus;
import com.example.project.enums.EventType;
import com.example.project.helpers.SecurityCheckerServiceImpl;
import com.example.project.interfaces.CalendarEventQueryService;
import com.example.project.mappers.CalendarEventMapper;
import com.example.project.repository.CalendarEventRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@AllArgsConstructor
public class CalendarEventQueryServiceImpl implements CalendarEventQueryService {

    private final CalendarEventRepository repository;
    private final CalendarEventMapper mapper;
    private final SecurityCheckerServiceImpl securityService;

    @Override
    public CalendarEventDto getById(UUID  id) {
        return mapper.toDto(repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Not found")));
    }

    @Override
    public List<CalendarEventDto> getByCurrentUser() {

        UUID userId = securityService.getCurrentUserId();

        return repository.findAllByUserId(userId)
                .stream()
                .map(mapper::toDto)
                .toList();
    }

    @Override
    public List<CalendarEventDto> getByStatus(EventStatus status) {
        return repository.findAllByEventStatus(status)
                .stream()
                .map(mapper::toDto)
                .toList();
    }

    @Override
    public List<CalendarEventDto> getByType(EventType type) {
        return repository.findAllByEventType(type)
                .stream()
                .map(mapper::toDto)
                .toList();
    }
}
