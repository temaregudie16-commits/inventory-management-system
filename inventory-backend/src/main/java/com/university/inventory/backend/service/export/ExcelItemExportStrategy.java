package com.university.inventory.backend.service.export;

import com.university.inventory.shared.dto.ItemDTO;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

@Component
public class ExcelItemExportStrategy implements ItemExportStrategy {
    @Override public String format() { return "xlsx"; }

    @Override
    public byte[] export(List<ItemDTO> items) {
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Inventory");
            String[] headers = {"Item Code", "Name", "Category", "Unit", "Unit Price", "Quantity",
                    "Reorder Level", "Location", "Supplier", "Status", "Total Value"};
            Row header = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) header.createCell(i).setCellValue(headers[i]);
            int rowIndex = 1;
            for (ItemDTO item : items) {
                Row row = sheet.createRow(rowIndex++);
                set(row, 0, item.getItemCode());
                set(row, 1, item.getName());
                set(row, 2, item.getCategory() == null ? "" : item.getCategory().getName());
                set(row, 3, item.getUnitOfMeasure());
                set(row, 4, item.getUnitPrice() == null ? 0 : item.getUnitPrice().doubleValue());
                set(row, 5, item.getQuantity() == null ? 0 : item.getQuantity());
                set(row, 6, item.getReorderLevel() == null ? 0 : item.getReorderLevel());
                set(row, 7, item.getStorageLocationName() != null ? item.getStorageLocationName() : item.getLocation());
                set(row, 8, item.getSupplier());
                set(row, 9, item.getStatus() == null ? "" : item.getStatus().name());
                set(row, 10, item.getTotalValue() == null ? 0 : item.getTotalValue().doubleValue());
            }
            for (int i = 0; i < headers.length; i++) sheet.autoSizeColumn(i);
            workbook.write(output);
            return output.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Could not create Excel export.", e);
        }
    }

    private void set(Row row, int index, String value) {
        row.createCell(index).setCellValue(value == null ? "" : value);
    }

    private void set(Row row, int index, double value) {
        row.createCell(index).setCellValue(value);
    }
}
