package com.university.inventory.shared.exception;

public class UnauthorizedException extends InventoryException {
    public UnauthorizedException(String message) {
        super("UNAUTHORIZED", message);
    }

    public UnauthorizedException(String action, String requiredRole) {
        super("UNAUTHORIZED",
            String.format("User not authorized to %s. Required role: %s", action, requiredRole),
            action, requiredRole);
    }
}