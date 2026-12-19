package com.university.inventory.backend.service;

import com.university.inventory.backend.mapper.ItemMapper;
import com.university.inventory.backend.mapper.TransactionMapper;
import com.university.inventory.backend.repository.ItemRepository;
import com.university.inventory.backend.repository.TransactionRepository;
import com.university.inventory.shared.dto.InventorySummaryReportDTO;
import com.university.inventory.shared.dto.ItemDTO;
import com.university.inventory.shared.dto.TransactionDTO;
import com.university.inventory.shared.dto.TransactionReportDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReportServiceImpl implements ReportService {

    private final ItemRepository itemRepository;
    private final TransactionRepository transactionRepository;
    private final ItemMapper itemMapper;
    private final TransactionMapper transactionMapper;
    private final ItemService itemService;
    private final TransactionService transactionService;

    @Override
    @Async("reportExecutor")
    public CompletableFuture<InventorySummaryReportDTO> generateInventorySummaryReportAsync() {
        log.info("Starting async inventory summary report generation");
        InventorySummaryReportDTO report = itemService.generateInventorySummaryReport();
        log.info("Completed async inventory summary report generation");
        return CompletableFuture.completedFuture(report);
    }

    @Override
    @Async("reportExecutor")
    public CompletableFuture<TransactionReportDTO> generateTransactionReportAsync(LocalDateTime startDate, LocalDateTime endDate) {
        log.info("Starting async transaction report generation for period: {} to {}", startDate, endDate);
        TransactionReportDTO report = transactionService.generateTransactionReport(startDate, endDate);
        log.info("Completed async transaction report generation");
        return CompletableFuture.completedFuture(report);
    }

    @Override
    @Async("reportExecutor")
    public CompletableFuture<byte[]> exportItemsToCsvAsync(List<ItemDTO> items) {
        log.info("Starting async CSV export for {} items", items.size());

        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        PrintWriter writer = new PrintWriter(outputStream);

        // Write header
        writer.println("Item Code,Name,Category,Unit of Measure,Unit Price,Quantity,Reorder Level,Max Stock Level,Location,Supplier,Status,Total Value");

        // Write data
        for (ItemDTO item : items) {
            writer.printf("%s,%s,%s,%s,%.4f,%d,%d,%d,%s,%s,%s,%.4f%n",
                escapeCsv(item.getItemCode()),
                escapeCsv(item.getName()),
                escapeCsv(item.getCategory() != null ? item.getCategory().getName() : ""),
                escapeCsv(item.getUnitOfMeasure()),
                item.getUnitPrice(),
                item.getQuantity(),
                item.getReorderLevel(),
                item.getMaxStockLevel() != null ? item.getMaxStockLevel() : 0,
                escapeCsv(item.getStorageLocationName() != null ? item.getStorageLocationName() : item.getLocation()),
                escapeCsv(item.getSupplier()),
                item.getStatus() != null ? item.getStatus().name() : "",
                item.getTotalValue()
            );
        }

        writer.flush();
        log.info("Completed async CSV export for items");
        return CompletableFuture.completedFuture(outputStream.toByteArray());
    }

    @Override
    @Async("reportExecutor")
    public CompletableFuture<byte[]> exportTransactionsToCsvAsync(List<TransactionDTO> transactions) {
        log.info("Starting async CSV export for {} transactions", transactions.size());

        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        PrintWriter writer = new PrintWriter(outputStream);

        // Write header
        writer.println("Transaction ID,Item Code,Item Name,Type,Quantity,Unit Cost,Total Cost,Reference,Date,Performed By,Approved,Notes");

        // Write data
        for (TransactionDTO txn : transactions) {
            writer.printf("%s,%s,%s,%s,%d,%.4f,%.4f,%s,%s,%s,%s,%s%n",
                txn.getId(),
                escapeCsv(txn.getItem() != null ? txn.getItem().getItemCode() : ""),
                escapeCsv(txn.getItem() != null ? txn.getItem().getName() : ""),
                txn.getTransactionType() != null ? txn.getTransactionType().name() : "",
                txn.getQuantity(),
                txn.getUnitCost() != null ? txn.getUnitCost() : 0,
                txn.getTotalCost() != null ? txn.getTotalCost() : 0,
                escapeCsv(txn.getReferenceNumber()),
                txn.getTransactionDate() != null ? txn.getTransactionDate().toString() : "",
                escapeCsv(txn.getPerformedByName()),
                txn.getIsApproved() ? "Yes" : "No",
                escapeCsv(txn.getNotes())
            );
        }

        writer.flush();
        log.info("Completed async CSV export for transactions");
        return CompletableFuture.completedFuture(outputStream.toByteArray());
    }

    @Override
    @Async("reportExecutor")
    public CompletableFuture<byte[]> exportItemsToPdfAsync(List<ItemDTO> items) {
        log.info("Starting async PDF export for {} items", items.size());

        // In a real implementation, you would use a PDF library like iText or Apache PDFBox
        // For now, return a simple text representation
        StringBuilder sb = new StringBuilder();
        sb.append("INVENTORY REPORT\n");
        sb.append("Generated: ").append(LocalDateTime.now()).append("\n");
        sb.append("Total Items: ").append(items.size()).append("\n\n");

        for (ItemDTO item : items) {
            sb.append(String.format("%s - %s | Qty: %d | Price: %.2f | Status: %s\n",
                item.getItemCode(), item.getName(), item.getQuantity(),
                item.getUnitPrice(), item.getStatus()));
        }

        log.info("Completed async PDF export for items");
        return CompletableFuture.completedFuture(sb.toString().getBytes());
    }

    private String escapeCsv(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}