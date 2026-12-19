package com.university.inventory.backend.event;

import com.university.inventory.backend.service.AuditLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class LowStockThresholdCrossedListener {
    private final AuditLogService auditLogService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onLowStockThresholdCrossed(LowStockThresholdCrossedEvent event) {
        String description = "Item " + event.itemCode() + " reached its reorder threshold. Quantity: "
                + event.quantity() + ", reorder level: " + event.reorderLevel();
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("quantity", event.quantity());
        details.put("reorderLevel", event.reorderLevel());
        auditLogService.record(event.username(), "LOW_STOCK_ALERT", "ITEM",
                event.itemId().toString(), description, null, details.toString());
        log.warn("LOW STOCK ALERT: {}", description);
    }
}
