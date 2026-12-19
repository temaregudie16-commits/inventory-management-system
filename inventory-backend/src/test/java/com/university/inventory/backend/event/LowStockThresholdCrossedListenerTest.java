package com.university.inventory.backend.event;

import com.university.inventory.backend.service.AuditLogService;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class LowStockThresholdCrossedListenerTest {
    @Test
    void recordsAuditAlertWhenLowStockEventIsObserved() {
        AuditLogService auditLogService = mock(AuditLogService.class);
        LowStockThresholdCrossedListener listener = new LowStockThresholdCrossedListener(auditLogService);
        UUID itemId = UUID.randomUUID();

        listener.onLowStockThresholdCrossed(new LowStockThresholdCrossedEvent(
                itemId, "IT-101", "Lab Printer Paper", 4, 5, "staff"));

        verify(auditLogService).record(eq("staff"), eq("LOW_STOCK_ALERT"), eq("ITEM"),
                eq(itemId.toString()), contains("IT-101"), isNull(), anyString());
    }
}
