package com.university.inventory.backend.service;

import com.university.inventory.backend.mapper.TransactionMapper;
import com.university.inventory.backend.repository.ItemRepository;
import com.university.inventory.backend.repository.TransactionRepository;
import com.university.inventory.backend.repository.UserRepository;
import com.university.inventory.backend.entity.Item;
import com.university.inventory.backend.entity.User;
import com.university.inventory.shared.api.PageRequestDTO;
import com.university.inventory.shared.dto.TransactionReportDTO;
import com.university.inventory.shared.dto.TransactionDTO;
import com.university.inventory.shared.exception.InsufficientStockException;
import com.university.inventory.shared.enumtype.TransactionType;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.never;

class TransactionServiceImplTest {

    @Test
    void transactionReportHandlesEnumDateAndNullCostAggregates() {
        TransactionRepository transactionRepository = mock(TransactionRepository.class);
        TransactionServiceImpl service = new TransactionServiceImpl(
                transactionRepository,
                mock(ItemRepository.class),
                mock(UserRepository.class),
                mock(TransactionMapper.class),
                mock(AuditLogService.class),
                mock(ApplicationEventPublisher.class),
                mock(com.fasterxml.jackson.databind.ObjectMapper.class));

        LocalDate reportDate = LocalDate.of(2026, 4, 18);
        UUID itemId = UUID.randomUUID();
        when(transactionRepository.getTransactionTypeSummary(null, null)).thenReturn(List.of(
                new Object[]{TransactionType.RECEIPT, 2L, null, 5L},
                new Object[]{TransactionType.ISSUE, 1L, new BigDecimal("12.50"), 2L}));
        when(transactionRepository.getDailyTransactionSummary(null, null)).thenReturn(
                java.util.Collections.singletonList(new Object[]{Date.valueOf(reportDate), 2L, null, 1L, 1L}));
        when(transactionRepository.getTopItemsByTransactionCount(isNull(), isNull(), any(Pageable.class))).thenReturn(
                java.util.Collections.singletonList(new Object[]{itemId, "IT-100", "Lab Supplies", 1L, null}));

        TransactionReportDTO report = service.generateTransactionReport(null, null);

        assertEquals(3, report.getTotalTransactions());
        assertEquals(BigDecimal.ZERO, report.getTotalInboundValue());
        assertEquals(new BigDecimal("12.50"), report.getTotalOutboundValue());
        assertEquals(TransactionType.RECEIPT, report.getTypeSummaries().getFirst().getType());
        assertEquals(BigDecimal.ZERO, report.getTypeSummaries().getFirst().getTotalValue());
        assertEquals(LocalDateTime.of(2026, 4, 18, 0, 0), report.getDailySummaries().getFirst().getDate());
        assertEquals(BigDecimal.ZERO, report.getDailySummaries().getFirst().getTotalValue());
        assertEquals(BigDecimal.ZERO, report.getTopItems().getFirst().getTotalValue());
    }

    @Test
    void transactionSearchUsesDynamicSpecificationWhenOptionalFiltersAreAbsent() {
        TransactionRepository transactionRepository = mock(TransactionRepository.class);
        TransactionServiceImpl service = new TransactionServiceImpl(
                transactionRepository,
                mock(ItemRepository.class),
                mock(UserRepository.class),
                mock(TransactionMapper.class),
                mock(AuditLogService.class),
                mock(ApplicationEventPublisher.class),
                mock(com.fasterxml.jackson.databind.ObjectMapper.class));
        when(transactionRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        service.search(null, PageRequestDTO.builder().page(0).size(10).sortBy("transactionDate").build());

        verify(transactionRepository).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    void createRejectsOutboundTransactionWhenQuantityExceedsAvailableStock() {
        TransactionRepository transactionRepository = mock(TransactionRepository.class);
        ItemRepository itemRepository = mock(ItemRepository.class);
        UserRepository userRepository = mock(UserRepository.class);
        TransactionServiceImpl service = new TransactionServiceImpl(
                transactionRepository,
                itemRepository,
                userRepository,
                mock(TransactionMapper.class),
                mock(AuditLogService.class),
                mock(ApplicationEventPublisher.class),
                mock(com.fasterxml.jackson.databind.ObjectMapper.class));

        UUID itemId = UUID.randomUUID();
        User user = User.builder().id(UUID.randomUUID()).username("staff").fullName("Store Staff").build();
        Item item = Item.builder().id(itemId).itemCode("IT-01").name("Printer Paper").quantity(3).build();
        when(userRepository.findByUsername("staff")).thenReturn(java.util.Optional.of(user));
        when(itemRepository.findById(itemId)).thenReturn(java.util.Optional.of(item));

        TransactionDTO request = TransactionDTO.builder()
                .itemId(itemId)
                .transactionType(TransactionType.ISSUE)
                .quantity(4)
                .transactionDate(LocalDateTime.now())
                .build();

        assertThrows(InsufficientStockException.class, () -> service.create(request, "staff"));
        verify(transactionRepository, never()).save(any());
        verify(itemRepository, never()).save(any());
        assertEquals(3, item.getQuantity());
    }

}
