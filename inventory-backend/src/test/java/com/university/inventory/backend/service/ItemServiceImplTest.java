package com.university.inventory.backend.service;

import com.university.inventory.backend.mapper.ItemMapper;
import com.university.inventory.backend.entity.Item;
import com.university.inventory.backend.repository.CategoryRepository;
import com.university.inventory.backend.repository.ItemRepository;
import com.university.inventory.backend.repository.StorageLocationRepository;
import org.springframework.context.ApplicationEventPublisher;
import com.university.inventory.shared.dto.InventorySummaryReportDTO;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ItemServiceImplTest {

    @Test
    void deleteDeactivatesItemAndPreservesItsRecord() {
        ItemRepository itemRepository = mock(ItemRepository.class);
        CategoryRepository categoryRepository = mock(CategoryRepository.class);
        ItemMapper itemMapper = mock(ItemMapper.class);
        ItemServiceImpl service = new ItemServiceImpl(
                itemRepository,
                mock(StorageLocationRepository.class),
                mock(ApplicationEventPublisher.class),
                categoryRepository,
                itemMapper,
                mock(ItemFactory.class),
                mock(AuditLogService.class),
                mock(com.fasterxml.jackson.databind.ObjectMapper.class));
        UUID itemId = UUID.randomUUID();
        Item item = Item.builder().id(itemId).itemCode("EQ-1").name("Projector").isActive(true).build();
        when(itemRepository.findById(itemId)).thenReturn(java.util.Optional.of(item));
        when(itemRepository.save(item)).thenReturn(item);

        service.delete(itemId, "admin");

        assertFalse(item.getIsActive());
        assertEquals("admin", item.getUpdatedBy());
        verify(itemRepository).save(item);
        verify(itemRepository, never()).delete(item);
    }

    @Test
    void inventorySummaryReportsCorrectItemCountsAndCategoryTotals() {
        ItemRepository itemRepository = mock(ItemRepository.class);
        CategoryRepository categoryRepository = mock(CategoryRepository.class);
        ItemMapper itemMapper = mock(ItemMapper.class);
        ItemServiceImpl service = new ItemServiceImpl(
                itemRepository,
                mock(StorageLocationRepository.class),
                mock(ApplicationEventPublisher.class),
                categoryRepository,
                itemMapper,
                mock(ItemFactory.class),
                mock(AuditLogService.class),
                mock(com.fasterxml.jackson.databind.ObjectMapper.class));

        when(itemRepository.count()).thenReturn(12L);
        when(itemRepository.countActiveItems()).thenReturn(9L);
        when(itemRepository.countLowStockItems()).thenReturn(2L);
        when(itemRepository.countOutOfStockItems()).thenReturn(1L);
        when(itemRepository.getTotalInventoryValue()).thenReturn(new BigDecimal("450.00"));
        when(itemRepository.getTotalAssetValue()).thenReturn(new BigDecimal("120.00"));
        when(categoryRepository.count()).thenReturn(3L);
        when(itemRepository.findLowStockItems()).thenReturn(List.of());
        when(itemRepository.findOutOfStockItems()).thenReturn(List.of());

        ItemRepository.CategoryInventorySummary category = mock(ItemRepository.CategoryInventorySummary.class);
        when(category.getCategoryId()).thenReturn(UUID.randomUUID());
        when(category.getCategoryName()).thenReturn("Equipment");
        when(category.getItemCount()).thenReturn(4L);
        when(category.getLowStockCount()).thenReturn(1L);
        when(category.getTotalValue()).thenReturn(new BigDecimal("250.00"));
        when(itemRepository.summarizeActiveInventoryByCategory()).thenReturn(List.of(category));

        InventorySummaryReportDTO report = service.generateInventorySummaryReport();

        assertEquals(12, report.getTotalItems());
        assertEquals(9, report.getActiveItems());
        assertEquals(2, report.getLowStockItems());
        assertEquals(1, report.getOutOfStockItems());
        assertEquals(3, report.getTotalCategories());
        assertEquals(new BigDecimal("450.00"), report.getTotalInventoryValue());
        assertEquals(1, report.getCategorySummaries().size());
        assertEquals("Equipment", report.getCategorySummaries().getFirst().getCategoryName());
        assertEquals(4, report.getCategorySummaries().getFirst().getItemCount());
        assertEquals(1, report.getCategorySummaries().getFirst().getLowStockCount());
        assertEquals(new BigDecimal("250.00"), report.getCategorySummaries().getFirst().getTotalValue());
    }
}
