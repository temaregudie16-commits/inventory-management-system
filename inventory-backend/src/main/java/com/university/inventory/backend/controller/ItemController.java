package com.university.inventory.backend.controller;

import com.university.inventory.backend.service.ItemService;
import com.university.inventory.shared.api.PageRequestDTO;
import com.university.inventory.shared.api.PageResponseDTO;
import com.university.inventory.shared.api.SearchCriteriaDTO;
import com.university.inventory.shared.dto.ItemDTO;
import com.university.inventory.shared.dto.InventorySummaryReportDTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/items")
@RequiredArgsConstructor
public class ItemController {

    private final ItemService itemService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN') or hasRole('MANAGER') or hasRole('STAFF')")
    public ResponseEntity<ItemDTO> create(@Valid @RequestBody ItemDTO dto, Authentication authentication) {
        return ResponseEntity.ok(itemService.create(dto, authentication.getName()));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or hasRole('MANAGER') or hasRole('STAFF') or hasRole('VIEWER')")
    public ResponseEntity<PageResponseDTO<ItemDTO>> search(
            @ModelAttribute SearchCriteriaDTO criteria,
            @ModelAttribute PageRequestDTO pageRequest) {
        return ResponseEntity.ok(itemService.search(criteria, pageRequest));
    }

    @GetMapping("/low-stock")
    @PreAuthorize("hasRole('ADMIN') or hasRole('MANAGER') or hasRole('STAFF') or hasRole('VIEWER')")
    public ResponseEntity<List<ItemDTO>> getLowStockItems() {
        return ResponseEntity.ok(itemService.getLowStockItems());
    }

    @GetMapping("/out-of-stock")
    @PreAuthorize("hasRole('ADMIN') or hasRole('MANAGER') or hasRole('STAFF') or hasRole('VIEWER')")
    public ResponseEntity<List<ItemDTO>> getOutOfStockItems() {
        return ResponseEntity.ok(itemService.getOutOfStockItems());
    }

    @GetMapping("/category/{categoryId}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('MANAGER') or hasRole('STAFF') or hasRole('VIEWER')")
    public ResponseEntity<List<ItemDTO>> getByCategory(@PathVariable UUID categoryId) {
        return ResponseEntity.ok(itemService.getItemsByCategory(categoryId));
    }

    @GetMapping("/code/{itemCode}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('MANAGER') or hasRole('STAFF') or hasRole('VIEWER')")
    public ResponseEntity<ItemDTO> getByItemCode(@PathVariable String itemCode) {
        return ResponseEntity.ok(itemService.getByItemCode(itemCode));
    }

    @GetMapping("/barcode/{barcode}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('MANAGER') or hasRole('STAFF') or hasRole('VIEWER')")
    public ResponseEntity<ItemDTO> getByBarcode(@PathVariable String barcode) {
        return ResponseEntity.ok(itemService.getByBarcode(barcode));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('MANAGER') or hasRole('STAFF') or hasRole('VIEWER')")
    public ResponseEntity<ItemDTO> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(itemService.getById(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('MANAGER') or hasRole('STAFF')")
    public ResponseEntity<ItemDTO> update(
            @PathVariable UUID id,
            @Valid @RequestBody ItemDTO dto,
            Authentication authentication) {
        return ResponseEntity.ok(itemService.update(id, dto, authentication.getName()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable UUID id, Authentication authentication) {
        itemService.delete(id, authentication.getName());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/reports/summary")
    @PreAuthorize("hasRole('ADMIN') or hasRole('MANAGER')")
    public ResponseEntity<InventorySummaryReportDTO> getInventorySummaryReport() {
        return ResponseEntity.ok(itemService.generateInventorySummaryReport());
    }

    @PostMapping("/{id}/adjust-stock")
    @PreAuthorize("hasRole('ADMIN') or hasRole('MANAGER')")
    public ResponseEntity<Void> adjustStock(
            @PathVariable UUID id,
            @RequestParam int quantityChange,
            @RequestParam String reason,
            Authentication authentication) {
        itemService.adjustStock(id, quantityChange, reason, authentication.getName());
        return ResponseEntity.ok().build();
    }
}
