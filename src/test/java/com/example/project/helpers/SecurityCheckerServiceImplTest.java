package com.example.project.helpers;

import com.example.project.exceptions.UnauthorizedException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SecurityCheckerServiceImplTest {

    @Mock
    private AuthenticationCheckerServiceImpl authService;

    @InjectMocks
    private SecurityCheckerServiceImpl service;

    private UUID userId;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        userId = UUID.randomUUID();
    }

    @Test
    void shouldReturnCurrentUserId() {
        var user = new com.example.project.dto.UserResponseDTO();
        user.setId(userId.toString());

        when(authService.getAuthenticatedUser()).thenReturn(user);

        UUID result = service.getCurrentUserId();

        assertEquals(userId, result);
    }

    @Test
    void shouldThrowWhenUserMismatch() {
        UUID owner = UUID.randomUUID();
        UUID current = UUID.randomUUID();

        mockUser(current);

        assertThrows(UnauthorizedException.class,
                () -> service.checkOwnership(owner));
    }

    @Test
    void shouldPassWhenSameUser() {
        mockUser(userId);

        assertDoesNotThrow(() -> service.checkOwnership(userId));
    }

    @Test
    void shouldCallAuthServiceOnce() {
        mockUser(userId);

        service.getCurrentUserId();

        verify(authService, times(1)).getAuthenticatedUser();
    }

    @Test
    void shouldThrowWhenAuthReturnsNullId() {
        var user = new com.example.project.dto.UserResponseDTO();
        user.setId(null);

        when(authService.getAuthenticatedUser()).thenReturn(user);

        assertThrows(RuntimeException.class,
                () -> service.getCurrentUserId());
    }

    private void mockUser(UUID id) {
        var user = new com.example.project.dto.UserResponseDTO();
        user.setId(id.toString());

        when(authService.getAuthenticatedUser()).thenReturn(user);
    }
}