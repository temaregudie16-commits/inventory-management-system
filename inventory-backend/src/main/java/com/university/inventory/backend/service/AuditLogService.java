package com.university.inventory.backend.service;

import com.university.inventory.backend.entity.AuditLog;
import com.university.inventory.backend.repository.AuditLogRepository;
import com.university.inventory.shared.api.PageRequestDTO;
import com.university.inventory.shared.api.PageResponseDTO;
import com.university.inventory.shared.dto.AuditLogDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    @Transactional
    public AuditLog record(
            String username,
            String action,
            String entityType,
            String entityId,
            String description,
            String oldValues,
            String newValues) {

        AuditLog auditLog = AuditLog.builder()
            .username(username)
            .action(action)
            .entityType(entityType)
            .entityId(entityId)
            .description(description)
            .oldValues(oldValues)
            .newValues(newValues)
            .build();

        return auditLogRepository.save(auditLog);
    }

    public PageResponseDTO<AuditLogDTO> search(
            String username,
            String action,
            String entityType,
            PageRequestDTO pageRequest) {

        int page = pageRequest.getPage();
        int size = pageRequest.getSize();

        PageRequest pageable = PageRequest.of(
            page,
            size,
            Sort.by(Sort.Direction.DESC, "createdAt")
        );

        Page<AuditLog> auditPage;

        if (hasText(username)) {
            auditPage = auditLogRepository
                .findByUsernameIgnoreCaseOrderByCreatedAtDesc(username.trim(), pageable);
        } else if (hasText(action)) {
            auditPage = auditLogRepository
                .findByActionIgnoreCaseOrderByCreatedAtDesc(action.trim(), pageable);
        } else if (hasText(entityType)) {
            auditPage = auditLogRepository
                .findByEntityTypeIgnoreCaseOrderByCreatedAtDesc(entityType.trim(), pageable);
        } else {
            auditPage = auditLogRepository
                .findAllByOrderByCreatedAtDesc(pageable);
        }

        return PageResponseDTO.of(
            auditPage.getContent().stream()
                .map(this::toDTO)
                .toList(),
            auditPage.getNumber(),
            auditPage.getSize(),
            auditPage.getTotalElements()
        );
    }

    private AuditLogDTO toDTO(AuditLog auditLog) {
        return AuditLogDTO.builder()
            .id(auditLog.getId())
            .username(auditLog.getUsername())
            .action(auditLog.getAction())
            .entityType(auditLog.getEntityType())
            .entityId(auditLog.getEntityId())
            .description(auditLog.getDescription())
            .oldValues(auditLog.getOldValues())
            .newValues(auditLog.getNewValues())
            .createdAt(auditLog.getCreatedAt())
            .build();
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}