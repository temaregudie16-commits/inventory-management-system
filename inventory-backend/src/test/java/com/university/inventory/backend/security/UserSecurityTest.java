package com.university.inventory.backend.security;

import com.university.inventory.backend.entity.User;
import com.university.inventory.backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UserSecurityTest {

    @Test
    void regularUserCanOnlyAccessTheirOwnRecord() {
        UserRepository userRepository = mock(UserRepository.class);
        UserSecurity userSecurity = new UserSecurity(userRepository);
        UUID ownId = UUID.randomUUID();
        UUID anotherId = UUID.randomUUID();
        User user = User.builder().id(ownId).username("staff-user").build();
        when(userRepository.findByUsername("staff-user")).thenReturn(Optional.of(user));
        UserDetails principal = org.springframework.security.core.userdetails.User
                .withUsername("staff-user")
                .password("not-used")
                .authorities(new SimpleGrantedAuthority("ROLE_STAFF"))
                .build();
        var authentication = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());

        assertTrue(userSecurity.isCurrentUser(authentication, ownId));
        assertFalse(userSecurity.isCurrentUser(authentication, anotherId));
    }

    @Test
    void administratorsCanAccessOtherUserRecords() {
        UserRepository userRepository = mock(UserRepository.class);
        UserSecurity userSecurity = new UserSecurity(userRepository);
        UserDetails principal = org.springframework.security.core.userdetails.User
                .withUsername("admin")
                .password("not-used")
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_ADMIN")))
                .build();
        var authentication = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());

        assertTrue(userSecurity.isCurrentUser(authentication, UUID.randomUUID()));
    }
}
