package com.university.inventory.backend.controller;

import com.university.inventory.backend.service.TransactionService;
import com.university.inventory.shared.api.PageRequestDTO;
import com.university.inventory.shared.api.PageResponseDTO;
import com.university.inventory.shared.api.SearchCriteriaDTO;
import com.university.inventory.shared.dto.TransactionDTO;
import com.university.inventory.shared.dto.TransactionReportDTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactionService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN') or hasRole('MANAGER') or hasRole('STAFF')")
    public ResponseEntity<TransactionDTO> create(@Valid @RequestBody TransactionDTO dto, Authentication authentication) {
        return ResponseEntity.ok(transactionService.create(dto, authentication.getName()));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or hasRole('MANAGER') or hasRole('STAFF') or hasRole('VIEWER')")
    public ResponseEntity<PageResponseDTO<TransactionDTO>> search(
            @ModelAttribute SearchCriteriaDTO criteria,
            @ModelAttribute PageRequestDTO pageRequest) {
        return ResponseEntity.ok(transactionService.search(criteria, pageRequest));
    }

    @GetMapping("/item/{itemId}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('MANAGER') or hasRole('STAFF') or hasRole('VIEWER')")
    public ResponseEntity<List<TransactionDTO>> getByItem(@PathVariable UUID itemId) {
        return ResponseEntity.ok(transactionService.getByItemId(itemId));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('MANAGER') or hasRole('STAFF') or hasRole('VIEWER')")
    public ResponseEntity<TransactionDTO> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(transactionService.getById(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('MANAGER')")
    public ResponseEntity<TransactionDTO> update(
            @PathVariable UUID id,
            @Valid @RequestBody TransactionDTO dto,
            Authentication authentication) {
        return ResponseEntity.ok(transactionService.update(id, dto, authentication.getName()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable UUID id, Authentication authentication) {
        transactionService.delete(id, authentication.getName());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasRole('ADMIN') or hasRole('MANAGER')")
    public ResponseEntity<Void> approve(@PathVariable UUID id, Authentication authentication) {
        transactionService.approveTransaction(id, authentication.getName());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasRole('ADMIN') or hasRole('MANAGER')")
    public ResponseEntity<Void> reject(@PathVariable UUID id, Authentication authentication) {
        transactionService.rejectTransaction(id, authentication.getName());
        return ResponseEntity.ok().build();
    }

    @GetMapping("/reports/transactions")
    @PreAuthorize("hasRole('ADMIN') or hasRole('MANAGER')")
    public ResponseEntity<TransactionReportDTO> getTransactionReport(
            @RequestParam(name = "startDate", required = false) LocalDateTime startDate,
            @RequestParam(name = "endDate", required = false) LocalDateTime endDate) {
        return ResponseEntity.ok(transactionService.generateTransactionReport(startDate, endDate));
    }
}
