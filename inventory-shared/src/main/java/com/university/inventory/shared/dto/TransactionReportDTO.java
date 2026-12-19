package com.university.inventory.shared.dto;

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
public class TransactionReportDTO implements Serializable {
    private LocalDateTime reportDate;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private int totalTransactions;
    private BigDecimal totalInboundValue;
    private BigDecimal totalOutboundValue;
    private BigDecimal netValue;
    private List<TransactionTypeSummaryDTO> typeSummaries;
    private List<DailyTransactionSummaryDTO> dailySummaries;
    private List<TopItemTransactionDTO> topItems;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TransactionTypeSummaryDTO implements Serializable {
        private TransactionType type;
        private int count;
        private BigDecimal totalValue;
        private int totalQuantity;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DailyTransactionSummaryDTO implements Serializable {
        private LocalDateTime date;
        private int transactionCount;
        private BigDecimal totalValue;
        private int inboundCount;
        private int outboundCount;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TopItemTransactionDTO implements Serializable {
        private UUID itemId;
        private String itemCode;
        private String itemName;
        private int transactionCount;
        private BigDecimal totalValue;
    }
}