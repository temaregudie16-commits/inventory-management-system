package com.university.inventory.backend.service;

import com.university.inventory.backend.entity.Category;
import com.university.inventory.backend.mapper.CategoryMapper;
import com.university.inventory.backend.repository.CategoryRepository;
import com.university.inventory.shared.api.PageRequestDTO;
import com.university.inventory.shared.api.PageResponseDTO;
import com.university.inventory.shared.api.SearchCriteriaDTO;
import com.university.inventory.shared.dto.CategoryDTO;
import com.university.inventory.shared.exception.ResourceNotFoundException;
import com.university.inventory.shared.exception.ValidationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final CategoryMapper categoryMapper;

    @Override
    public CategoryDTO create(CategoryDTO dto, String username) {
        validateCategory(dto, null);

        Category category = categoryMapper.toEntity(dto);
        category.setCreatedBy(username);
        category.setUpdatedBy(username);

        Category saved = categoryRepository.save(category);
        log.info("Created category: {} by {}", saved.getName(), username);
        return categoryMapper.toDTO(saved);
    }

    @Override
    public CategoryDTO update(UUID id, CategoryDTO dto, String username) {
        Category category = categoryRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Category", id));

        validateCategory(dto, id);

        categoryMapper.updateEntityFromDTO(dto, category);
        category.setUpdatedBy(username);

        Category saved = categoryRepository.save(category);
        log.info("Updated category: {} by {}", saved.getName(), username);
        return categoryMapper.toDTO(saved);
    }

    @Override
    public void delete(UUID id, String username) {
        Category category = categoryRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Category", id));

        categoryRepository.delete(category);
        log.info("Deleted category: {} by {}", category.getName(), username);
    }

    @Override
    @Transactional(readOnly = true)
    public CategoryDTO getById(UUID id) {
        Category category = categoryRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Category", id));
        return categoryMapper.toDTO(category);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponseDTO<CategoryDTO> search(SearchCriteriaDTO criteria, PageRequestDTO pageRequest) {
        String search = criteria != null ? criteria.getKeyword() : null;
        Pageable pageable = buildPageable(pageRequest);

        Page<Category> page = categoryRepository.searchCategories(search, pageable);
        return PageResponseDTO.of(
            page.getContent().stream().map(categoryMapper::toDTO).toList(),
            page.getNumber(),
            page.getSize(),
            page.getTotalElements()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryDTO> getAllActive() {
        return categoryRepository.findByIsActiveTrueOrderBySortOrderAscNameAsc()
            .stream()
            .map(categoryMapper::toDTO)
            .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByName(String name, UUID excludeId) {
        return categoryRepository.findByName(name)
            .map(c -> !c.getId().equals(excludeId))
            .orElse(false);
    }

    private void validateCategory(CategoryDTO dto, UUID excludeId) {
        if (dto.getName() == null || dto.getName().trim().isEmpty()) {
            throw new ValidationException("name", "Category name is required");
        }

        if (existsByName(dto.getName().trim(), excludeId)) {
            throw new ValidationException("name", "Category with this name already exists");
        }
    }

    private Pageable buildPageable(PageRequestDTO pageRequest) {
        Sort.Direction direction = "asc".equalsIgnoreCase(pageRequest.getSortDirection())
            ? Sort.Direction.ASC : Sort.Direction.DESC;
        return PageRequest.of(pageRequest.getPage(), pageRequest.getSize(), direction, pageRequest.getSortBy());
    }
}