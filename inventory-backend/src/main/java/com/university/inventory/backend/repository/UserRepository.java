package com.university.inventory.backend.repository;

import com.university.inventory.backend.entity.User;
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
public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByUsername(String username);

    Optional<User> findByEmail(String email);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    List<User> findByRoleAndIsActiveTrue(com.university.inventory.shared.enumtype.UserRole role);

    @Query("SELECT u FROM User u WHERE u.isActive = true AND (:role IS NULL OR u.role = :role)")
    List<User> findActiveUsers(@Param("role") com.university.inventory.shared.enumtype.UserRole role);

    @Query("SELECT u FROM User u WHERE u.isActive = true AND (:role IS NULL OR u.role = :role)")
    Page<User> findActiveUsers(@Param("role") com.university.inventory.shared.enumtype.UserRole role, Pageable pageable);

    @Query("""
        SELECT u FROM User u
        WHERE u.isActive = true
        AND (:keyword IS NULL
            OR LOWER(u.username) LIKE LOWER(CONCAT('%', :keyword, '%'))
            OR LOWER(u.email) LIKE LOWER(CONCAT('%', :keyword, '%'))
            OR LOWER(COALESCE(u.fullName, '')) LIKE LOWER(CONCAT('%', :keyword, '%')))
        """)
    Page<User> searchActiveUsers(@Param("keyword") String keyword, Pageable pageable);
}
