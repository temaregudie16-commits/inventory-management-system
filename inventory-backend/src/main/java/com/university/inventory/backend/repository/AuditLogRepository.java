package com.university.inventory.backend.repository;

import com.university.inventory.backend.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {

    Page<AuditLog> findAllByOrderByCreatedAtDesc(Pageable pageable);

    Page<AuditLog> findByUsernameIgnoreCaseOrderByCreatedAtDesc(
            String username,
            Pageable pageable
    );

    Page<AuditLog> findByActionIgnoreCaseOrderByCreatedAtDesc(
            String action,
            Pageable pageable
    );

    List<AuditLog> findByEntityTypeAndEntityIdOrderByCreatedAtDesc(
            String entityType,
            String entityId
    );

    Page<AuditLog> findByEntityTypeIgnoreCaseOrderByCreatedAtDesc(
            String entityType,
            Pageable pageable
    );}