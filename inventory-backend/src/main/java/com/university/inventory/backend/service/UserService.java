package com.university.inventory.backend.service;

import com.university.inventory.shared.api.PageRequestDTO;
import com.university.inventory.shared.api.PageResponseDTO;
import com.university.inventory.shared.api.SearchCriteriaDTO;
import com.university.inventory.shared.dto.UserDTO;
import com.university.inventory.shared.exception.ResourceNotFoundException;
import com.university.inventory.shared.exception.ValidationException;

import java.util.List;
import java.util.UUID;

public interface UserService {
    UserDTO create(UserDTO dto, String username);

    UserDTO update(UUID id, UserDTO dto, String username);

    void delete(UUID id, String username);

    UserDTO getById(UUID id);

    UserDTO getByUsername(String username);

    PageResponseDTO<UserDTO> search(SearchCriteriaDTO criteria, PageRequestDTO pageRequest);

    List<UserDTO> getAllActive();

    void changePassword(UUID id, String oldPassword, String newPassword, String username);

    void resetPassword(UUID id, String newPassword, String username);

    void lockUser(UUID id, String username);

    void unlockUser(UUID id, String username);

    void recordLoginSuccess(String username);

    void recordLoginFailure(String username);

    boolean existsByUsername(String username, UUID excludeId);

    boolean existsByEmail(String email, UUID excludeId);
}