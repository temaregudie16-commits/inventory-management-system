package com.university.inventory.backend.controller;

import com.university.inventory.backend.security.JwtUtil;
import com.university.inventory.backend.security.UserDetailsServiceImpl;
import com.university.inventory.backend.service.UserService;
import com.university.inventory.shared.dto.LoginRequestDTO;
import com.university.inventory.shared.dto.LoginResponseDTO;
import com.university.inventory.shared.dto.RegisterRequestDTO;
import com.university.inventory.shared.dto.TokenRefreshRequestDTO;
import com.university.inventory.shared.dto.TokenRefreshResponseDTO;
import com.university.inventory.shared.dto.UserDTO;
import com.university.inventory.shared.exception.ValidationException;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final UserDetailsServiceImpl userDetailsService;
    private final UserService userService;

    @PostMapping("/login")
    public ResponseEntity<LoginResponseDTO> login(
            @Valid @RequestBody LoginRequestDTO request) {

        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.getUsername(),
                            request.getPassword()
                    )
            );
        } catch (BadCredentialsException exception) {
            userService.recordLoginFailure(request.getUsername());
            throw exception;
        }

        UserDetails userDetails = (UserDetails) authentication.getPrincipal();

        String accessToken = jwtUtil.generateAccessToken(userDetails);
        String refreshToken = jwtUtil.generateRefreshToken(userDetails);

        UserDTO user = userService.getByUsername(userDetails.getUsername());

        userService.recordLoginSuccess(userDetails.getUsername());

        LoginResponseDTO response = LoginResponseDTO.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .expiresIn(3600)
                .user(user)
                .build();

        return ResponseEntity.ok(response);
    }

    @PostMapping("/register")
    public ResponseEntity<UserDTO> register(
            @Valid @RequestBody RegisterRequestDTO request) {

        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new ValidationException(
                    "confirmPassword",
                    "Passwords do not match"
            );
        }

        UserDTO userDTO = UserDTO.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .password(request.getPassword())
                .fullName(request.getFullName())
                .role(com.university.inventory.shared.enumtype.UserRole.VIEWER)
                .build();

        UserDTO created = userService.create(userDTO, "system");

        return ResponseEntity.ok(created);
    }

    @PostMapping("/refresh")
    public ResponseEntity<TokenRefreshResponseDTO> refreshToken(
            @Valid @RequestBody TokenRefreshRequestDTO request) {

        String username = jwtUtil.extractUsername(request.getRefreshToken());

        UserDetails userDetails =
                userDetailsService.loadUserByUsername(username);

        if (!jwtUtil.validateToken(request.getRefreshToken(), userDetails)) {
            throw new ValidationException(
                    "refreshToken",
                    "Invalid or expired refresh token"
            );
        }

        String accessToken = jwtUtil.generateAccessToken(userDetails);

        TokenRefreshResponseDTO response = TokenRefreshResponseDTO.builder()
                .accessToken(accessToken)
                .expiresIn(3600)
                .build();

        return ResponseEntity.ok(response);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout() {
        // Client-side token removal
        return ResponseEntity.ok().build();
    }

    @GetMapping("/me")
    public ResponseEntity<UserDTO> getCurrentUser(
            Authentication authentication) {

        UserDetails userDetails =
                (UserDetails) authentication.getPrincipal();

        return ResponseEntity.ok(
                userService.getByUsername(userDetails.getUsername())
        );
    }
}
