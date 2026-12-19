package com.university.inventory.backend.service.export;

import com.university.inventory.shared.dto.ItemDTO;

import java.util.List;

public interface ItemExportStrategy {
    String format();
    byte[] export(List<ItemDTO> items);
}
