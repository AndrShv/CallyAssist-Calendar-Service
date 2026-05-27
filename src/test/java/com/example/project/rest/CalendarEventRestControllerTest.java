package com.example.project.rest;


import com.example.project.dto.CalendarEventDto;
import com.example.project.enums.EventStatus;
import com.example.project.enums.EventType;
import com.example.project.filter.JwtFilter;
import com.example.project.service.CalendarEventCommandServiceImpl;
import com.example.project.service.CalendarEventQueryServiceImpl;
import com.example.project.util.JwtUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.oauth2.client.servlet.OAuth2ClientAutoConfiguration;
import org.springframework.boot.autoconfigure.security.oauth2.resource.servlet.OAuth2ResourceServerAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityFilterAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
        controllers = CalendarEventRestController.class,
        excludeAutoConfiguration = {
                SecurityAutoConfiguration.class,
                SecurityFilterAutoConfiguration.class,
                OAuth2ClientAutoConfiguration.class,
                OAuth2ResourceServerAutoConfiguration.class
        }
)
@TestPropertySource(properties = {
        "AUTH_SERVICE_URL=http://localhost:8081",
        "CALENDAR_SERVICE_URL=http://localhost:8083"

})
@AutoConfigureMockMvc(addFilters = false)
class CalendarEventRestControllerTest {

    @MockBean
    private JwtFilter jwtFilter;

    @MockBean
    private JwtUtil jwtUtil;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private CalendarEventCommandServiceImpl commandService;

    @MockBean
    private CalendarEventQueryServiceImpl queryService;

    // --- CREATE ---
    @Test
    @DisplayName("POST /api/events -> Успешное создание")
    void create_Success() throws Exception {
        CalendarEventDto resultDto = CalendarEventDto.builder()
                .title("Meeting")
                .build();

        when(commandService.createEvent(any(CalendarEventDto.class))).thenReturn(resultDto);

        mockMvc.perform(post("/api/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(resultDto)))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Meeting"));
    }

    @Test
    @DisplayName("POST /api/events -> Ошибка (BadRequest) при пустом теле")
    void create_EmptyBody_ReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(""))
                .andExpect(status().isBadRequest());
    }

    // --- UPDATE ---

    @Test
    @DisplayName("PUT /api/events -> Успешное обновление")
    void update_Success() throws Exception {
        CalendarEventDto dto = CalendarEventDto.builder().id(UUID.randomUUID()).title("Updated").build();
        when(commandService.updateEvent(any())).thenReturn(dto);

        mockMvc.perform(put("/api/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated"));
    }

    // --- DELETE ---

    @Test
    @DisplayName("DELETE /api/events/{id} -> Удаление с токеном")
    void delete_WithToken_Success() throws Exception {
        UUID id = UUID.randomUUID();
        String token = "Bearer secret-token";

        mockMvc.perform(delete("/api/events/{id}", id)
                        .header("X-Google-Token", token))
                .andExpect(status().isNoContent());

        verify(commandService).deleteEvent(id, token);
    }

    @Test
    @DisplayName("DELETE /api/events/{id} -> Удаление без токена (разрешено)")
    void delete_WithoutToken_Success() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(delete("/api/events/{id}", id))
                .andExpect(status().isNoContent());

        verify(commandService).deleteEvent(id, null);
    }

    // --- PATCH: STATUS / TIME ---

    @Test
    @DisplayName("PATCH /api/events/{id}/status -> Смена статуса")
    void updateStatus_Success() throws Exception {
        UUID id = UUID.randomUUID();
        when(commandService.updateEventStatus(eq(id), eq(EventStatus.COMPLETED)))
                .thenReturn(CalendarEventDto.builder().eventStatus(EventStatus.COMPLETED).build());

        mockMvc.perform(patch("/api/events/{id}/status", id)
                        .param("status", "COMPLETED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eventStatus").value("COMPLETED"));
    }

    @Test
    @DisplayName("PATCH /api/events/{id}/time -> Обновление времени")
    void updateTime_Success() throws Exception {
        UUID id = UUID.randomUUID();
        String start = "2026-05-12T10:00:00";
        String end = "2026-05-12T12:00:00";

        mockMvc.perform(patch("/api/events/{id}/time", id)
                        .param("start", start)
                        .param("end", end))
                .andExpect(status().isOk());

        verify(commandService).updateEventTime(eq(id), any(LocalDateTime.class), any(LocalDateTime.class));
    }

    @Test
    @DisplayName("PATCH /api/events/{id}/time -> Ошибка при неверном формате даты")
    void updateTime_InvalidFormat_ReturnsBadRequest() throws Exception {
        mockMvc.perform(patch("/api/events/{id}/time", UUID.randomUUID())
                        .param("start", "invalid-date")
                        .param("end", "invalid-date"))
                .andExpect(status().isBadRequest());
    }

    // --- GET METHODS ---

    @Test
    @DisplayName("GET /api/events/{id} -> Получение по ID")
    void getById_Success() throws Exception {
        UUID id = UUID.randomUUID();
        when(queryService.getById(id)).thenReturn(CalendarEventDto.builder().id(id).build());

        mockMvc.perform(get("/api/events/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()));
    }

    @Test
    @DisplayName("GET /api/events/me -> Список моих событий")
    void getMyEvents_Success() throws Exception {
        when(queryService.getByCurrentUser()).thenReturn(List.of(new CalendarEventDto(), new CalendarEventDto()));

        mockMvc.perform(get("/api/events/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    @DisplayName("GET /api/events/status -> Фильтр по статусу")
    void getByStatus_Success() throws Exception {
        when(queryService.getByStatus(EventStatus.IN_PROGRESS)).thenReturn(List.of(new CalendarEventDto()));

        mockMvc.perform(get("/api/events/status")
                        .param("status", "IN_PROGRESS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    @DisplayName("GET /api/events/type -> Фильтр по типу")
    void getByType_Success() throws Exception {
        when(queryService.getByType(EventType.WORK)).thenReturn(List.of(new CalendarEventDto()));

        mockMvc.perform(get("/api/events/type")
                        .param("type", "WORK"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    @DisplayName("GET /api/events/status -> Ошибка при передаче несуществующего статуса")
    void getByStatus_InvalidEnum_ReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/events/status")
                        .param("status", "GHOST_STATUS"))
                .andExpect(status().isBadRequest());
    }
}
