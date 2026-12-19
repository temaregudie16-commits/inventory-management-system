package com.university.inventory.shared.exception;

public class InsufficientStockException extends InventoryException {
    public InsufficientStockException(String itemName, int available, int requested) {
        super("INSUFFICIENT_STOCK",
            String.format("Insufficient stock for '%s': available=%d, requested=%d", itemName, available, requested),
            itemName, available, requested);
    }
}