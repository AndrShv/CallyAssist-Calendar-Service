package com.example.project.helpers;


import com.example.project.clients.AuthClient;
import com.example.project.dto.UserResponseDTO;
import com.example.project.exceptions.JwtIsExpiredException;
import com.example.project.exceptions.UnauthorizedException;
import com.example.project.exceptions.UserNotFoundByIdException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthenticationCheckerServiceImplTest {

    @Mock
    private AuthClient authClient;

    @InjectMocks
    private AuthenticationCheckerServiceImpl service;

    private UserResponseDTO user;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        user = new UserResponseDTO();
        user.setId("123e4567-e89b-12d3-a456-426614174000");
    }

    @Test
    void shouldReturnUserSuccessfully() {
        mockAuth(true, user);

        UserResponseDTO result = service.getAuthenticatedUser();

        assertNotNull(result);
        assertEquals(user.getId(), result.getId());
    }

    @Test
    void shouldThrowWhenAuthNull() {
        mockAuth(false, user);

        assertThrows(JwtIsExpiredException.class,
                () -> service.getAuthenticatedUser());
    }

    @Test
    void shouldThrowWhenUserNull() {
        mockAuth(true, null);

        assertThrows(UnauthorizedException.class,
                () -> service.getAuthenticatedUser());
    }

    @Test
    void shouldThrowWhenUserIdNull() {
        UserResponseDTO badUser = new UserResponseDTO();
        badUser.setId(null);

        mockAuth(true, badUser);

        assertThrows(UserNotFoundByIdException.class,
                () -> service.getAuthenticatedUser());
    }

    @Test
    void shouldReturnSameUserFromClient() {
        mockAuth(true, user);

        UserResponseDTO result = service.getAuthenticatedUser();

        verify(authClient, times(1)).getCurrentUser();
        assertEquals(user.getId(), result.getId());
    }

    private void mockAuth(boolean authenticated, UserResponseDTO response) {
        var auth = mock(org.springframework.security.core.Authentication.class);
        when(auth.isAuthenticated()).thenReturn(authenticated);

        var context = mock(org.springframework.security.core.context.SecurityContext.class);
        when(context.getAuthentication()).thenReturn(auth);

        org.springframework.security.core.context.SecurityContextHolder.setContext(context);

        when(authClient.getCurrentUser()).thenReturn(response);
    }
}
