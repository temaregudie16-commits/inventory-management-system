package com.university.inventory.backend.service;

import com.university.inventory.backend.entity.StorageLocation;
import com.university.inventory.backend.repository.StorageLocationRepository;
import com.university.inventory.backend.repository.ItemRepository;
import com.university.inventory.shared.dto.StorageLocationDTO;
import com.university.inventory.shared.exception.ResourceNotFoundException;
import com.university.inventory.shared.exception.ValidationException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class StorageLocationService {
    private static final List<String> TYPES = List.of("WAREHOUSE", "ROOM", "SHELF", "RACK", "BIN");
    private final StorageLocationRepository repository;
    private final ItemRepository itemRepository;

    @Transactional(readOnly = true)
    public List<StorageLocationDTO> findAll() {
        return repository.findAllByActiveTrueOrderByTypeAscNameAsc().stream().map(this::toDto).toList();
    }

    public StorageLocationDTO create(StorageLocationDTO dto) {
        validate(dto, null);
        StorageLocation parent = resolveParent(dto.getParentId(), dto.getType());
        StorageLocation location = StorageLocation.builder()
                .code(dto.getCode().trim()).name(dto.getName().trim())
                .type(dto.getType().trim().toUpperCase()).parent(parent)
                .description(dto.getDescription()).active(true).build();
        return toDto(repository.save(location));
    }

    public StorageLocationDTO update(UUID id, StorageLocationDTO dto) {
        StorageLocation current = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Storage location", id));
        validate(dto, id);
        if (repository.existsByParent_IdAndActiveTrue(id) && !current.getType().equalsIgnoreCase(dto.getType())) {
            throw new ValidationException("A location with active child locations cannot change its type.");
        }
        StorageLocation parent = resolveParent(dto.getParentId(), dto.getType());
        if (parent != null && isDescendant(parent, current.getId())) {
            throw new ValidationException("A location cannot be moved beneath one of its descendants.");
        }
        current.setCode(dto.getCode().trim());
        current.setName(dto.getName().trim());
        current.setType(dto.getType().trim().toUpperCase());
        current.setParent(parent);
        current.setDescription(dto.getDescription());
        return toDto(repository.save(current));
    }

    public void deactivate(UUID id) {
        StorageLocation location = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Storage location", id));
        if (repository.existsByParent_IdAndActiveTrue(id)) {
            throw new ValidationException("Move or deactivate child locations before deactivating this location.");
        }
        if (itemRepository.existsByStorageLocation_IdAndIsActiveTrue(id)) {
            throw new ValidationException("Reassign active inventory items before deactivating this location.");
        }
        location.setActive(false);
        repository.save(location);
    }

    private void validate(StorageLocationDTO dto, UUID excludeId) {
        if (dto == null) throw new ValidationException("location", "Location details are required.");
        if (dto.getCode() == null || dto.getCode().isBlank()) {
            throw new ValidationException("code", "Location code is required.");
        }
        if (dto.getName() == null || dto.getName().isBlank()) {
            throw new ValidationException("name", "Location name is required.");
        }
        if (dto.getType() == null || !TYPES.contains(dto.getType().trim().toUpperCase())) {
            throw new ValidationException("type", "Type must be one of " + String.join(", ", TYPES));
        }
        boolean duplicate = excludeId == null
                ? repository.existsByCodeIgnoreCase(dto.getCode().trim())
                : repository.existsByCodeIgnoreCaseAndIdNot(dto.getCode().trim(), excludeId);
        if (duplicate) throw new ValidationException("code", "Location code already exists.");
    }

    private StorageLocation resolveParent(UUID parentId, String typeValue) {
        String type = typeValue.trim().toUpperCase();
        int index = TYPES.indexOf(type);
        if (index == 0 && parentId != null) throw new ValidationException("parentId", "A warehouse must be a root location.");
        if (index > 0 && parentId == null) throw new ValidationException("parentId", type + " must have a " + TYPES.get(index - 1) + " parent.");
        if (parentId == null) return null;
        StorageLocation parent = repository.findById(parentId)
                .orElseThrow(() -> new ResourceNotFoundException("Parent storage location", parentId));
        if (!Boolean.TRUE.equals(parent.getActive())) throw new ValidationException("parentId", "Parent location is inactive.");
        if (!TYPES.get(index - 1).equalsIgnoreCase(parent.getType())) {
            throw new ValidationException("parentId", type + " must be nested directly under " + TYPES.get(index - 1) + ".");
        }
        return parent;
    }

    private boolean isDescendant(StorageLocation candidate, UUID ancestorId) {
        StorageLocation cursor = candidate;
        while (cursor != null) {
            if (ancestorId.equals(cursor.getId())) return true;
            cursor = cursor.getParent();
        }
        return false;
    }

    private StorageLocationDTO toDto(StorageLocation entity) {
        return StorageLocationDTO.builder().id(entity.getId()).code(entity.getCode())
                .name(entity.getName()).type(entity.getType())
                .parentId(entity.getParent() == null ? null : entity.getParent().getId())
                .parentName(entity.getParent() == null ? null : entity.getParent().getName())
                .description(entity.getDescription()).active(entity.getActive()).build();
    }
}
