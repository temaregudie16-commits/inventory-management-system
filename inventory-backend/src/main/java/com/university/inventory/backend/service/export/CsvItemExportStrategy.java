package com.university.inventory.backend.service.export;

import com.university.inventory.backend.service.ReportService;
import com.university.inventory.shared.dto.ItemDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class CsvItemExportStrategy implements ItemExportStrategy {
    private final ReportService reportService;

    @Override public String format() { return "csv"; }

    @Override
    public byte[] export(List<ItemDTO> items) {
        return reportService.exportItemsToCsvAsync(items).join();
    }
}
