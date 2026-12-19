package com.university.inventory.shared.exception;

public class ConcurrencyException extends InventoryException {
    public ConcurrencyException(String entityName, Object entityId) {
        super("CONCURRENCY_CONFLICT",
            String.format("%s with id %s was modified by another user. Please refresh and try again.", entityName, entityId),
            entityName, entityId);
    }
}