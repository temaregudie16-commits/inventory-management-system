package com.university.inventory.shared.api;

import com.university.inventory.shared.enumtype.ItemStatus;
import com.university.inventory.shared.enumtype.TransactionType;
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
public class SearchCriteriaDTO implements Serializable {
    private String keyword;
    private UUID categoryId;
    private List<UUID> categoryIds;
    private ItemStatus status;
    private List<ItemStatus> statuses;
    private Boolean isLowStock;
    private Boolean isAsset;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private Integer minQuantity;
    private Integer maxQuantity;
    private String location;
    private UUID storageLocationId;
    private String supplier;
    private UUID performedById;
    private UUID itemId;
    private Boolean isApproved;
    private TransactionType transactionType;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private List<String> tags;
}