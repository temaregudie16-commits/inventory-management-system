package com.university.inventory.backend.controller;

import com.university.inventory.backend.service.FileService;
import com.university.inventory.backend.service.ItemService;
import com.university.inventory.shared.api.PageRequestDTO;
import com.university.inventory.shared.api.PageResponseDTO;
import com.university.inventory.shared.dto.ItemDTO;
import com.university.inventory.shared.enumtype.ItemStatus;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.usermodel.WorkbookFactory;

@RestController
@RequestMapping("/items")
@RequiredArgsConstructor
public class ItemImportExportController {
    private final ItemService itemService;
    private final FileService fileService;
    private final Validator validator;

    @PostMapping(value = "/import/csv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ResponseEntity<Map<String, Object>> importCsv(@RequestPart("file") MultipartFile file,
                                                          Authentication authentication) throws Exception {
        if (file.isEmpty()) return ResponseEntity.badRequest().body(Map.of("message", "Choose a non-empty CSV file."));
        List<String> errors = new ArrayList<>();
        int imported = 0;
        int rowNumber = 1;
        try (InputStreamReader reader = new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8);
             CSVParser parser = CSVParser.parse(reader, CSVFormat.DEFAULT.builder()
                     .setHeader().setSkipHeaderRecord(true).setIgnoreHeaderCase(true).setTrim(true).build())) {
            Set<String> required = Set.of("item code", "name", "category id", "unit price");
            Set<String> headers = new HashSet<>();
            parser.getHeaderMap().keySet().forEach(h -> headers.add(h.trim().toLowerCase(Locale.ROOT)));
            if (!headers.containsAll(required)) {
                return ResponseEntity.badRequest().body(Map.of("message",
                        "CSV must include headers: Item Code, Name, Category ID, Unit Price."));
            }
            for (CSVRecord record : parser) {
                rowNumber++;
                try {
                    ItemDTO dto = ItemDTO.builder()
                            .itemCode(value(record, "Item Code"))
                            .name(value(record, "Name"))
                            .description(value(record, "Description"))
                            .categoryId(UUID.fromString(value(record, "Category ID")))
                            .unitOfMeasure(defaultValue(value(record, "Unit of Measure"), "PCS"))
                            .unitPrice(new BigDecimal(value(record, "Unit Price")))
                            .quantity(integer(value(record, "Quantity"), 0))
                            .reorderLevel(integer(value(record, "Reorder Level"), 10))
                            .maxStockLevel(optionalInteger(value(record, "Max Stock Level")))
                            .location(value(record, "Location"))
                            .supplier(value(record, "Supplier"))
                            .manufacturer(value(record, "Manufacturer"))
                            .barcode(value(record, "Barcode"))
                            .serialNumber(value(record, "Serial Number"))
                            .status(status(value(record, "Status")))
                            .isActive(true)
                            .isAsset(Boolean.parseBoolean(defaultValue(value(record, "Is Asset"), "false")))
                            .build();
                    var violations = validator.validate(dto);
                    if (!violations.isEmpty()) {
                        throw new IllegalArgumentException(violations.iterator().next().getPropertyPath() + ": " + violations.iterator().next().getMessage());
                    }
                    if (itemService.existsByItemCode(dto.getItemCode(), null)) {
                        throw new IllegalArgumentException("Item Code already exists.");
                    }
                    if (dto.getBarcode() != null && !dto.getBarcode().isBlank()
                            && itemService.existsByBarcode(dto.getBarcode(), null)) {
                        throw new IllegalArgumentException("Barcode already exists.");
                    }
                    itemService.create(dto, authentication.getName());
                    imported++;
                } catch (Exception rowError) {
                    errors.add("Row " + rowNumber + ": " + safeMessage(rowError));
                }
            }
        }
        return ResponseEntity.ok(Map.of("imported", imported, "failed", errors.size(), "errors", errors));
    }

    @PostMapping(value = "/import/xlsx", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ResponseEntity<Map<String, Object>> importExcel(@RequestPart("file") MultipartFile file,
                                                            Authentication authentication) throws Exception {
        if (file.isEmpty()) return ResponseEntity.badRequest().body(Map.of("message", "Choose a non-empty Excel file."));
        List<String> errors = new ArrayList<>();
        int imported = 0;
        try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {
            if (workbook.getNumberOfSheets() == 0) {
                return ResponseEntity.badRequest().body(Map.of("message", "The workbook does not contain a worksheet."));
            }
            Sheet sheet = workbook.getSheetAt(0);
            if (sheet.getPhysicalNumberOfRows() < 2 || sheet.getRow(0) == null) {
                return ResponseEntity.badRequest().body(Map.of("message", "The first worksheet must contain a header and at least one item row."));
            }
            DataFormatter formatter = new DataFormatter();
            Row headerRow = sheet.getRow(0);
            Map<String, Integer> headers = new HashMap<>();
            for (Cell cell : headerRow) headers.put(formatter.formatCellValue(cell).trim().toLowerCase(Locale.ROOT), cell.getColumnIndex());
            for (String required : List.of("item code", "name", "category id", "unit price")) {
                if (!headers.containsKey(required)) return ResponseEntity.badRequest().body(Map.of("message", "Missing required Excel column: " + required));
            }
            for (int index = 1; index <= sheet.getLastRowNum(); index++) {
                Row row = sheet.getRow(index);
                if (row == null) continue;
                int rowNumber = index + 1;
                try {
                    String itemCode = cell(row, headers, "item code", formatter);
                    String name = cell(row, headers, "name", formatter);
                    String categoryId = cell(row, headers, "category id", formatter);
                    ItemDTO dto = ItemDTO.builder()
                            .itemCode(itemCode).name(name)
                            .description(cell(row, headers, "description", formatter))
                            .categoryId(UUID.fromString(categoryId))
                            .unitOfMeasure(defaultValue(cell(row, headers, "unit of measure", formatter), "PCS"))
                            .unitPrice(new BigDecimal(cell(row, headers, "unit price", formatter)))
                            .quantity(integer(cell(row, headers, "quantity", formatter), 0))
                            .reorderLevel(integer(cell(row, headers, "reorder level", formatter), 10))
                            .maxStockLevel(optionalInteger(cell(row, headers, "max stock level", formatter)))
                            .location(cell(row, headers, "location", formatter))
                            .supplier(cell(row, headers, "supplier", formatter))
                            .manufacturer(cell(row, headers, "manufacturer", formatter))
                            .barcode(cell(row, headers, "barcode", formatter))
                            .serialNumber(cell(row, headers, "serial number", formatter))
                            .status(status(cell(row, headers, "status", formatter)))
                            .isActive(true)
                            .isAsset(Boolean.parseBoolean(defaultValue(cell(row, headers, "is asset", formatter), "false")))
                            .build();
                    saveImported(dto, authentication);
                    imported++;
                } catch (Exception rowError) {
                    errors.add("Row " + rowNumber + ": " + safeMessage(rowError));
                }
            }
        }
        return ResponseEntity.ok(Map.of("imported", imported, "failed", errors.size(), "errors", errors));
    }

    private void saveImported(ItemDTO dto, Authentication authentication) {
        var violations = validator.validate(dto);
        if (!violations.isEmpty()) {
            var violation = violations.iterator().next();
            throw new IllegalArgumentException(violation.getPropertyPath() + ": " + violation.getMessage());
        }
        if (itemService.existsByItemCode(dto.getItemCode(), null)) throw new IllegalArgumentException("Item Code already exists.");
        if (dto.getBarcode() != null && !dto.getBarcode().isBlank()
                && itemService.existsByBarcode(dto.getBarcode(), null)) throw new IllegalArgumentException("Barcode already exists.");
        itemService.create(dto, authentication.getName());
    }

    private static String cell(Row row, Map<String, Integer> headers, String name, DataFormatter formatter) {
        Integer index = headers.get(name);
        if (index == null) return "";
        Cell value = row.getCell(index, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
        return value == null ? "" : formatter.formatCellValue(value).trim();
    }

    @GetMapping("/export/csv")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','STAFF','VIEWER')")
    public ResponseEntity<byte[]> exportCsv() throws Exception {
        byte[] bytes = fileService.exportItemsToCsv(loadAllItems()).join();
        return download(bytes, "inventory-items.csv", "text/csv");
    }

    @GetMapping("/export/xlsx")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','STAFF','VIEWER')")
    public ResponseEntity<byte[]> exportExcel() throws Exception {
        byte[] bytes = fileService.exportItemsToExcel(loadAllItems()).join();
        return download(bytes, "inventory-items.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
    }

    private List<ItemDTO> loadAllItems() {
        List<ItemDTO> result = new ArrayList<>();
        int page = 0;
        PageResponseDTO<ItemDTO> response;
        do {
            response = itemService.search(null, PageRequestDTO.builder()
                    .page(page++).size(100).sortBy("name").sortDirection("asc").build());
            if (response.getContent() != null) result.addAll(response.getContent());
        } while (page < response.getTotalPages());
        return result;
    }

    private ResponseEntity<byte[]> download(byte[] bytes, String filename, String contentType) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType(contentType))
                .body(bytes);
    }

    private static String value(CSVRecord record, String key) {
        try { return record.isMapped(key) ? record.get(key).trim() : ""; }
        catch (Exception ignored) { return ""; }
    }
    private static String defaultValue(String value, String fallback) { return value == null || value.isBlank() ? fallback : value; }
    private static int integer(String value, int fallback) { return value == null || value.isBlank() ? fallback : Integer.parseInt(value); }
    private static Integer optionalInteger(String value) { return value == null || value.isBlank() ? null : Integer.valueOf(value); }
    private static ItemStatus status(String value) { return value == null || value.isBlank() ? ItemStatus.ACTIVE : ItemStatus.valueOf(value.toUpperCase(Locale.ROOT)); }
    private static String safeMessage(Exception error) { return error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage(); }
}
