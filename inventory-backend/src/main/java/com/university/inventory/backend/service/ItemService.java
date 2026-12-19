package com.university.inventory.backend.service;

import com.university.inventory.shared.api.PageRequestDTO;
import com.university.inventory.shared.api.PageResponseDTO;
import com.university.inventory.shared.api.SearchCriteriaDTO;
import com.university.inventory.shared.dto.ItemDTO;
import com.university.inventory.shared.dto.InventorySummaryReportDTO;
import com.university.inventory.shared.exception.ResourceNotFoundException;
import com.university.inventory.shared.exception.ValidationException;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface ItemService {
    ItemDTO create(ItemDTO dto, String username);

    ItemDTO update(UUID id, ItemDTO dto, String username);

    void delete(UUID id, String username);

    ItemDTO getById(UUID id);

    ItemDTO getByItemCode(String itemCode);

    ItemDTO getByBarcode(String barcode);

    PageResponseDTO<ItemDTO> search(SearchCriteriaDTO criteria, PageRequestDTO pageRequest);

    List<ItemDTO> getLowStockItems();

    List<ItemDTO> getOutOfStockItems();

    List<ItemDTO> getItemsByCategory(UUID categoryId);

    InventorySummaryReportDTO generateInventorySummaryReport();

    boolean existsByItemCode(String itemCode, UUID excludeId);

    boolean existsByBarcode(String barcode, UUID excludeId);

    void adjustStock(UUID itemId, int quantityChange, String reason, String username);
}