package com.university.inventory.backend.service;

import com.university.inventory.shared.dto.ItemDTO;
import com.university.inventory.shared.dto.TransactionDTO;
import com.university.inventory.backend.service.export.ItemExportStrategy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.util.UUID;
import java.time.LocalDateTime;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
@Slf4j
public class FileServiceImpl implements FileService {

    @Value("${app.file.export-dir:./exports}")
    private String exportDir;

    @Value("${app.file.upload-dir:./uploads}")
    private String uploadDir;

    private final ReportService reportService;
    private final List<ItemExportStrategy> itemExportStrategies;

    @Override
    @Async("taskExecutor")
    public CompletableFuture<byte[]> exportItemsToCsv(List<ItemDTO> items) {
        return CompletableFuture.completedFuture(exportWithStrategy("csv", items));
    }

    @Override
    @Async("taskExecutor")
    public CompletableFuture<byte[]> exportTransactionsToCsv(List<TransactionDTO> transactions) {
        return reportService.exportTransactionsToCsvAsync(transactions);
    }

    @Override
    @Async("taskExecutor")
    public CompletableFuture<byte[]> exportItemsToExcel(List<ItemDTO> items) {
        return CompletableFuture.completedFuture(exportWithStrategy("xlsx", items));
    }

    private byte[] exportWithStrategy(String format, List<ItemDTO> items) {
        return itemExportStrategies.stream()
                .filter(strategy -> strategy.format().equalsIgnoreCase(format))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unsupported export format: " + format))
                .export(items);
    }

    @Override
    public List<ItemDTO> importItemsFromCsv(MultipartFile file) throws IOException {
        log.info("Importing items from CSV file: {}", file.getOriginalFilename());

        List<ItemDTO> items = new ArrayList<>();

        try (Reader reader = new BufferedReader(new InputStreamReader(file.getInputStream()));
             CSVParser csvParser = new CSVParser(reader, CSVFormat.DEFAULT.builder()
                 .setHeader()
                 .setSkipHeaderRecord(true)
                 .setIgnoreHeaderCase(true)
                 .setTrim(true)
                 .build())) {

            for (CSVRecord record : csvParser) {
                ItemDTO item = parseItemRecord(record);
                if (item != null) {
                    items.add(item);
                }
            }
        }

        log.info("Successfully imported {} items from CSV", items.size());
        return items;
    }

    @Override
    public List<TransactionDTO> importTransactionsFromCsv(MultipartFile file) throws IOException {
        log.info("Importing transactions from CSV file: {}", file.getOriginalFilename());

        List<TransactionDTO> transactions = new ArrayList<>();

        try (Reader reader = new BufferedReader(new InputStreamReader(file.getInputStream()));
             CSVParser csvParser = new CSVParser(reader, CSVFormat.DEFAULT.builder()
                 .setHeader()
                 .setSkipHeaderRecord(true)
                 .setIgnoreHeaderCase(true)
                 .setTrim(true)
                 .build())) {

            for (CSVRecord record : csvParser) {
                TransactionDTO transaction = parseTransactionRecord(record);
                if (transaction != null) {
                    transactions.add(transaction);
                }
            }
        }

        log.info("Successfully imported {} transactions from CSV", transactions.size());
        return transactions;
    }

    @Override
    public void saveFile(String fileName, byte[] content) throws IOException {
        Path path = Paths.get(exportDir, fileName);
        Files.createDirectories(path.getParent());
        Files.write(path, content);
        log.info("Saved file: {}", path);
    }

    @Override
    public byte[] readFile(String fileName) throws IOException {
        Path path = Paths.get(exportDir, fileName);
        return Files.readAllBytes(path);
    }

    @Override
    public void deleteFile(String fileName) throws IOException {
        Path path = Paths.get(exportDir, fileName);
        Files.deleteIfExists(path);
        log.info("Deleted file: {}", path);
    }

    @Override
    public List<String> listFiles(String directory) {
        try {
            Path dirPath = Paths.get(exportDir, directory);
            if (!Files.exists(dirPath)) {
                return List.of();
            }
            return Files.list(dirPath)
                .map(Path::getFileName)
                .map(Path::toString)
                .toList();
        } catch (IOException e) {
            log.error("Error listing files in directory: {}", directory, e);
            return List.of();
        }
    }

    private ItemDTO parseItemRecord(CSVRecord record) {
        try {
            return ItemDTO.builder()
                .itemCode(record.get("Item Code"))
                .name(record.get("Name"))
                .description(record.get("Description"))
                .categoryId(parseUUID(record.get("Category ID")))
                .unitOfMeasure(record.get("Unit of Measure"))
                .unitPrice(parseBigDecimal(record.get("Unit Price")))
                .quantity(parseInt(record.get("Quantity")))
                .reorderLevel(parseInt(record.get("Reorder Level")))
                .maxStockLevel(parseInt(record.get("Max Stock Level")))
                .location(record.get("Location"))
                .supplier(record.get("Supplier"))
                .manufacturer(record.get("Manufacturer"))
                .barcode(record.get("Barcode"))
                .serialNumber(record.get("Serial Number"))
                .status(parseItemStatus(record.get("Status")))
                .isActive(parseBoolean(record.get("Is Active")))
                .isAsset(parseBoolean(record.get("Is Asset")))
                .build();
        } catch (Exception e) {
            log.warn("Failed to parse item record: {}", record, e);
            return null;
        }
    }

    private TransactionDTO parseTransactionRecord(CSVRecord record) {
        try {
            return TransactionDTO.builder()
                .itemId(parseUUID(record.get("Item ID")))
                .transactionType(parseTransactionType(record.get("Type")))
                .quantity(parseInt(record.get("Quantity")))
                .unitCost(parseBigDecimal(record.get("Unit Cost")))
                .totalCost(parseBigDecimal(record.get("Total Cost")))
                .referenceNumber(record.get("Reference"))
                .notes(record.get("Notes"))
                .sourceLocation(record.get("Source Location"))
                .destinationLocation(record.get("Destination Location"))
                .transactionDate(parseLocalDateTime(record.get("Date")))
                .performedById(parseUUID(record.get("Performed By ID")))
                .performedByName(record.get("Performed By Name"))
                .build();
        } catch (Exception e) {
            log.warn("Failed to parse transaction record: {}", record, e);
            return null;
        }
    }

    private UUID parseUUID(String value) {
        if (value == null || value.trim().isEmpty()) return null;
        try {
            return UUID.fromString(value.trim());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private java.math.BigDecimal parseBigDecimal(String value) {
        if (value == null || value.trim().isEmpty()) return null;
        try {
            return new java.math.BigDecimal(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Integer parseInt(String value) {
        if (value == null || value.trim().isEmpty()) return null;
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Boolean parseBoolean(String value) {
        if (value == null || value.trim().isEmpty()) return null;
        return Boolean.parseBoolean(value.trim());
    }

    private com.university.inventory.shared.enumtype.ItemStatus parseItemStatus(String value) {
        if (value == null || value.trim().isEmpty()) return null;
        try {
            return com.university.inventory.shared.enumtype.ItemStatus.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private com.university.inventory.shared.enumtype.TransactionType parseTransactionType(String value) {
        if (value == null || value.trim().isEmpty()) return null;
        try {
            return com.university.inventory.shared.enumtype.TransactionType.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private LocalDateTime parseLocalDateTime(String value) {
        if (value == null || value.trim().isEmpty()) return null;
        try {
            return LocalDateTime.parse(value.trim());
        } catch (Exception e) {
            return null;
        }
    }
}