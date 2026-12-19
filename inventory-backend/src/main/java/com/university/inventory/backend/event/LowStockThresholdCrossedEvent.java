package com.university.inventory.backend.event;

import java.util.UUID;

public record LowStockThresholdCrossedEvent(
        UUID itemId,
        String itemCode,
        String itemName,
        Integer quantity,
        Integer reorderLevel,
        String username) {
}
