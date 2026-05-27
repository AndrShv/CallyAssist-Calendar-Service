package com.example.project.helpers;

import com.example.project.exceptions.UnauthorizedException;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@AllArgsConstructor
@Slf4j
public class SecurityCheckerServiceImpl {

    private final AuthenticationCheckerServiceImpl authenticationCheckerService;

    public UUID getCurrentUserId() {
        UUID userId = UUID.fromString(authenticationCheckerService.getAuthenticatedUser().getId());

        log.debug("Security: current user id = {}", userId);

        return userId;
    }

    public void checkOwnership(UUID ownerId) {

        UUID currentUser = getCurrentUserId();

        log.debug("Security check: currentUser={} owner={}", currentUser, ownerId);

        if (!currentUser.equals(ownerId)) {
            log.warn("SECURITY VIOLATION: user {} tried to access {}", currentUser, ownerId);
            throw new UnauthorizedException("Access denied");
        }
    }
    public String getToken() {
        var auth = org.springframework.security.core.context.SecurityContextHolder
                .getContext()
                .getAuthentication();

        if (auth == null) {
            log.warn("⚠️ No authentication found in SecurityContext");
            return null;
        }

        Object credentials = auth.getCredentials();

        if (credentials == null) {
            log.warn("⚠️ Credentials are null in Authentication");
            return null;
        }

        String token = credentials.toString();

        if (!token.startsWith("Bearer ")) {
            token = "Bearer " + token;
        }

        log.debug("Security: extracted token");

        return token;
    }
}