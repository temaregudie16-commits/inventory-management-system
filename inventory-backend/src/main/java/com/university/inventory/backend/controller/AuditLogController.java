package com.university.inventory.backend.controller;

import com.university.inventory.backend.service.AuditLogService;
import com.university.inventory.shared.api.PageRequestDTO;
import com.university.inventory.shared.api.PageResponseDTO;
import com.university.inventory.shared.dto.AuditLogDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/audit-logs")
@RequiredArgsConstructor
public class AuditLogController {

    private final AuditLogService auditLogService;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or hasRole('MANAGER')")
    public ResponseEntity<PageResponseDTO<AuditLogDTO>> search(
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String entityType,
            @ModelAttribute PageRequestDTO pageRequest) {

        return ResponseEntity.ok(
            auditLogService.search(username, action, entityType, pageRequest)
        );
    }
}