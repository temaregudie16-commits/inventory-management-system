package com.university.inventory.backend.service;

import com.university.inventory.shared.dto.InventorySummaryReportDTO;
import com.university.inventory.shared.dto.TransactionReportDTO;
import com.university.inventory.shared.dto.ItemDTO;
import com.university.inventory.shared.dto.TransactionDTO;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface ReportService {
    CompletableFuture<InventorySummaryReportDTO> generateInventorySummaryReportAsync();

    CompletableFuture<TransactionReportDTO> generateTransactionReportAsync(LocalDateTime startDate, LocalDateTime endDate);

    CompletableFuture<byte[]> exportItemsToCsvAsync(List<ItemDTO> items);

    CompletableFuture<byte[]> exportTransactionsToCsvAsync(List<TransactionDTO> transactions);

    CompletableFuture<byte[]> exportItemsToPdfAsync(List<ItemDTO> items);
}