package com.university.inventory.backend.service.export;

import com.university.inventory.shared.dto.ItemDTO;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ExcelItemExportStrategyTest {
    @Test
    void exportsARealXlsxWorkbookWithInventoryRows() throws Exception {
        ItemDTO item = ItemDTO.builder().itemCode("IT-101").name("Printer Paper")
                .unitPrice(new BigDecimal("12.50")).quantity(4).reorderLevel(2).build();

        byte[] output = new ExcelItemExportStrategy().export(List.of(item));

        try (var workbook = WorkbookFactory.create(new ByteArrayInputStream(output))) {
            assertEquals("Inventory", workbook.getSheetAt(0).getSheetName());
            assertEquals("Item Code", workbook.getSheetAt(0).getRow(0).getCell(0).getStringCellValue());
            assertEquals("IT-101", workbook.getSheetAt(0).getRow(1).getCell(0).getStringCellValue());
        }
    }
}
