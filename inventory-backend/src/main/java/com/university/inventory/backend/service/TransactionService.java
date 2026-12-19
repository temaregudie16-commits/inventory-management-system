package com.university.inventory.backend.service;

import com.university.inventory.shared.api.PageRequestDTO;
import com.university.inventory.shared.api.PageResponseDTO;
import com.university.inventory.shared.api.SearchCriteriaDTO;
import com.university.inventory.shared.dto.TransactionDTO;
import com.university.inventory.shared.dto.TransactionReportDTO;
import com.university.inventory.shared.enumtype.TransactionType;
import com.university.inventory.shared.exception.ResourceNotFoundException;
import com.university.inventory.shared.exception.ValidationException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface TransactionService {
    TransactionDTO create(TransactionDTO dto, String username);

    TransactionDTO update(UUID id, TransactionDTO dto, String username);

    void delete(UUID id, String username);

    TransactionDTO getById(UUID id);

    PageResponseDTO<TransactionDTO> search(SearchCriteriaDTO criteria, PageRequestDTO pageRequest);

    List<TransactionDTO> getByItemId(UUID itemId);

    TransactionReportDTO generateTransactionReport(LocalDateTime startDate, LocalDateTime endDate);

    void approveTransaction(UUID id, String username);

    void rejectTransaction(UUID id, String username);
}