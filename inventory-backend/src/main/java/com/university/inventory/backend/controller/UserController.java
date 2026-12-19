
package com.university.inventory.backend.controller;

import com.university.inventory.backend.service.UserService;
import com.university.inventory.shared.api.PageRequestDTO;
import com.university.inventory.shared.api.PageResponseDTO;
import com.university.inventory.shared.api.SearchCriteriaDTO;
import com.university.inventory.shared.dto.UserDTO;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    // CREATE USER
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserDTO> create(
            @Valid @RequestBody UserDTO dto,
            Authentication authentication) {

        return ResponseEntity.ok(
                userService.create(dto, authentication.getName())
        );
    }

    // SEARCH USERS
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PageResponseDTO<UserDTO>> search(
            @ModelAttribute SearchCriteriaDTO criteria,
            @ModelAttribute PageRequestDTO pageRequest) {

        return ResponseEntity.ok(
                userService.search(criteria, pageRequest)
        );
    }

    // GET ALL ACTIVE USERS
    @GetMapping("/active")
    @PreAuthorize("hasRole('ADMIN') or hasRole('MANAGER')")
    public ResponseEntity<List<UserDTO>> getAllActive() {

        return ResponseEntity.ok(
                userService.getAllActive()
        );
    }

    // GET USER BY ID
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @userSecurity.isCurrentUser(authentication, #p0)")
    public ResponseEntity<UserDTO> getById(
            @PathVariable("id") UUID id) {

        return ResponseEntity.ok(
                userService.getById(id)
        );
    }

    // UPDATE USER
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @userSecurity.isCurrentUser(authentication, #p0)")
    public ResponseEntity<UserDTO> update(
            @PathVariable("id") UUID id,
            @Valid @RequestBody UserDTO dto,
            Authentication authentication) {

        return ResponseEntity.ok(
                userService.update(
                        id,
                        dto,
                        authentication.getName()
                )
        );
    }

    // DELETE USER
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(
            @PathVariable("id") UUID id,
            Authentication authentication) {

        userService.delete(
                id,
                authentication.getName()
        );

        return ResponseEntity.noContent().build();
    }

    // CHANGE PASSWORD
    @PostMapping("/{id}/change-password")
    @PreAuthorize("@userSecurity.isCurrentUser(authentication, #p0)")
    public ResponseEntity<Void> changePassword(
            @PathVariable("id") UUID id,
            @RequestParam("oldPassword") String oldPassword,
            @RequestParam("newPassword") String newPassword,
            Authentication authentication) {

        userService.changePassword(
                id,
                oldPassword,
                newPassword,
                authentication.getName()
        );

        return ResponseEntity.ok().build();
    }

    // RESET PASSWORD (ADMIN)
    @PostMapping("/{id}/reset-password")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> resetPassword(
            @PathVariable("id") UUID id,
            @RequestParam("newPassword") String newPassword,
            Authentication authentication) {

        userService.resetPassword(
                id,
                newPassword,
                authentication.getName()
        );

        return ResponseEntity.ok().build();
    }

    // LOCK USER
    @PostMapping("/{id}/lock")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> lockUser(
            @PathVariable("id") UUID id,
            Authentication authentication) {

        userService.lockUser(
                id,
                authentication.getName()
        );

        return ResponseEntity.ok().build();
    }

    // UNLOCK USER
    @PostMapping("/{id}/unlock")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> unlockUser(
            @PathVariable("id") UUID id,
            Authentication authentication) {

        userService.unlockUser(
                id,
                authentication.getName()
        );

        return ResponseEntity.ok().build();
    }
}
