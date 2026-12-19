package com.university.inventory.shared.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InventorySummaryReportDTO implements Serializable {

    private LocalDateTime reportDate;
    private int totalCategories;
    private int totalItems;
    private int activeItems;
    private int lowStockItems;
    private int outOfStockItems;
    private BigDecimal totalInventoryValue;
    private BigDecimal totalAssetValue;
    private List<CategorySummaryDTO> categorySummaries;
    private List<ItemAlertDTO> alerts;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CategorySummaryDTO implements Serializable {
        private UUID categoryId;
        private String categoryName;
        private int itemCount;
        private int lowStockCount;
        private BigDecimal totalValue;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ItemAlertDTO implements Serializable {
        private UUID itemId;
        private String itemCode;
        private String itemName;
        private String alertType;
        private String message;
        private String severity;
    }
}