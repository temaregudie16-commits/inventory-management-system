package com.university.inventory.backend.repository;

import com.university.inventory.backend.entity.Category;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CategoryRepository extends JpaRepository<Category, UUID> {
    Optional<Category> findByName(String name);

    List<Category> findByIsActiveTrueOrderBySortOrderAscNameAsc();

    @Query("SELECT c FROM Category c WHERE c.isActive = true AND (:search IS NULL OR LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(c.description) LIKE LOWER(CONCAT('%', :search, '%'))) ORDER BY c.sortOrder ASC, c.name ASC")
    Page<Category> searchCategories(@Param("search") String search, Pageable pageable);

    boolean existsByName(String name);
}