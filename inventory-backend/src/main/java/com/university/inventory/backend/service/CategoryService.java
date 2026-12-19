package com.university.inventory.backend.service;

import com.university.inventory.shared.api.PageRequestDTO;
import com.university.inventory.shared.api.PageResponseDTO;
import com.university.inventory.shared.api.SearchCriteriaDTO;
import com.university.inventory.shared.dto.CategoryDTO;
import com.university.inventory.shared.exception.ResourceNotFoundException;
import com.university.inventory.shared.exception.ValidationException;

import java.util.List;
import java.util.UUID;

public interface CategoryService {
    CategoryDTO create(CategoryDTO dto, String username);

    CategoryDTO update(UUID id, CategoryDTO dto, String username);

    void delete(UUID id, String username);

    CategoryDTO getById(UUID id);

    PageResponseDTO<CategoryDTO> search(SearchCriteriaDTO criteria, PageRequestDTO pageRequest);

    List<CategoryDTO> getAllActive();

    boolean existsByName(String name, UUID excludeId);
}