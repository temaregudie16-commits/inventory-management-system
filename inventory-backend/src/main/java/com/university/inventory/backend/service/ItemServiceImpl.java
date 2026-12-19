
package com.university.inventory.backend.service;

import com.university.inventory.backend.entity.Category;
import com.university.inventory.backend.entity.Item;
import com.university.inventory.backend.mapper.ItemMapper;
import com.university.inventory.backend.repository.CategoryRepository;
import com.university.inventory.backend.repository.ItemRepository;
import com.university.inventory.backend.repository.StorageLocationRepository;
import com.university.inventory.backend.entity.StorageLocation;
import com.university.inventory.backend.event.LowStockThresholdCrossedEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.university.inventory.shared.api.PageRequestDTO;
import com.university.inventory.shared.api.PageResponseDTO;
import com.university.inventory.shared.api.SearchCriteriaDTO;
import com.university.inventory.shared.dto.InventorySummaryReportDTO;
import com.university.inventory.shared.dto.ItemDTO;
import com.university.inventory.shared.enumtype.ItemStatus;
import com.university.inventory.shared.exception.ResourceNotFoundException;
import com.university.inventory.shared.exception.ValidationException;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class ItemServiceImpl implements ItemService {

    private final ItemRepository itemRepository;
    private final StorageLocationRepository storageLocationRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final CategoryRepository categoryRepository;
    private final ItemMapper itemMapper;
    private final ItemFactory itemFactory;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;

    @Override
    public ItemDTO create(ItemDTO dto, String username) {

        validateItem(dto, null);

        Category category = categoryRepository.findById(dto.getCategoryId())
            .orElseThrow(() ->
                new ResourceNotFoundException("Category", dto.getCategoryId())
            );

        Item item = itemFactory.create(dto, category,
                resolveStorageLocation(dto.getStorageLocationId()), username);

        Item saved = itemRepository.save(item);
        publishLowStockIfThresholdCrossed(saved, false, username);

        auditLogService.record(
            username,
            "CREATE",
            "ITEM",
            saved.getId().toString(),
            "Created item " + saved.getName(),
            null,
            createItemSnapshot(saved)
        );

        log.info(
            "Created item: {} ({}) by {}",
            saved.getName(),
            saved.getItemCode(),
            username
        );

        return itemMapper.toDTO(saved);
    }

    @Override
    public ItemDTO update(UUID id, ItemDTO dto, String username) {

        Item item = itemRepository.findById(id)
            .orElseThrow(() ->
                new ResourceNotFoundException("Item", id)
            );

        if (!Boolean.TRUE.equals(item.getIsActive())) {
            throw new ResourceNotFoundException("Active item", id);
        }

        String oldSnapshot = createItemSnapshot(item);
        boolean wasLowStock = isLowStockAlertState(item);

        validateItem(dto, id);

        Category category = categoryRepository.findById(dto.getCategoryId())
            .orElseThrow(() ->
                new ResourceNotFoundException("Category", dto.getCategoryId())
            );

        itemMapper.updateEntityFromDTO(dto, item);

        item.setCategory(category);
        // Keep a previously assigned structured location when older clients omit this optional field.
        if (dto.getStorageLocationId() != null) {
            item.setStorageLocation(resolveStorageLocation(dto.getStorageLocationId()));
        }
        if (item.getStorageLocation() != null && (item.getLocation() == null || item.getLocation().isBlank())) {
            item.setLocation(item.getStorageLocation().getName());
        }
        item.setUpdatedBy(username);
        item.computeDerivedFields();

        Item saved = itemRepository.save(item);
        publishLowStockIfThresholdCrossed(saved, wasLowStock, username);

        auditLogService.record(
            username,
            "UPDATE",
            "ITEM",
            saved.getId().toString(),
            "Updated item " + saved.getName(),
            oldSnapshot,
            createItemSnapshot(saved)
        );

        log.info(
            "Updated item: {} ({}) by {}",
            saved.getName(),
            saved.getItemCode(),
            username
        );

        return itemMapper.toDTO(saved);
    }

    @Override
    public void delete(UUID id, String username) {

        Item item = itemRepository.findById(id)
            .orElseThrow(() ->
                new ResourceNotFoundException("Item", id)
            );

        if (!Boolean.TRUE.equals(item.getIsActive())) {
            return;
        }

        String oldSnapshot = createItemSnapshot(item);

        item.setIsActive(false);
        item.setUpdatedBy(username);

        Item saved = itemRepository.save(item);

        auditLogService.record(
            username,
            "DELETE",
            "ITEM",
            saved.getId().toString(),
            "Deactivated item " + saved.getName(),
            oldSnapshot,
            createItemSnapshot(saved)
        );

        log.info(
            "Deactivated item: {} ({}) by {}",
            item.getName(),
            item.getItemCode(),
            username
        );
    }

    @Override
    @Transactional(readOnly = true)
    public ItemDTO getById(UUID id) {

        Item item = itemRepository.findById(id)
            .orElseThrow(() ->
                new ResourceNotFoundException("Item", id)
            );

        return itemMapper.toDTO(item);
    }

    @Override
    @Transactional(readOnly = true)
    public ItemDTO getByItemCode(String itemCode) {

        Item item = itemRepository.findByItemCode(itemCode)
            .orElseThrow(() ->
                new ResourceNotFoundException("Item", itemCode)
            );

        return itemMapper.toDTO(item);
    }

    @Override
    @Transactional(readOnly = true)
    public ItemDTO getByBarcode(String barcode) {

        Item item = itemRepository.findByBarcode(barcode)
            .orElseThrow(() ->
                new ResourceNotFoundException("Item", barcode)
            );

        return itemMapper.toDTO(item);
    }

    // Dynamic item search - avoids nullable query parameters.
    @Override
    @Transactional(readOnly = true)
    public PageResponseDTO<ItemDTO> search(
            SearchCriteriaDTO criteria,
            PageRequestDTO pageRequest) {

        Pageable pageable = buildPageable(pageRequest);

        Specification<Item> specification = (root, query, cb) -> {

            List<Predicate> predicates = new ArrayList<>();

            // Only active items.
            predicates.add(
                cb.isTrue(root.get("isActive"))
            );

            if (criteria != null) {

                // Category filter.
                if (criteria.getCategoryId() != null) {
                    predicates.add(
                        cb.equal(
                            root.get("category").get("id"),
                            criteria.getCategoryId()
                        )
                    );
                }

                // Structured storage location filter.
                if (criteria.getStorageLocationId() != null) {
                    predicates.add(cb.equal(root.get("storageLocation").get("id"), criteria.getStorageLocationId()));
                }

                // Status filter.
                if (criteria.getStatus() != null) {
                    predicates.add(
                        cb.equal(
                            root.get("status"),
                            criteria.getStatus()
                        )
                    );
                }

                // Low stock filter.
                if (criteria.getIsLowStock() != null) {

                    if (Boolean.TRUE.equals(criteria.getIsLowStock())) {

                        predicates.add(
                            cb.greaterThan(root.get("quantity"), 0)
                        );

                        predicates.add(
                            cb.greaterThan(root.get("reorderLevel"), 0)
                        );

                        predicates.add(
                            cb.lessThanOrEqualTo(
                                root.get("quantity"),
                                root.get("reorderLevel")
                            )
                        );

                    } else {

                        predicates.add(
                            cb.greaterThan(
                                root.get("quantity"),
                                root.get("reorderLevel")
                            )
                        );
                    }
                }

                // Asset filter.
                if (criteria.getIsAsset() != null) {
                    predicates.add(
                        cb.equal(
                            root.get("isAsset"),
                            criteria.getIsAsset()
                        )
                    );
                }

                // Minimum price.
                if (criteria.getMinPrice() != null) {
                    predicates.add(
                        cb.greaterThanOrEqualTo(
                            root.get("unitPrice"),
                            criteria.getMinPrice()
                        )
                    );
                }

                // Maximum price.
                if (criteria.getMaxPrice() != null) {
                    predicates.add(
                        cb.lessThanOrEqualTo(
                            root.get("unitPrice"),
                            criteria.getMaxPrice()
                        )
                    );
                }

                // Minimum quantity.
                if (criteria.getMinQuantity() != null) {
                    predicates.add(
                        cb.greaterThanOrEqualTo(
                            root.get("quantity"),
                            criteria.getMinQuantity()
                        )
                    );
                }

                // Maximum quantity.
                if (criteria.getMaxQuantity() != null) {
                    predicates.add(
                        cb.lessThanOrEqualTo(
                            root.get("quantity"),
                            criteria.getMaxQuantity()
                        )
                    );
                }

                // Keyword filter.
                if (criteria.getKeyword() != null
                        && !criteria.getKeyword().isBlank()) {

                    String keyword = "%"
                        + criteria.getKeyword()
                            .trim()
                            .toLowerCase()
                        + "%";

                    predicates.add(
                        cb.or(
                            cb.like(
                                cb.lower(root.get("itemCode")),
                                keyword
                            ),
                            cb.like(
                                cb.lower(root.get("name")),
                                keyword
                            )
                        )
                    );
                }
            }

            return cb.and(
                predicates.toArray(new Predicate[0])
            );
        };

        Page<Item> page = itemRepository.findAll(
            specification,
            pageable
        );

        return PageResponseDTO.of(
            page.getContent()
                .stream()
                .map(itemMapper::toDTO)
                .toList(),
            page.getNumber(),
            page.getSize(),
            page.getTotalElements()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<ItemDTO> getLowStockItems() {

        return itemRepository.findLowStockItems()
            .stream()
            .map(itemMapper::toDTO)
            .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ItemDTO> getOutOfStockItems() {

        return itemRepository.findOutOfStockItems()
            .stream()
            .map(itemMapper::toDTO)
            .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ItemDTO> getItemsByCategory(UUID categoryId) {

        return itemRepository.findByCategoryId(categoryId)
            .stream()
            .map(itemMapper::toDTO)
            .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public InventorySummaryReportDTO generateInventorySummaryReport() {

        long totalItems = itemRepository.count();
        long activeItems = itemRepository.countActiveItems();
        long lowStockCount = itemRepository.countLowStockItems();
        long outOfStockCount = itemRepository.countOutOfStockItems();

        BigDecimal totalValue =
            itemRepository.getTotalInventoryValue();

        BigDecimal totalAssetValue =
            itemRepository.getTotalAssetValue();

        List<InventorySummaryReportDTO.CategorySummaryDTO> categorySummaries =
            itemRepository.summarizeActiveInventoryByCategory()
                .stream()
                .map(summary ->
                    InventorySummaryReportDTO.CategorySummaryDTO.builder()
                        .categoryId(summary.getCategoryId())
                        .categoryName(summary.getCategoryName())
                        .itemCount(summary.getItemCount().intValue())
                        .lowStockCount(summary.getLowStockCount().intValue())
                        .totalValue(
                            summary.getTotalValue() != null
                                ? summary.getTotalValue()
                                : BigDecimal.ZERO
                        )
                        .build()
                )
                .toList();

        List<ItemDTO> lowStockItems = getLowStockItems();
        List<ItemDTO> outOfStockItems = getOutOfStockItems();

        return InventorySummaryReportDTO.builder()
            .reportDate(LocalDateTime.now())
            .totalCategories((int) categoryRepository.count())
            .totalItems((int) totalItems)
            .activeItems((int) activeItems)
            .lowStockItems((int) lowStockCount)
            .outOfStockItems((int) outOfStockCount)
            .totalInventoryValue(
                totalValue != null ? totalValue : BigDecimal.ZERO
            )
            .totalAssetValue(
                totalAssetValue != null ? totalAssetValue : BigDecimal.ZERO
            )
            .categorySummaries(categorySummaries)
            .alerts(buildAlerts(lowStockItems, outOfStockItems))
            .build();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByItemCode(String itemCode, UUID excludeId) {

        return itemRepository.findByItemCode(itemCode)
            .map(item -> !item.getId().equals(excludeId))
            .orElse(false);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByBarcode(String barcode, UUID excludeId) {

        if (barcode == null || barcode.trim().isEmpty()) {
            return false;
        }

        return itemRepository.findByBarcode(barcode)
            .map(item -> !item.getId().equals(excludeId))
            .orElse(false);
    }

    @Override
    public void adjustStock(
            UUID itemId,
            int quantityChange,
            String reason,
            String username) {

        Item item = itemRepository.findById(itemId)
            .orElseThrow(() ->
                new ResourceNotFoundException("Item", itemId)
            );

        int newQuantity = item.getQuantity() + quantityChange;

        if (newQuantity < 0) {
            throw new ValidationException(
                "quantity",
                String.format(
                    "Cannot reduce stock below zero. Current: %d, Change: %d",
                    item.getQuantity(),
                    quantityChange
                )
            );
        }

        String oldSnapshot = createItemSnapshot(item);
        boolean wasLowStock = isLowStockAlertState(item);

        item.setQuantity(newQuantity);
        item.setUpdatedBy(username);
        item.computeDerivedFields();

        Item saved = itemRepository.save(item);
        publishLowStockIfThresholdCrossed(saved, wasLowStock, username);

        auditLogService.record(
            username,
            "STOCK_ADJUSTMENT",
            "ITEM",
            saved.getId().toString(),
            "Adjusted stock for " + saved.getName()
                + ". Change: " + quantityChange
                + ". Reason: " + (reason == null ? "" : reason),
            oldSnapshot,
            createItemSnapshot(saved)
        );

        log.info(
            "Adjusted stock for item: {} ({}) by {} units. Reason: {}",
            item.getName(),
            item.getItemCode(),
            quantityChange,
            reason
        );
    }

    private boolean isLowStockAlertState(Item item) {
        return item.getQuantity() != null && item.getReorderLevel() != null
                && item.getQuantity() > 0 && item.getReorderLevel() > 0
                && item.getQuantity() <= item.getReorderLevel();
    }

    private void publishLowStockIfThresholdCrossed(Item item, boolean wasLowStock, String username) {
        if (!wasLowStock && item.getQuantity() != null && item.getReorderLevel() != null
                && item.getQuantity() > 0 && item.getReorderLevel() > 0
                && item.getQuantity() <= item.getReorderLevel()) {
            eventPublisher.publishEvent(new LowStockThresholdCrossedEvent(
                    item.getId(), item.getItemCode(), item.getName(),
                    item.getQuantity(), item.getReorderLevel(), username));
        }
    }

    private StorageLocation resolveStorageLocation(UUID locationId) {
        if (locationId == null) return null;
        return storageLocationRepository.findById(locationId)
            .filter(location -> Boolean.TRUE.equals(location.getActive()))
            .orElseThrow(() -> new ResourceNotFoundException("Active storage location", locationId));
    }

    private void validateItem(ItemDTO dto, UUID excludeId) {

        if (dto == null) {
            throw new ValidationException(
                "item",
                "Item details are required"
            );
        }

        if (dto.getItemCode() == null ||
                dto.getItemCode().trim().isEmpty()) {
            throw new ValidationException(
                "itemCode",
                "Item code is required"
            );
        }

        if (dto.getItemCode().trim().length() > 50) {
            throw new ValidationException(
                "itemCode",
                "Item code must not exceed 50 characters"
            );
        }

        if (dto.getName() == null ||
                dto.getName().trim().isEmpty()) {
            throw new ValidationException(
                "name",
                "Item name is required"
            );
        }

        if (dto.getName().trim().length() > 200) {
            throw new ValidationException(
                "name",
                "Item name must not exceed 200 characters"
            );
        }

        if (dto.getDescription() != null &&
                dto.getDescription().length() > 1000) {
            throw new ValidationException(
                "description",
                "Description must not exceed 1000 characters"
            );
        }

        if (dto.getCategoryId() == null) {
            throw new ValidationException(
                "categoryId",
                "Category is required"
            );
        }

        if (dto.getUnitOfMeasure() != null &&
                dto.getUnitOfMeasure().length() > 100) {
            throw new ValidationException(
                "unitOfMeasure",
                "Unit of measure must not exceed 100 characters"
            );
        }

        if (dto.getUnitPrice() == null ||
                dto.getUnitPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new ValidationException(
                "unitPrice",
                "Unit price must be non-negative"
            );
        }

        if (dto.getUnitPrice().scale() > 4) {
            throw new ValidationException(
                "unitPrice",
                "Unit price must have no more than 4 decimal places"
            );
        }

        if (dto.getQuantity() == null || dto.getQuantity() < 0) {
            throw new ValidationException(
                "quantity",
                "Quantity must be non-negative"
            );
        }

        if (dto.getReorderLevel() == null ||
                dto.getReorderLevel() < 0) {
            throw new ValidationException(
                "reorderLevel",
                "Reorder level must be non-negative"
            );
        }

        if (dto.getMaxStockLevel() != null &&
                dto.getMaxStockLevel() < 0) {
            throw new ValidationException(
                "maxStockLevel",
                "Max stock level must be non-negative"
            );
        }

        if (dto.getMaxStockLevel() != null &&
                dto.getQuantity() != null &&
                dto.getMaxStockLevel() > 0 &&
                dto.getQuantity() > dto.getMaxStockLevel()) {
            throw new ValidationException(
                "quantity",
                "Quantity must not exceed the max stock level"
            );
        }

        if (dto.getLocation() != null &&
                dto.getLocation().length() > 100) {
            throw new ValidationException(
                "location",
                "Location must not exceed 100 characters"
            );
        }

        if (dto.getSupplier() != null &&
                dto.getSupplier().length() > 100) {
            throw new ValidationException(
                "supplier",
                "Supplier must not exceed 100 characters"
            );
        }

        if (dto.getManufacturer() != null &&
                dto.getManufacturer().length() > 100) {
            throw new ValidationException(
                "manufacturer",
                "Manufacturer must not exceed 100 characters"
            );
        }

        if (dto.getBarcode() != null &&
                dto.getBarcode().length() > 100) {
            throw new ValidationException(
                "barcode",
                "Barcode must not exceed 100 characters"
            );
        }

        if (dto.getSerialNumber() != null &&
                dto.getSerialNumber().length() > 100) {
            throw new ValidationException(
                "serialNumber",
                "Serial number must not exceed 100 characters"
            );
        }

        if (existsByItemCode(dto.getItemCode().trim(), excludeId)) {
            throw new ValidationException(
                "itemCode",
                "Item with this code already exists"
            );
        }

        if (dto.getBarcode() != null &&
                !dto.getBarcode().trim().isEmpty() &&
                existsByBarcode(dto.getBarcode().trim(), excludeId)) {
            throw new ValidationException(
                "barcode",
                "Item with this barcode already exists"
            );
        }
    }

    private List<InventorySummaryReportDTO.ItemAlertDTO> buildAlerts(
            List<ItemDTO> lowStockItems,
            List<ItemDTO> outOfStockItems) {

        return lowStockItems.stream()
            .map(item ->
                InventorySummaryReportDTO.ItemAlertDTO.builder()
                    .itemId(item.getId())
                    .itemCode(item.getItemCode())
                    .itemName(item.getName())
                    .alertType("LOW_STOCK")
                    .message(
                        String.format(
                            "Item '%s' is below reorder level (Current: %d, Reorder: %d)",
                            item.getName(),
                            item.getQuantity(),
                            item.getReorderLevel()
                        )
                    )
                    .severity("WARNING")
                    .build()
            )
            .collect(Collectors.toList());
    }

    private Pageable buildPageable(PageRequestDTO pageRequest) {

        if (pageRequest == null) {
            return PageRequest.of(
                0,
                20,
                Sort.by(Sort.Direction.DESC, "createdAt")
            );
        }

        int page = Math.max(0, pageRequest.getPage());

        int size = Math.max(
            1,
            Math.min(pageRequest.getSize(), 100)
        );

        String sortBy = pageRequest.getSortBy();

        if (sortBy == null || sortBy.isBlank()) {
            sortBy = "createdAt";
        }

        Sort.Direction direction =
            "asc".equalsIgnoreCase(pageRequest.getSortDirection())
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;

        return PageRequest.of(
            page,
            size,
            direction,
            sortBy
        );
    }

    private String createItemSnapshot(Item item) {
        try {
            return objectMapper.writeValueAsString(
                java.util.Map.ofEntries(
                    java.util.Map.entry("itemCode", item.getItemCode()),
                    java.util.Map.entry("name", item.getName()),
                    java.util.Map.entry("quantity", item.getQuantity()),
                    java.util.Map.entry("unitPrice", item.getUnitPrice()),
                    java.util.Map.entry("reorderLevel", item.getReorderLevel()),
                    java.util.Map.entry("supplier", item.getSupplier() == null ? "" : item.getSupplier()),
                    java.util.Map.entry("status", item.getStatus()),
                    java.util.Map.entry("isActive", item.getIsActive())
                )
            );
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not create item audit snapshot", e);
        }
        }
}
