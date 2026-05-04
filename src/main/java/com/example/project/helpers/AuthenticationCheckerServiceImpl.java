package com.example.project.helpers;

import com.example.project.clients.AuthClient;
import com.example.project.dto.UserResponseDTO;
import com.example.project.exceptions.JwtIsExpiredException;
import com.example.project.exceptions.UnauthorizedException;
import com.example.project.exceptions.UserNotFoundByIdException;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
@Slf4j
public class AuthenticationCheckerServiceImpl {

    private final AuthClient authClient;

    public UserResponseDTO getAuthenticatedUser() {

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        log.debug("Auth check: authentication = {}", auth);

        if (auth == null || !auth.isAuthenticated()) {
            log.warn("JWT expired or missing authentication");
            throw new JwtIsExpiredException("JWT истёк");
        }

        UserResponseDTO currentUser = authClient.getCurrentUser();

        log.debug("AuthClient returned user = {}", currentUser);

        if (currentUser == null) {
            log.warn("User not found via AuthClient");
            throw new UnauthorizedException("Пользователь не найден");
        }

        if (currentUser.getId() == null) {
            log.warn("User ID is null");
            throw new UserNotFoundByIdException("Пользователь не найден по ID");
        }

        log.info("Authenticated user id = {}", currentUser.getId());

        return currentUser;
    }
}