package com.university.inventory.shared.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLogDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private UUID id;

    private String username;

    private String action;

    private String entityType;

    private String entityId;

    private String description;

    private String oldValues;

    private String newValues;

    private LocalDateTime createdAt;
}