package com.university.inventory.backend.service;

import com.university.inventory.backend.entity.Item;
import com.university.inventory.backend.entity.Transaction;
import com.university.inventory.backend.entity.User;
import com.university.inventory.backend.event.LowStockThresholdCrossedEvent;
import com.university.inventory.backend.mapper.TransactionMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.university.inventory.backend.repository.ItemRepository;
import com.university.inventory.backend.repository.TransactionRepository;
import com.university.inventory.backend.repository.UserRepository;
import com.university.inventory.shared.api.PageRequestDTO;
import com.university.inventory.shared.api.PageResponseDTO;
import com.university.inventory.shared.api.SearchCriteriaDTO;
import com.university.inventory.shared.dto.TransactionDTO;
import com.university.inventory.shared.dto.TransactionReportDTO;
import com.university.inventory.shared.enumtype.TransactionType;
import com.university.inventory.shared.exception.ResourceNotFoundException;
import com.university.inventory.shared.exception.ValidationException;
import com.university.inventory.shared.exception.InsufficientStockException;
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

import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class TransactionServiceImpl implements TransactionService {

    private final TransactionRepository transactionRepository;
    private final ItemRepository itemRepository;
    private final UserRepository userRepository;
    private final TransactionMapper transactionMapper;
    private final AuditLogService auditLogService;
    private final ApplicationEventPublisher eventPublisher;
    private final ObjectMapper objectMapper;

    @Override
    public TransactionDTO create(TransactionDTO dto, String username) {
        validateTransaction(dto);


        User user = userRepository.findByUsername(username)
            .orElseThrow(() -> new ResourceNotFoundException("User", username));

        Item item = itemRepository.findById(dto.getItemId())
            .orElseThrow(() -> new ResourceNotFoundException("Item", dto.getItemId()));

        // Validate stock for outbound transactions
        if (dto.getTransactionType().isOutbound()) {
            if (item.getQuantity() < dto.getQuantity()) {
                throw new InsufficientStockException(item.getName(), item.getQuantity(), dto.getQuantity());
            }
        }

        Transaction transaction = transactionMapper.toEntity(dto);
        transaction.setItem(item);
        transaction.setPerformedBy(user);
        transaction.setPerformedByName(user.getFullName() != null ? user.getFullName() : user.getUsername());
        transaction.setCreatedBy(username);
        transaction.setUpdatedBy(username);

        // Calculate total cost if not provided
        if (transaction.getTotalCost() == null && transaction.getUnitCost() != null) {
            transaction.setTotalCost(transaction.getUnitCost().multiply(BigDecimal.valueOf(transaction.getQuantity())));
        }

        Transaction saved = transactionRepository.save(transaction);

        // Update item quantity
        updateItemQuantity(item, dto.getTransactionType(), dto.getQuantity(), username);

        // Record transaction creation in audit history
        auditLogService.record(
            username,
            "CREATE",
            "TRANSACTION",
            saved.getId().toString(),
            "Created " + saved.getTransactionType()
                + " transaction for item " + item.getItemCode()
                + ", quantity: " + saved.getQuantity(),
            null,
            createTransactionSnapshot(saved)
        );

        log.info("Created transaction: {} for item {} by {}",
            dto.getTransactionType(), item.getItemCode(), username);
        return transactionMapper.toDTO(saved);
    }

    @Override
    public TransactionDTO update(UUID id, TransactionDTO dto, String username) {
        Transaction transaction = transactionRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Transaction", id));

        if (transaction.getIsApproved()) {
            throw new ValidationException("transaction", "Cannot modify approved transaction");
        }

        validateTransaction(dto);

        // Capture transaction state before modification
        String oldSnapshot = createTransactionSnapshot(transaction);

        // If item or quantity changed, we need to reverse old and apply new
        boolean itemChanged = !transaction.getItem().getId().equals(dto.getItemId());
        boolean quantityChanged = !transaction.getQuantity().equals(dto.getQuantity());
        boolean typeChanged = transaction.getTransactionType() != dto.getTransactionType();

        if (itemChanged || quantityChanged || typeChanged) {
            // Reverse old transaction effect on old item
            updateItemQuantity(transaction.getItem(),
                reverseTransactionType(transaction.getTransactionType()),
                transaction.getQuantity(), username);

            // Apply new transaction effect on new item
            Item newItem = itemRepository.findById(dto.getItemId())
                .orElseThrow(() -> new ResourceNotFoundException("Item", dto.getItemId()));

            if (dto.getTransactionType().isOutbound()) {
                if (newItem.getQuantity() < dto.getQuantity()) {
                    throw new InsufficientStockException(newItem.getName(), newItem.getQuantity(), dto.getQuantity());
                }
            }

            updateItemQuantity(newItem, dto.getTransactionType(), dto.getQuantity(), username);

            transaction.setItem(newItem);
        }

        transactionMapper.updateEntityFromDTO(dto, transaction);
        transaction.setUpdatedBy(username);

        if (transaction.getTotalCost() == null && transaction.getUnitCost() != null) {
            transaction.setTotalCost(transaction.getUnitCost().multiply(BigDecimal.valueOf(transaction.getQuantity())));
        }

        Transaction saved = transactionRepository.save(transaction);

        // Record transaction update in audit history
        auditLogService.record(
            username,
            "UPDATE",
            "TRANSACTION",
            saved.getId().toString(),
            "Updated transaction " + saved.getId(),
            oldSnapshot,
            createTransactionSnapshot(saved)
        );
        log.info("Updated transaction: {} by {}", id, username);
        return transactionMapper.toDTO(saved);
    }

    @Override
    public void delete(UUID id, String username) {
        Transaction transaction = transactionRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Transaction", id));

        if (transaction.getIsApproved()) {
            throw new ValidationException("transaction", "Cannot delete approved transaction");
        }

        // Capture transaction details before deletion
        String oldSnapshot = createTransactionSnapshot(transaction);

        // Reverse the transaction effect on item
        updateItemQuantity(transaction.getItem(),
            reverseTransactionType(transaction.getTransactionType()),
            transaction.getQuantity(), username);

        transactionRepository.delete(transaction);

        // Record transaction deletion in audit history
        auditLogService.record(
            username,
            "DELETE",
            "TRANSACTION",
            id.toString(),
            "Deleted transaction " + id,
            oldSnapshot,
            null
        );

        log.info("Deleted transaction: {} by {}", id, username);
    }

    @Override
    @Transactional(readOnly = true)
    public TransactionDTO getById(UUID id) {
        Transaction transaction = transactionRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Transaction", id));
        return transactionMapper.toDTO(transaction);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponseDTO<TransactionDTO> search(SearchCriteriaDTO criteria, PageRequestDTO pageRequest) {
        Pageable pageable = buildPageable(pageRequest);

        Specification<Transaction> specification = (root, query, builder) -> {
            List<Predicate> predicates = new java.util.ArrayList<>();
            if (criteria != null) {
                if (criteria.getItemId() != null) predicates.add(builder.equal(root.get("item").get("id"), criteria.getItemId()));
                if (criteria.getTransactionType() != null) predicates.add(builder.equal(root.get("transactionType"), criteria.getTransactionType()));
                if (criteria.getPerformedById() != null) predicates.add(builder.equal(root.get("performedBy").get("id"), criteria.getPerformedById()));
                if (criteria.getStartDate() != null) predicates.add(builder.greaterThanOrEqualTo(root.get("transactionDate"), criteria.getStartDate()));
                if (criteria.getEndDate() != null) predicates.add(builder.lessThanOrEqualTo(root.get("transactionDate"), criteria.getEndDate()));
                if (criteria.getIsApproved() != null) predicates.add(builder.equal(root.get("isApproved"), criteria.getIsApproved()));
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };

        Page<Transaction> page = transactionRepository.findAll(specification, pageable);

        return PageResponseDTO.of(
            page.getContent().stream().map(transactionMapper::toDTO).toList(),
            page.getNumber(),
            page.getSize(),
            page.getTotalElements()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<TransactionDTO> getByItemId(UUID itemId) {
        return transactionRepository.findByItemIdOrderByTransactionDateDesc(itemId)
            .stream()
            .map(transactionMapper::toDTO)
            .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public TransactionReportDTO generateTransactionReport(LocalDateTime startDate, LocalDateTime endDate) {
        List<Object[]> typeSummary = transactionRepository.getTransactionTypeSummary(startDate, endDate);
        List<Object[]> dailySummary = transactionRepository.getDailyTransactionSummary(startDate, endDate);
        List<Object[]> topItems = transactionRepository.getTopItemsByTransactionCount(startDate, endDate, PageRequest.of(0, 10));

        int totalTransactions = typeSummary.stream().mapToInt(row -> ((Number) row[1]).intValue()).sum();
        BigDecimal totalInbound = typeSummary.stream()
            .filter(row -> transactionType(row[0]).isInbound())
            .map(row -> decimalOrZero(row[2]))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalOutbound = typeSummary.stream()
            .filter(row -> transactionType(row[0]).isOutbound())
            .map(row -> decimalOrZero(row[2]))
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        return TransactionReportDTO.builder()
            .reportDate(LocalDateTime.now())
            .startDate(startDate)
            .endDate(endDate)
            .totalTransactions(totalTransactions)
            .totalInboundValue(totalInbound)
            .totalOutboundValue(totalOutbound)
            .netValue(totalInbound.subtract(totalOutbound))
            .typeSummaries(typeSummary.stream().map(row ->
                TransactionReportDTO.TransactionTypeSummaryDTO.builder()
                    .type(transactionType(row[0]))
                    .count(((Number) row[1]).intValue())
                    .totalValue(decimalOrZero(row[2]))
                    .totalQuantity(((Number) row[3]).intValue())
                    .build()
            ).collect(Collectors.toList()))
            .dailySummaries(dailySummary.stream().map(row ->
                TransactionReportDTO.DailyTransactionSummaryDTO.builder()
                    .date(toReportDateTime(row[0]))
                    .transactionCount(((Number) row[1]).intValue())
                    .totalValue(decimalOrZero(row[2]))
                    .inboundCount(((Number) row[3]).intValue())
                    .outboundCount(((Number) row[4]).intValue())
                    .build()
            ).collect(Collectors.toList()))
            .topItems(topItems.stream().map(row ->
                TransactionReportDTO.TopItemTransactionDTO.builder()
                    .itemId((UUID) row[0])
                    .itemCode((String) row[1])
                    .itemName((String) row[2])
                    .transactionCount(((Number) row[3]).intValue())
                    .totalValue(decimalOrZero(row[4]))
                    .build()
            ).collect(Collectors.toList()))
            .build();
    }

    private TransactionType transactionType(Object value) {
        if (value instanceof TransactionType type) {
            return type;
        }
        if (value instanceof String name) {
            return TransactionType.valueOf(name);
        }
        throw new IllegalArgumentException("Unsupported transaction type value: " + value);
    }

    private BigDecimal decimalOrZero(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        if (value instanceof BigDecimal decimal) {
            return decimal;
        }
        if (value instanceof Number number) {
            return new BigDecimal(number.toString());
        }
        throw new IllegalArgumentException("Unsupported transaction cost value: " + value);
    }

    private LocalDateTime toReportDateTime(Object value) {
        if (value instanceof LocalDateTime dateTime) {
            return dateTime;
        }
        if (value instanceof LocalDate date) {
            return date.atStartOfDay();
        }
        if (value instanceof java.sql.Date date) {
            return date.toLocalDate().atStartOfDay();
        }
        if (value instanceof Timestamp timestamp) {
            return timestamp.toLocalDateTime();
        }
        throw new IllegalArgumentException("Unsupported transaction report date value: " + value);
    }

    @Override
    public void approveTransaction(UUID id, String username) {
        Transaction transaction = transactionRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Transaction", id));

        if (transaction.getIsApproved()) {
            throw new ValidationException("transaction", "Transaction is already approved");
        }

        // Capture transaction state before approval
        String oldSnapshot = createTransactionSnapshot(transaction);

        User user = userRepository.findByUsername(username)
            .orElseThrow(() -> new ResourceNotFoundException("User", username));

        transaction.setIsApproved(true);
        transaction.setApprovedBy(user);
        transaction.setApprovedByName(user.getFullName() != null ? user.getFullName() : user.getUsername());
        transaction.setApprovedAt(LocalDateTime.now());
        transaction.setUpdatedBy(username);

        Transaction saved = transactionRepository.save(transaction);

        // Record transaction approval in audit history
        auditLogService.record(
            username,
            "APPROVE",
            "TRANSACTION",
            saved.getId().toString(),
            "Approved transaction " + saved.getId(),
            oldSnapshot,
            createTransactionSnapshot(saved)
        );

        log.info("Approved transaction: {} by {}", id, username);
    }
    @Override
    public void rejectTransaction(UUID id, String username) {
        Transaction transaction = transactionRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Transaction", id));

        if (transaction.getIsApproved()) {
            throw new ValidationException("transaction", "Cannot reject approved transaction");
        }

        // Capture transaction state before rejection
        String oldSnapshot = createTransactionSnapshot(transaction);

        // Reverse the transaction effect
        updateItemQuantity(transaction.getItem(),
            reverseTransactionType(transaction.getTransactionType()),
            transaction.getQuantity(), username);

        transactionRepository.delete(transaction);

        // Record transaction rejection in audit history
        auditLogService.record(
            username,
            "REJECT",
            "TRANSACTION",
            id.toString(),
            "Rejected transaction " + id,
            oldSnapshot,
            null
        );

        log.info("Rejected and deleted transaction: {} by {}", id, username);
    }
    private void validateTransaction(TransactionDTO dto) {
        if (dto.getItemId() == null) {
            throw new ValidationException("itemId", "Item is required");
        }
        if (dto.getTransactionType() == null) {
            throw new ValidationException("transactionType", "Transaction type is required");
        }
        if (dto.getQuantity() == null || dto.getQuantity() <= 0) {
            throw new ValidationException("quantity", "Quantity must be positive");
        }
        if (dto.getTransactionDate() == null) {
            throw new ValidationException("transactionDate", "Transaction date is required");
        }
    }

    private void updateItemQuantity(Item item, TransactionType type, int quantity, String username) {
        boolean wasLowStock = isLowStockAlertState(item);
        int change = type.isInbound() ? quantity : -quantity;
        int newQuantity = item.getQuantity() + change;

        if (newQuantity < 0) {
            throw new InsufficientStockException(item.getName(), item.getQuantity(), -change);
        }

        item.setQuantity(newQuantity);
        item.computeDerivedFields();
        Item saved = itemRepository.save(item);
        if (!wasLowStock && isLowStockAlertState(saved)) {
            eventPublisher.publishEvent(new LowStockThresholdCrossedEvent(
                    saved.getId(), saved.getItemCode(), saved.getName(),
                    saved.getQuantity(), saved.getReorderLevel(), username));
        }
    }

    private boolean isLowStockAlertState(Item item) {
        return item.getQuantity() != null && item.getReorderLevel() != null
                && item.getQuantity() > 0 && item.getReorderLevel() > 0
                && item.getQuantity() <= item.getReorderLevel();
    }

    private TransactionType reverseTransactionType(TransactionType type) {
        return switch (type) {
            case RECEIPT -> TransactionType.ISSUE;
            case ISSUE -> TransactionType.RECEIPT;
            case ADJUSTMENT_INCREASE -> TransactionType.ADJUSTMENT_DECREASE;
            case ADJUSTMENT_DECREASE -> TransactionType.ADJUSTMENT_INCREASE;
            case TRANSFER_IN -> TransactionType.TRANSFER_OUT;
            case TRANSFER_OUT -> TransactionType.TRANSFER_IN;
            case RETURN -> TransactionType.ISSUE;
            case DAMAGE -> TransactionType.RECEIPT;
            case INITIAL_STOCK -> TransactionType.ADJUSTMENT_DECREASE;
        };
    }

    private Pageable buildPageable(PageRequestDTO pageRequest) {
        if (pageRequest == null) pageRequest = PageRequestDTO.builder().build();
        Sort.Direction direction = "asc".equalsIgnoreCase(pageRequest.getSortDirection())
            ? Sort.Direction.ASC : Sort.Direction.DESC;
        String requestedSort = pageRequest.getSortBy();
        Sort sort = Sort.by(direction, requestedSort == null || requestedSort.isBlank() ? "transactionDate" : requestedSort);
        return PageRequest.of(pageRequest.getPage(), pageRequest.getSize(), sort);
    }

    private String createTransactionSnapshot(Transaction transaction) {
        try {
            java.util.Map<String, Object> snapshot = new java.util.LinkedHashMap<>();

            Item item = transaction.getItem();

            snapshot.put("transactionId", transaction.getId());
            snapshot.put("itemId", item != null ? item.getId() : null);
            snapshot.put("itemCode", item != null ? item.getItemCode() : null);
            snapshot.put("itemName", item != null ? item.getName() : null);
            snapshot.put("transactionType", transaction.getTransactionType());
            snapshot.put("quantity", transaction.getQuantity());
            snapshot.put("unitCost", transaction.getUnitCost());
            snapshot.put("totalCost", transaction.getTotalCost());
            snapshot.put("transactionDate", transaction.getTransactionDate());
            snapshot.put("isApproved", transaction.getIsApproved());

            return objectMapper.writeValueAsString(snapshot);

        } catch (JsonProcessingException e) {
            throw new IllegalStateException(
                "Could not create transaction audit snapshot", e
            );
        }
    }}
