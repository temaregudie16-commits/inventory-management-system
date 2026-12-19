package com.university.inventory.backend.security;

import lombok.extern.slf4j.Slf4j;
import com.university.inventory.backend.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component("userSecurity")
@Slf4j
@RequiredArgsConstructor
public class UserSecurity {
    private final UserRepository userRepository;

    public boolean isCurrentUser(Authentication authentication, UUID userId) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }

        Object principal = authentication.getPrincipal();
        if (principal instanceof UserDetails userDetails) {
            // For admin/manager roles, allow access to any user
            if (userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_MANAGER"))) {
                return true;
            }

            return userRepository.findByUsername(userDetails.getUsername())
                    .map(user -> user.getId().equals(userId))
                    .orElse(false);
        }

        return false;
    }
}
