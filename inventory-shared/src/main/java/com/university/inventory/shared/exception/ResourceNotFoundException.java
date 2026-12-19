package com.university.inventory.shared.exception;

public class ResourceNotFoundException extends InventoryException {
    public ResourceNotFoundException(String resourceName, Object resourceId) {
        super("RESOURCE_NOT_FOUND",
            String.format("%s not found with id: %s", resourceName, resourceId),
            resourceName, resourceId);
    }
}