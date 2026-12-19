package com.university.inventory.client.util;

import com.university.inventory.shared.dto.UserDTO;
import com.university.inventory.shared.enumtype.UserRole;

import java.time.LocalDateTime;

public class SessionManager {

    private static final SessionManager INSTANCE = new SessionManager();

    private String accessToken;
    private String refreshToken;
    private UserDTO currentUser;
    private LocalDateTime tokenExpiry;

    private SessionManager() {}

    public static SessionManager getInstance() {
        return INSTANCE;
    }

    public void setSession(String accessToken, String refreshToken, UserDTO user, long expiresIn) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.currentUser = user;
        this.tokenExpiry = LocalDateTime.now().plusSeconds(expiresIn);
    }

    public void updateAccessToken(String accessToken, long expiresIn) {
        this.accessToken = accessToken;
        this.tokenExpiry = LocalDateTime.now().plusSeconds(expiresIn);
    }

    public String getAccessToken() {
        return accessToken;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

    public UserDTO getCurrentUser() {
        return currentUser;
    }

    public void setCurrentUser(UserDTO currentUser) {
        this.currentUser = currentUser;
    }

    public boolean isLoggedIn() {
        return accessToken != null && currentUser != null &&
               tokenExpiry != null && tokenExpiry.isAfter(LocalDateTime.now());
    }

    public boolean isTokenExpired() {
        return tokenExpiry == null || tokenExpiry.isBefore(LocalDateTime.now().plusMinutes(5));
    }

    public boolean hasRole(UserRole... roles) {
        if (currentUser == null || currentUser.getRole() == null) {
            return false;
        }
        for (UserRole role : roles) {
            if (currentUser.getRole() == role) {
                return true;
            }
        }
        return false;
    }

    public boolean isAdmin() {
        return hasRole(UserRole.ADMIN);
    }

    public boolean isManagerOrAbove() {
        return hasRole(UserRole.ADMIN, UserRole.MANAGER);
    }

    public boolean isStaffOrAbove() {
        return hasRole(UserRole.ADMIN, UserRole.MANAGER, UserRole.STAFF);
    }

    public void clear() {
        this.accessToken = null;
        this.refreshToken = null;
        this.currentUser = null;
        this.tokenExpiry = null;
    }

    public String getAuthorizationHeader() {
        return "Bearer " + accessToken;
    }
}
