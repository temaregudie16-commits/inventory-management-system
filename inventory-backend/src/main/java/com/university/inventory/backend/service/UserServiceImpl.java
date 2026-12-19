package com.university.inventory.backend.service;

import com.university.inventory.backend.entity.User;
import com.university.inventory.backend.mapper.UserMapper;
import com.university.inventory.backend.repository.UserRepository;
import com.university.inventory.shared.api.PageRequestDTO;
import com.university.inventory.shared.api.PageResponseDTO;
import com.university.inventory.shared.api.SearchCriteriaDTO;
import com.university.inventory.shared.dto.UserDTO;
import com.university.inventory.shared.enumtype.UserRole;
import com.university.inventory.shared.exception.ResourceNotFoundException;
import com.university.inventory.shared.exception.ValidationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public UserDTO create(UserDTO dto, String username) {
        validateUser(dto, null);

        User user = userMapper.toEntity(dto);
        user.setPasswordHash(passwordEncoder.encode(dto.getPassword()));
        user.setCreatedBy(username);
        user.setUpdatedBy(username);

        User saved = userRepository.save(user);
        log.info("Created user: {} by {}", saved.getUsername(), username);
        return userMapper.toDTO(saved);
    }

    @Override
    public UserDTO update(UUID id, UserDTO dto, String username) {
        User user = userRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("User", id));

        User actor = userRepository.findByUsername(username)
            .orElseThrow(() -> new ResourceNotFoundException("User", username));

        // Only administrators can change a user's role. A self-service profile
        // update must not allow a user to grant themselves additional access.
        if (actor.getRole() != UserRole.ADMIN) {
            dto.setRole(user.getRole());
        }

        validateUser(dto, id);

        userMapper.updateEntityFromDTO(dto, user);
        user.setUpdatedBy(username);

        User saved = userRepository.save(user);
        log.info("Updated user: {} by {}", saved.getUsername(), username);
        return userMapper.toDTO(saved);
    }

    @Override
    public void delete(UUID id, String username) {
        User user = userRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("User", id));

        if (user.getUsername().equals(username)) {
            throw new ValidationException("user", "Cannot delete your own account");
        }

        userRepository.delete(user);
        log.info("Deleted user: {} by {}", user.getUsername(), username);
    }

    @Override
    @Transactional(readOnly = true)
    public UserDTO getById(UUID id) {
        User user = userRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("User", id));
        return userMapper.toDTO(user);
    }

    @Override
    @Transactional(readOnly = true)
    public UserDTO getByUsername(String username) {
        User user = userRepository.findByUsername(username)
            .orElseThrow(() -> new ResourceNotFoundException("User", username));
        return userMapper.toDTO(user);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponseDTO<UserDTO> search(SearchCriteriaDTO criteria, PageRequestDTO pageRequest) {
        Pageable pageable = buildPageable(pageRequest);
        String keyword = criteria != null ? criteria.getKeyword() : null;
        if (keyword != null && keyword.isBlank()) {
            keyword = null;
        }
        Page<User> page = userRepository.searchActiveUsers(keyword, pageable);

        return PageResponseDTO.of(
            page.getContent().stream().map(userMapper::toDTO).toList(),
            page.getNumber(),
            page.getSize(),
            page.getTotalElements()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserDTO> getAllActive() {
        return userRepository.findActiveUsers(null)
            .stream()
            .map(userMapper::toDTO)
            .collect(Collectors.toList());
    }

    @Override
    public void changePassword(UUID id, String oldPassword, String newPassword, String username) {
        User user = userRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("User", id));

        if (!passwordEncoder.matches(oldPassword, user.getPasswordHash())) {
            throw new ValidationException("oldPassword", "Current password is incorrect");
        }

        if (newPassword == null || newPassword.length() < 8) {
            throw new ValidationException("newPassword", "New password must be at least 8 characters");
        }

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setUpdatedBy(username);
        userRepository.save(user);

        log.info("Password changed for user: {} by {}", user.getUsername(), username);
    }

    @Override
    public void resetPassword(UUID id, String newPassword, String username) {
        User user = userRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("User", id));

        if (newPassword == null || newPassword.length() < 8) {
            throw new ValidationException("newPassword", "New password must be at least 8 characters");
        }

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setFailedLoginAttempts(0);
        user.setIsLocked(false);
        user.setUpdatedBy(username);
        userRepository.save(user);

        log.info("Password reset for user: {} by {}", user.getUsername(), username);
    }

    @Override
    public void lockUser(UUID id, String username) {
        User user = userRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("User", id));

        if (user.getUsername().equals(username)) {
            throw new ValidationException("user", "Cannot lock your own account");
        }

        user.setIsLocked(true);
        user.setUpdatedBy(username);
        userRepository.save(user);

        log.info("Locked user: {} by {}", user.getUsername(), username);
    }

    @Override
    public void unlockUser(UUID id, String username) {
        User user = userRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("User", id));

        user.setIsLocked(false);
        user.setFailedLoginAttempts(0);
        user.setUpdatedBy(username);
        userRepository.save(user);

        log.info("Unlocked user: {} by {}", user.getUsername(), username);
    }

    @Override
    public void recordLoginSuccess(String username) {
        try {
            userRepository.findByUsername(username).ifPresent(user -> {
                user.setLastLoginAt(LocalDateTime.now());
                user.setFailedLoginAttempts(0);
                userRepository.save(user);
            });
        } catch (Exception e) {
            log.warn("Could not record login success for {}: {}", username, e.getMessage());
        }
    }

    @Override
    public void recordLoginFailure(String username) {
        userRepository.findByUsername(username).ifPresent(user -> {
            int attempts = user.getFailedLoginAttempts() + 1;
            user.setFailedLoginAttempts(attempts);
            if (attempts >= 5) {
                user.setIsLocked(true);
                log.warn("User {} locked after {} failed login attempts", username, attempts);
            }
            userRepository.save(user);
        });
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByUsername(String username, UUID excludeId) {
        return userRepository.findByUsername(username)
            .map(user -> !user.getId().equals(excludeId))
            .orElse(false);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByEmail(String email, UUID excludeId) {
        return userRepository.findByEmail(email)
            .map(user -> !user.getId().equals(excludeId))
            .orElse(false);
    }

    private void validateUser(UserDTO dto, UUID excludeId) {
        if (dto.getUsername() == null || dto.getUsername().trim().isEmpty()) {
            throw new ValidationException("username", "Username is required");
        }
        if (dto.getEmail() == null || dto.getEmail().trim().isEmpty()) {
            throw new ValidationException("email", "Email is required");
        }
        if (dto.getRole() == null) {
            throw new ValidationException("role", "Role is required");
        }

        if (existsByUsername(dto.getUsername().trim(), excludeId)) {
            throw new ValidationException("username", "Username already exists");
        }
        if (existsByEmail(dto.getEmail().trim(), excludeId)) {
            throw new ValidationException("email", "Email already exists");
        }

        // For new users, password is required
        if (excludeId == null && (dto.getPassword() == null || dto.getPassword().length() < 8)) {
            throw new ValidationException("password", "Password must be at least 8 characters");
        }
    }

    private Pageable buildPageable(PageRequestDTO pageRequest) {
        Sort.Direction direction = "asc".equalsIgnoreCase(pageRequest.getSortDirection())
            ? Sort.Direction.ASC : Sort.Direction.DESC;
        return PageRequest.of(pageRequest.getPage(), pageRequest.getSize(), direction, pageRequest.getSortBy());
    }
}
