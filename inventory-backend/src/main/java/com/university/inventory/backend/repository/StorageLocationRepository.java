package com.university.inventory.backend.repository;

import com.university.inventory.backend.entity.StorageLocation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface StorageLocationRepository extends JpaRepository<StorageLocation, UUID> {
    boolean existsByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCaseAndIdNot(String code, UUID id);
    boolean existsByParent_IdAndActiveTrue(UUID parentId);
    List<StorageLocation> findAllByActiveTrueOrderByTypeAscNameAsc();
}
